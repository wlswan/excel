package com.playstory.controller;

import com.playstory.dto.JobResponse;
import com.playstory.entity.ExcelJob;
import com.playstory.entity.JobStatus;
import com.playstory.service.ExcelJobService;
import com.playstory.sse.SseEmitterRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.File;
import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/jobs")
@RequiredArgsConstructor
public class JobController {

    private final ExcelJobService excelJobService;
    private final SseEmitterRegistry sseEmitterRegistry;

    @PostMapping
    public ResponseEntity<JobResponse> createJob() {
        // 클릭마다 job 행만 만들어 즉시 202 반환. 실제 엑셀 생성은 백그라운드 워커가 처리.
        ExcelJob job = excelJobService.createJob();
        return ResponseEntity.accepted().body(new JobResponse(job));
    }

    @GetMapping
    public List<JobResponse> listJobs() {
        return excelJobService.findAll().stream()
                .map(JobResponse::new)
                .toList();
    }

    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream() {
        return sseEmitterRegistry.register();
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<Resource> downloadFile(@PathVariable Long id) {
        ExcelJob job = excelJobService.findById(id);

        if (job.getStatus() != JobStatus.DONE) {
            return ResponseEntity.badRequest().build();
        }

        File file = new File(job.getFilePath());
        if (!file.exists()) {
            return ResponseEntity.notFound().build();
        }

        Resource resource = new FileSystemResource(file);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"orders_" + id + ".xlsx\"")
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(resource);
    }
}
