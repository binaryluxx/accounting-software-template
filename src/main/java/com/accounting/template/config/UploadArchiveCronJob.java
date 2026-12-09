package com.accounting.template.config;

import com.accounting.template.service.CronJobLogService;
import com.accounting.template.service.UploadArchiveService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class UploadArchiveCronJob {

    private static final String JOB_NAME = "Arsip Upload";
    private static final String CRON_EXPRESSION = "0 0 2 * * *";

    @Autowired private UploadArchiveService uploadArchiveService;
    @Autowired private CronJobLogService cronJobLogService;

    @Scheduled(cron = CRON_EXPRESSION, zone = "Asia/Jakarta")
    public void archiveExpiredUploads() {
        LocalDateTime startedAt = LocalDateTime.now();
        String logId = cronJobLogService.startLog(JOB_NAME, CRON_EXPRESSION, startedAt, "Cron job arsip upload sedang diproses");
        try {
            int archivedCount = uploadArchiveService.archiveExpiredUploads();
            cronJobLogService.logSuccess(logId, "Arsip upload selesai diproses. Total file diarsipkan: " + archivedCount);
            if (archivedCount > 0) {
                System.out.println("Arsip upload bulanan berhasil diproses: " + archivedCount + " file");
            }
        } catch (Exception e) {
            cronJobLogService.logFailure(logId, e);
        }
    }
}
