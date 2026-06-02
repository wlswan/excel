package com.playstory.repository;

import com.playstory.entity.ExcelJob;
import com.playstory.entity.JobStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface ExcelJobRepository extends JpaRepository<ExcelJob, Long> {
    List<ExcelJob> findAllByOrderByCreatedAtDesc();

    // 워커가 대기 중인 작업을 묶음으로 가져올 때 사용
    List<ExcelJob> findByStatus(JobStatus status);

    List<ExcelJob> findByStatusInAndCreatedAtBefore(Collection<JobStatus> statuses, LocalDateTime threshold);
}
