package com.playstory.dto;

import com.playstory.entity.ExcelJob;
import com.playstory.entity.JobStatus;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
public class JobResponse {

    private final Long id;
    private final JobStatus status;
    private final String filePath;
    private final LocalDateTime createdAt;
    private final LocalDateTime startedAt;
    private final LocalDateTime completedAt;

    public JobResponse(ExcelJob job) {
        this.id = job.getId();
        this.status = job.getStatus();
        this.filePath = job.getFilePath();
        this.createdAt = job.getCreatedAt();
        this.startedAt = job.getStartedAt();
        this.completedAt = job.getCompletedAt();
    }
}
