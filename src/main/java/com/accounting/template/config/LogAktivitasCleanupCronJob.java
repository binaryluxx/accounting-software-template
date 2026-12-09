package com.accounting.template.config;

import com.accounting.template.service.CronJobLogService;
import com.accounting.template.service.LogAktivitasArchiveService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class LogAktivitasCleanupCronJob {

    private static final String JOB_NAME = "Arsip Log Aktivitas";
    private static final String CRON_EXPRESSION = "0 0 0 * * *";

    @Autowired private LogAktivitasArchiveService logAktivitasArchiveService;
    @Autowired private CronJobLogService cronJobLogService;

    @Scheduled(cron = CRON_EXPRESSION, zone = "Asia/Jakarta")
    public void archiveAndDeleteExpiredLogs() {
        LocalDateTime startedAt = LocalDateTime.now();
        String logId = cronJobLogService.startLog(JOB_NAME, CRON_EXPRESSION, startedAt, "Cron job arsip log aktivitas sedang diproses");
        try {
            int archivedCount = logAktivitasArchiveService.archiveExpiredLogs();
            cronJobLogService.logSuccess(logId, "Arsip log aktivitas selesai diproses. Total record diarsipkan: " + archivedCount);
            if (archivedCount > 0) {
                System.out.println("Arsip log aktivitas berhasil diproses: " + archivedCount + " record");
            }
        } catch (Exception e) {
            cronJobLogService.logFailure(logId, e);
        }
    }
}
