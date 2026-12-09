package com.accounting.template.config;

import com.accounting.template.service.CronJobLogArchiveService;
import com.accounting.template.service.CronJobLogService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class CronJobLogCleanupCronJob {

    private static final String JOB_NAME = "Arsip Log Cron Job";
    private static final String CRON_EXPRESSION = "0 30 1 * * *";

    @Autowired private CronJobLogArchiveService cronJobLogArchiveService;
    @Autowired private CronJobLogService cronJobLogService;

    @Scheduled(cron = CRON_EXPRESSION, zone = "Asia/Jakarta")
    public void archiveAndDeleteExpiredLogs() {
        LocalDateTime startedAt = LocalDateTime.now();
        String logId = cronJobLogService.startLog(JOB_NAME, CRON_EXPRESSION, startedAt, "Cron job arsip log cron job sedang diproses");
        try {
            int archivedCount = cronJobLogArchiveService.archiveExpiredLogs();
            cronJobLogService.logSuccess(logId, "Arsip log cron job selesai diproses. Total record diarsipkan: " + archivedCount);
        } catch (Exception e) {
            cronJobLogService.logFailure(logId, e);
        }
    }
}
