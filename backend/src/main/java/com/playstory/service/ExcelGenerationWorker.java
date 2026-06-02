package com.playstory.service;

import com.playstory.entity.ExcelJob;
import com.playstory.entity.JobStatus;
import com.playstory.repository.ExcelJobRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class ExcelGenerationWorker {

    private final ExcelJobRepository excelJobRepository;
    private final ExcelJobService excelJobService;
    private final ExcelJobStatusService excelJobStatusService;

    @Value("${app.upload-dir}")
    private String uploadDir;

    @Scheduled(fixedDelay = 1000)
    public void processPending() {
        List<ExcelJob> batch = excelJobRepository.findByStatus(JobStatus.PENDING);
        if (batch.isEmpty()) {
            return;
        }

        batch.forEach(job -> excelJobStatusService.markProcessing(job.getId()));

        String filePath = uploadDir + "/orders-" + System.currentTimeMillis() + ".xlsx";
        try {
            excelJobService.writeExcel(filePath);
        } catch (Exception e) {
            log.error("Excel batch generation failed for {} job(s)", batch.size(), e);
            batch.forEach(job -> excelJobStatusService.markFailed(job.getId()));
            return;
        }

        batch.forEach(job -> excelJobStatusService.markDone(job.getId(), filePath));
        log.info("Excel batch done: {} job(s) -> {}", batch.size(), filePath);
    }
}
