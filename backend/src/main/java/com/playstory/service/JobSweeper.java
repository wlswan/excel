package com.playstory.service;

import com.playstory.entity.ExcelJob;
import com.playstory.entity.JobStatus;
import com.playstory.repository.ExcelJobRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class JobSweeper {

    private final ExcelJobRepository excelJobRepository;
    private final ExcelJobStatusService excelJobStatusService;

    @Value("${app.stale-sweep.timeout-ms:60000}")
    private long timeoutMs;

    @Scheduled(fixedDelayString = "${app.stale-sweep.interval-ms:60000}")
    public void sweep() {
        LocalDateTime threshold = LocalDateTime.now().minus(Duration.ofMillis(timeoutMs));
        List<ExcelJob> stale = excelJobRepository.findByStatusInAndCreatedAtBefore(
                List.of(JobStatus.PENDING, JobStatus.PROCESSING), threshold);
        if (stale.isEmpty()) {
            return;
        }

        for (ExcelJob job : stale) {
            excelJobStatusService.markFailed(job.getId());
        }
        log.warn("Swept {} stale job(s) (active > {}ms -> FAILED)", stale.size(), timeoutMs);
    }
}
