package com.playstory.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

@Entity
@Table(name = "excel_jobs")
@Getter
@NoArgsConstructor
public class ExcelJob {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private JobStatus status = JobStatus.PENDING;

    @Column(name = "file_path", length = 500)
    private String filePath;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "started_at")
    private LocalDateTime startedAt;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    public static ExcelJob create() {
        ExcelJob job = new ExcelJob();
        job.status = JobStatus.PENDING;
        job.createdAt = LocalDateTime.now();
        return job;
    }

    public void startProcessing() {
        this.status = JobStatus.PROCESSING;
        this.startedAt = LocalDateTime.now();
    }

    public void complete(String filePath) {
        this.status = JobStatus.DONE;
        this.filePath = filePath;
        this.completedAt = LocalDateTime.now();
    }

    public void fail() {
        this.status = JobStatus.FAILED;
        this.completedAt = LocalDateTime.now();
    }
}
