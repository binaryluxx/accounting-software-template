package com.accounting.template.config;

import com.accounting.template.service.CronJobLogService;
import com.accounting.template.service.LoginLogArchiveService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class LoginLogCleanupCronJob {

    private static final String JOB_NAME = "Arsip Log Login";
    private static final String CRON_EXPRESSION = "0 0 1 * * *";

    @Autowired private LoginLogArchiveService loginLogArchiveService;
    @Autowired private CronJobLogService cronJobLogService;

    @Scheduled(cron = CRON_EXPRESSION, zone = "Asia/Jakarta")
    public void archiveAndDeleteExpiredLogs() {
        LocalDateTime startedAt = LocalDateTime.now();
        String logId = cronJobLogService.startLog(JOB_NAME, CRON_EXPRESSION, startedAt, "Cron job arsip log login sedang diproses");
        try {
            int archivedCount = loginLogArchiveService.archiveExpiredLogs();
            cronJobLogService.logSuccess(logId, "Arsip log login selesai diproses. Total record diarsipkan: " + archivedCount);
            if (archivedCount > 0) {
                System.out.println("Arsip log login berhasil diproses: " + archivedCount + " record");
            }
        } catch (Exception e) {
            cronJobLogService.logFailure(logId, e);
        }
    }
}
