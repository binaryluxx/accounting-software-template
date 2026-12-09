package com.accounting.template.service;

import com.accounting.template.model.CronJobLog;
import com.accounting.template.repository.CronJobLogRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class CronJobLogService {

    @Autowired private CronJobLogRepository repo;
    @Autowired private MongoTemplate mongoTemplate;

    public String startLog(String jobName, String cronExpression, LocalDateTime startedAt, String message) {
        CronJobLog log = new CronJobLog();
        log.setJobName(jobName);
        log.setCronExpression(cronExpression);
        log.setStatus("SEDANG_PROSES");
        log.setStartedAt(startedAt);
        log.setFinishedAt(null);
        log.setDurationMs(null);
        log.setMessage(message);
        return repo.save(log).getId();
    }

    public void logSuccess(String logId, String message) {
        updateResult(logId, "BERHASIL", message);
    }

    public void logFailure(String logId, Exception exception) {
        String message = exception != null && exception.getMessage() != null && !exception.getMessage().isBlank()
            ? exception.getMessage()
            : "Cron job gagal diproses";
        updateResult(logId, "GAGAL", message);
    }

    public Page<CronJobLog> findAll(String jobName, String status, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "startedAt"));
        Query query = new Query();
        List<Criteria> criteria = new ArrayList<>();

        if (jobName != null && !jobName.isBlank()) {
            criteria.add(Criteria.where("job_name").regex(jobName.trim(), "i"));
        }
        if (status != null && !status.isBlank()) {
            criteria.add(Criteria.where("status").is(status.trim().toUpperCase()));
        }
        if (!criteria.isEmpty()) {
            query.addCriteria(new Criteria().andOperator(criteria.toArray(new Criteria[0])));
        }

        long total = mongoTemplate.count(query, CronJobLog.class);
        query.with(pageable);
        return new PageImpl<>(mongoTemplate.find(query, CronJobLog.class), pageable, total);
    }

    public void updateResult(String logId, String status, String message) {
        repo.findById(logId).ifPresent(log -> {
            LocalDateTime finishedAt = LocalDateTime.now();
            log.setStatus(status);
            log.setFinishedAt(finishedAt);
            log.setDurationMs(log.getStartedAt() != null ? Duration.between(log.getStartedAt(), finishedAt).toMillis() : 0L);
            log.setMessage(message);
            repo.save(log);
        });
    }
}
