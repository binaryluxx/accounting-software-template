package com.accounting.template.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URI;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileTime;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;

@Service
public class UploadArchiveService {

    private static final DateTimeFormatter FOLDER_DATE_FORMAT = DateTimeFormatter.ofPattern("dd-MM-yyyy");
    private static final DateTimeFormatter ZIP_MONTH_FORMAT = DateTimeFormatter.ofPattern("yyyyMM");
    private static final ZoneId ZONE_ID = ZoneId.of("Asia/Jakarta");

    @Autowired private UploadStorageService uploadStorageService;

    public int archiveExpiredUploads() {
        Path uploadsRoot = Paths.get("uploads").toAbsolutePath().normalize();
        if (!Files.exists(uploadsRoot)) {
            return 0;
        }

        LocalDate thresholdDate = LocalDate.now(ZONE_ID).minusDays(30);
        int archivedCount = 0;

        try (Stream<Path> stream = Files.walk(uploadsRoot)) {
            for (Path file : stream.filter(Files::isRegularFile).toList()) {
                if (!isArchivableUpload(file)) {
                    continue;
                }

                LocalDate fileDate = resolveFileDate(uploadsRoot, file);
                if (fileDate == null || fileDate.isAfter(thresholdDate)) {
                    continue;
                }

                archiveAndDeleteFile(uploadsRoot, file, fileDate);
                archivedCount++;
            }
        } catch (IOException e) {
            throw new RuntimeException("Gagal memproses arsip file uploads", e);
        }

        return archivedCount;
    }

    private void archiveAndDeleteFile(Path uploadsRoot, Path file, LocalDate fileDate) {
        Path zipFile = buildZipPath(fileDate);
        Path relativePath = uploadsRoot.relativize(file);

        Map<String, String> env = new HashMap<>();
        env.put("create", "true");
        URI zipUri = URI.create("jar:" + zipFile.toUri());

        try (FileSystem zipFs = FileSystems.newFileSystem(zipUri, env)) {
            Path zipEntry = zipFs.getPath("/" + relativePath.toString().replace("\\", "/"));
            if (zipEntry.getParent() != null) {
                Files.createDirectories(zipEntry.getParent());
            }
            Files.deleteIfExists(zipEntry);
            Files.copy(file, zipEntry, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new RuntimeException("Gagal memindahkan file ke zip arsip: " + file, e);
        }

        try {
            Files.deleteIfExists(file);
            uploadStorageService.cleanupEmptyUploadParents(file.getParent());
        } catch (IOException e) {
            throw new RuntimeException("Gagal menghapus file upload setelah diarsipkan: " + file, e);
        }
    }

    private Path buildZipPath(LocalDate fileDate) {
        String monthFolder = fileDate.format(ZIP_MONTH_FORMAT);
        Path dir = Paths.get("backup", "uploads-archive", monthFolder);
        try {
            Files.createDirectories(dir);
        } catch (IOException e) {
            throw new RuntimeException("Gagal membuat folder backup upload", e);
        }
        return dir.resolve("uploads-archive-" + monthFolder + ".zip").toAbsolutePath().normalize();
    }

    private boolean isArchivableUpload(Path file) {
        String ext = getExtension(file.getFileName().toString());
        return switch (ext) {
            case "pdf", "jpg", "jpeg", "png", "webp" -> true;
            default -> false;
        };
    }

    private LocalDate resolveFileDate(Path uploadsRoot, Path file) {
        Path relative = uploadsRoot.relativize(file);
        for (Path part : relative) {
            String value = part.toString();
            if (looksLikeDateFolder(value)) {
                try {
                    return LocalDate.parse(value, FOLDER_DATE_FORMAT);
                } catch (DateTimeParseException ignored) {
                }
            }
        }
        try {
            FileTime lastModified = Files.getLastModifiedTime(file);
            return Instant.ofEpochMilli(lastModified.toMillis()).atZone(ZONE_ID).toLocalDate();
        } catch (IOException e) {
            return null;
        }
    }

    private boolean looksLikeDateFolder(String value) {
        return value != null && value.matches("\\d{2}-\\d{2}-\\d{4}");
    }

    private String getExtension(String filename) {
        int idx = filename.lastIndexOf('.');
        if (idx < 0 || idx == filename.length() - 1) {
            return "";
        }
        return filename.substring(idx + 1).toLowerCase(Locale.ROOT);
    }
}
