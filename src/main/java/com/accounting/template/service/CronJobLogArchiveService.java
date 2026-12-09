package com.accounting.template.service;

import com.accounting.template.model.CronJobLog;
import com.accounting.template.repository.CronJobLogRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class CronJobLogArchiveService {

    private static final DateTimeFormatter FOLDER_DATE_FORMAT = DateTimeFormatter.ofPattern("dd-MM-yyyy");
    private static final DateTimeFormatter FILE_DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter LOG_DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    @Autowired private CronJobLogRepository repo;

    public int archiveExpiredLogs() {
        LocalDate archiveDate = LocalDate.now();
        LocalDateTime cutoff = archiveDate.minusDays(7).atStartOfDay();
        List<CronJobLog> expiredLogs = repo.findByCreatedAtBeforeOrderByCreatedAtAsc(cutoff);
        if (expiredLogs.isEmpty()) {
            return 0;
        }

        Path archiveFile = buildArchiveFilePath(archiveDate);
        writeArchiveFile(archiveFile, archiveDate, cutoff, expiredLogs);
        repo.deleteAll(expiredLogs);
        return expiredLogs.size();
    }

    public Path buildArchiveFilePath(LocalDate archiveDate) {
        Path dir = Paths.get("backup", "cron-job-log-archive", archiveDate.format(FOLDER_DATE_FORMAT));
        try {
            Files.createDirectories(dir);
        } catch (IOException e) {
            throw new RuntimeException("Gagal membuat folder arsip log cron job", e);
        }
        return dir.resolve("cron-job-log-archive-" + archiveDate.format(FILE_DATE_FORMAT) + ".txt");
    }

    public void writeArchiveFile(Path archiveFile, LocalDate archiveDate, LocalDateTime cutoff, List<CronJobLog> logs) {
        StringBuilder builder = new StringBuilder();
        builder.append("=== ARSIP LOG CRON JOB ===").append(System.lineSeparator());
        builder.append("Tanggal arsip : ").append(archiveDate.format(FILE_DATE_FORMAT)).append(System.lineSeparator());
        builder.append("Cutoff        : sebelum ").append(cutoff.format(LOG_DATE_FORMAT)).append(System.lineSeparator());
        builder.append("Total record  : ").append(logs.size()).append(System.lineSeparator());
        builder.append(System.lineSeparator());

        for (CronJobLog log : logs) {
            builder.append("[")
                .append(log.getStartedAt() != null ? log.getStartedAt().format(LOG_DATE_FORMAT) : "-")
                .append("] ");
            builder.append("job=").append(safe(log.getJobName())).append(" | ");
            builder.append("cron=").append(safe(log.getCronExpression())).append(" | ");
            builder.append("status=").append(safe(log.getStatus())).append(" | ");
            builder.append("durasiMs=").append(log.getDurationMs() != null ? log.getDurationMs() : 0L).append(System.lineSeparator());
            builder.append("selesai=").append(log.getFinishedAt() != null ? log.getFinishedAt().format(LOG_DATE_FORMAT) : "-").append(System.lineSeparator());
            builder.append("pesan=").append(safe(log.getMessage())).append(System.lineSeparator());
            builder.append("id=").append(safe(log.getId())).append(System.lineSeparator());
            builder.append("------------------------------------------------------------").append(System.lineSeparator());
        }
        builder.append(System.lineSeparator());

        try {
            Files.writeString(
                archiveFile,
                builder.toString(),
                StandardCharsets.UTF_8,
                StandardOpenOption.CREATE,
                StandardOpenOption.APPEND
            );
        } catch (IOException e) {
            throw new RuntimeException("Gagal menulis file arsip log cron job", e);
        }
    }

    public String safe(String value) {
        return value == null || value.isBlank() ? "-" : value;
    }
}
