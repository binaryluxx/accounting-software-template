package com.accounting.template.repository;

import com.accounting.template.model.CronJobLog;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface CronJobLogRepository extends MongoRepository<CronJobLog, String> {
    List<CronJobLog> findByCreatedAtBeforeOrderByCreatedAtAsc(LocalDateTime cutoff);
}
