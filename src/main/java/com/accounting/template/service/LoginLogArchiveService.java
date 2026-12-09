package com.accounting.template.service;

import com.accounting.template.model.LoginLog;
import com.accounting.template.repository.LoginLogRepository;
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
public class LoginLogArchiveService {

    private static final DateTimeFormatter FOLDER_DATE_FORMAT = DateTimeFormatter.ofPattern("dd-MM-yyyy");
    private static final DateTimeFormatter FILE_DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter LOG_DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    @Autowired private LoginLogRepository repo;

    public int archiveExpiredLogs() {
        LocalDate archiveDate = LocalDate.now();
        LocalDateTime cutoff = archiveDate.minusDays(10).atStartOfDay();
        List<LoginLog> expiredLogs = repo.findByCreatedAtBeforeOrderByCreatedAtAsc(cutoff);
        if (expiredLogs.isEmpty()) {
            return 0;
        }

        Path archiveFile = buildArchiveFilePath(archiveDate);
        writeArchiveFile(archiveFile, archiveDate, cutoff, expiredLogs);
        repo.deleteAll(expiredLogs);
        return expiredLogs.size();
    }

    private Path buildArchiveFilePath(LocalDate archiveDate) {
        Path dir = Paths.get("backup", "login-log-archive", archiveDate.format(FOLDER_DATE_FORMAT));
        try {
            Files.createDirectories(dir);
        } catch (IOException e) {
            throw new RuntimeException("Gagal membuat folder arsip log login", e);
        }
        return dir.resolve("login-log-archive-" + archiveDate.format(FILE_DATE_FORMAT) + ".txt");
    }

    private void writeArchiveFile(Path archiveFile, LocalDate archiveDate, LocalDateTime cutoff, List<LoginLog> logs) {
        StringBuilder builder = new StringBuilder();
        builder.append("=== ARSIP LOG LOGIN ===").append(System.lineSeparator());
        builder.append("Tanggal arsip : ").append(archiveDate.format(FILE_DATE_FORMAT)).append(System.lineSeparator());
        builder.append("Cutoff        : sebelum ").append(cutoff.format(LOG_DATE_FORMAT)).append(System.lineSeparator());
        builder.append("Total record  : ").append(logs.size()).append(System.lineSeparator());
        builder.append(System.lineSeparator());

        for (LoginLog log : logs) {
            builder.append("[")
                .append(log.getCreatedAt() != null ? log.getCreatedAt().format(LOG_DATE_FORMAT) : "-")
                .append("] ");
            builder.append("username=").append(safe(log.getUsername())).append(" | ");
            builder.append("role=").append(safe(log.getRole())).append(" | ");
            builder.append("eventType=").append(safe(log.getEventType())).append(" | ");
            builder.append("ipAddress=").append(safe(log.getIpAddress())).append(System.lineSeparator());
            builder.append("userAgent=").append(safe(log.getUserAgent())).append(System.lineSeparator());
            builder.append("deskripsi=").append(safe(log.getDeskripsi())).append(System.lineSeparator());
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
            throw new RuntimeException("Gagal menulis file arsip log login", e);
        }
    }

    private String safe(String value) {
        return value == null || value.isBlank() ? "-" : value;
    }
}
