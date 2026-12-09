package com.accounting.template.service;

import com.accounting.template.dto.response.BackupArsipItem;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

@Service
public class BackupArsipService {

    private static final ZoneId ZONE_ID = ZoneId.of("Asia/Jakarta");
    private static final DateTimeFormatter UPDATED_AT_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    public List<BackupArsipItem> findAllArchives() {
        Path backupRoot = getBackupRoot();
        if (!Files.exists(backupRoot)) {
            return List.of();
        }

        try (Stream<Path> stream = Files.walk(backupRoot)) {
            return stream
                .filter(Files::isRegularFile)
                .filter(path -> {
                    String filename = path.getFileName().toString().toLowerCase(Locale.ROOT);
                    return filename.endsWith(".zip") || filename.endsWith(".txt");
                })
                .sorted(Comparator.comparing(this::safeLastModified).reversed())
                .map(path -> toItem(backupRoot, path))
                .toList();
        } catch (IOException e) {
            throw new RuntimeException("Gagal membaca daftar backup arsip", e);
        }
    }

    public Resource getArchiveResource(String relativePath) {
        if (relativePath == null || relativePath.isBlank()) {
            throw new IllegalArgumentException("Path backup tidak valid");
        }
        Path backupRoot = getBackupRoot();
        Path target = backupRoot.resolve(relativePath).normalize();
        if (!target.startsWith(backupRoot) || !Files.exists(target) || !Files.isRegularFile(target)) {
            throw new IllegalArgumentException("File backup tidak ditemukan");
        }
        return new FileSystemResource(target);
    }

    public String getDownloadFilename(String relativePath) {
        Path target = getBackupRoot().resolve(relativePath).normalize();
        return target.getFileName().toString();
    }

    private BackupArsipItem toItem(Path backupRoot, Path path) {
        BackupArsipItem item = new BackupArsipItem();
        Path relativePath = backupRoot.relativize(path);
        item.setRelativePath(relativePath.toString().replace("\\", "/"));
        item.setFolderBulan(relativePath.getNameCount() > 1 ? relativePath.getName(0).toString() : "-");
        item.setNamaFile(path.getFileName().toString());
        item.setUkuranLabel(formatBytes(sizeOf(path)));
        item.setUpdatedAtLabel(UPDATED_AT_FORMAT.format(safeLastModified(path).atZone(ZONE_ID)));
        return item;
    }

    private Path getBackupRoot() {
        return Paths.get("backup").toAbsolutePath().normalize();
    }

    private long sizeOf(Path path) {
        try {
            return Files.size(path);
        } catch (IOException e) {
            return 0L;
        }
    }

    private java.time.Instant safeLastModified(Path path) {
        try {
            return Files.getLastModifiedTime(path).toInstant();
        } catch (IOException e) {
            return java.time.Instant.EPOCH;
        }
    }

    private String formatBytes(long bytes) {
        if (bytes < 1024) return bytes + " B";
        double kb = bytes / 1024.0;
        if (kb < 1024) return String.format(Locale.US, "%.1f KB", kb);
        double mb = kb / 1024.0;
        if (mb < 1024) return String.format(Locale.US, "%.1f MB", mb);
        return String.format(Locale.US, "%.2f GB", mb / 1024.0);
    }
}
