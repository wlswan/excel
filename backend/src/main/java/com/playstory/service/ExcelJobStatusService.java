package com.playstory.service;

import com.playstory.dto.JobResponse;
import com.playstory.entity.ExcelJob;
import com.playstory.entity.JobStatus;
import com.playstory.exception.JobNotFoundException;
import com.playstory.repository.ExcelJobRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ExcelJobStatusService {

    private final ExcelJobRepository excelJobRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public void markProcessing(Long id) {
        ExcelJob job = loadJob(id);
        job.startProcessing();
        publish(job);
    }

    @Transactional
    public void markDone(Long id, String filePath) {
        ExcelJob job = loadJob(id);
        if (job.getStatus() != JobStatus.PROCESSING) {
            return;
        }
        job.complete(filePath);
        publish(job);
    }

    @Transactional
    public void markFailed(Long id) {
        ExcelJob job = loadJob(id);
        if (job.getStatus() == JobStatus.DONE || job.getStatus() == JobStatus.FAILED) {
            return;
        }
        job.fail();
        publish(job);
    }

    private ExcelJob loadJob(Long id) {
        return excelJobRepository.findById(id)
                .orElseThrow(() -> new JobNotFoundException(id));
    }

    private void publish(ExcelJob job) {
        eventPublisher.publishEvent(new JobResponse(job));
    }
}
