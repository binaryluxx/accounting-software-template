package com.accounting.template.service;

import com.accounting.template.dto.response.UploadBrowserItem;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

@Service
public class UploadBrowserService {

    private static final ZoneId ZONE_ID = ZoneId.of("Asia/Jakarta");
    private static final DateTimeFormatter UPDATED_AT_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    public List<UploadBrowserItem> listDirectory(String relativePath) {
        Path directory = resolveUploadPath(relativePath);
        if (!Files.exists(directory) || !Files.isDirectory(directory)) {
            throw new IllegalArgumentException("Folder upload tidak ditemukan");
        }

        try (Stream<Path> stream = Files.list(directory)) {
            return stream
                .sorted(Comparator
                    .comparing((Path path) -> !Files.isDirectory(path))
                    .thenComparing(path -> path.getFileName().toString().toLowerCase(Locale.ROOT)))
                .map(this::toItem)
                .toList();
        } catch (IOException e) {
            throw new RuntimeException("Gagal membaca folder uploads", e);
        }
    }

    public List<Map<String, String>> buildBreadcrumbs(String relativePath) {
        List<Map<String, String>> breadcrumbs = new ArrayList<>();
        Map<String, String> root = new LinkedHashMap<>();
        root.put("label", "uploads");
        root.put("path", "");
        breadcrumbs.add(root);

        if (relativePath == null || relativePath.isBlank()) {
            return breadcrumbs;
        }

        String[] parts = relativePath.replace("\\", "/").split("/");
        String current = "";
        for (String part : parts) {
            if (part == null || part.isBlank()) {
                continue;
            }
            current = current.isBlank() ? part : current + "/" + part;
            Map<String, String> crumb = new LinkedHashMap<>();
            crumb.put("label", part);
            crumb.put("path", current);
            breadcrumbs.add(crumb);
        }
        return breadcrumbs;
    }

    public String getParentPath(String relativePath) {
        if (relativePath == null || relativePath.isBlank() || !relativePath.contains("/")) {
            return "";
        }
        int lastSlash = relativePath.lastIndexOf('/');
        return lastSlash <= 0 ? "" : relativePath.substring(0, lastSlash);
    }

    public Resource getFileResource(String relativePath) {
        Path target = resolveUploadPath(relativePath);
        if (!Files.exists(target) || !Files.isRegularFile(target)) {
            throw new IllegalArgumentException("File uploads tidak ditemukan");
        }
        return new FileSystemResource(target);
    }

    public byte[] getFileBytes(String relativePath) {
        Path target = resolveUploadPath(relativePath);
        if (!Files.exists(target) || !Files.isRegularFile(target)) {
            throw new IllegalArgumentException("File uploads tidak ditemukan");
        }
        try {
            return Files.readAllBytes(target);
        } catch (IOException e) {
            throw new RuntimeException("Gagal membaca file uploads", e);
        }
    }

    public String getDownloadFilename(String relativePath) {
        return resolveUploadPath(relativePath).getFileName().toString();
    }

    public String detectContentType(String relativePath) {
        Path target = resolveUploadPath(relativePath);
        try {
            String contentType = Files.probeContentType(target);
            if (contentType != null
                && !contentType.isBlank()
                && !"application/octet-stream".equalsIgnoreCase(contentType)) {
                return contentType;
            }
        } catch (IOException ignored) {
        }
        String filename = target.getFileName().toString().toLowerCase(Locale.ROOT);
        if (filename.endsWith(".pdf")) return "application/pdf";
        if (filename.endsWith(".png")) return "image/png";
        if (filename.endsWith(".jpg") || filename.endsWith(".jpeg")) return "image/jpeg";
        if (filename.endsWith(".webp")) return "image/webp";
        if (filename.endsWith(".gif")) return "image/gif";
        return "application/octet-stream";
    }

    public Resource buildZipResource(List<String> relativePaths, String zipName) {
        if (relativePaths == null || relativePaths.isEmpty()) {
            throw new IllegalArgumentException("Belum ada file atau folder yang dipilih");
        }

        try (ByteArrayOutputStream byteOut = new ByteArrayOutputStream();
             ZipOutputStream zipOut = new ZipOutputStream(byteOut)) {
            for (String relativePath : relativePaths) {
                Path target = resolveUploadPath(relativePath);
                if (!Files.exists(target)) {
                    continue;
                }
                if (Files.isDirectory(target)) {
                    addDirectoryToZip(zipOut, target, target.getFileName().toString());
                } else {
                    addFileToZip(zipOut, target, target.getFileName().toString());
                }
            }
            zipOut.finish();
            return new ByteArrayResource(byteOut.toByteArray()) {
                @Override
                public String getFilename() {
                    return zipName;
                }
            };
        } catch (IOException e) {
            throw new RuntimeException("Gagal membuat zip dari folder uploads", e);
        }
    }

    public void deletePath(String relativePath) {
        if (relativePath == null || relativePath.isBlank()) {
            throw new IllegalArgumentException("Folder root uploads tidak boleh dihapus");
        }
        Path target = resolveUploadPath(relativePath);
        if (!Files.exists(target)) {
            throw new IllegalArgumentException("File atau folder uploads tidak ditemukan");
        }
        try {
            if (Files.isDirectory(target)) {
                deleteDirectoryRecursively(target);
            } else {
                Files.delete(target);
            }
        } catch (IOException e) {
            throw new RuntimeException("Gagal menghapus file/folder uploads", e);
        }
    }

    public Path resolveUploadPath(String relativePath) {
        Path root = getUploadRoot();
        Path target = (relativePath == null || relativePath.isBlank())
            ? root
            : root.resolve(relativePath).normalize();
        if (!target.startsWith(root)) {
            throw new IllegalArgumentException("Path uploads tidak valid");
        }
        return target;
    }

    public Path getUploadRoot() {
        return Paths.get("uploads").toAbsolutePath().normalize();
    }

    public UploadBrowserItem toItem(Path path) {
        UploadBrowserItem item = new UploadBrowserItem();
        item.setName(path.getFileName().toString());
        item.setRelativePath(getUploadRoot().relativize(path).toString().replace("\\", "/"));
        item.setDirectory(Files.isDirectory(path));
        item.setSizeLabel(Files.isDirectory(path) ? "Folder" : formatBytes(sizeOf(path)));
        item.setUpdatedAtLabel(UPDATED_AT_FORMAT.format(safeLastModified(path).atZone(ZONE_ID)));
        return item;
    }

    public void addDirectoryToZip(ZipOutputStream zipOut, Path directory, String entryPrefix) throws IOException {
        try (Stream<Path> stream = Files.walk(directory)) {
            for (Path path : stream.toList()) {
                if (Files.isDirectory(path)) {
                    continue;
                }
                String entryName = entryPrefix + "/" + directory.relativize(path).toString().replace("\\", "/");
                addFileToZip(zipOut, path, entryName);
            }
        }
    }

    public void addFileToZip(ZipOutputStream zipOut, Path file, String entryName) throws IOException {
        zipOut.putNextEntry(new ZipEntry(entryName));
        try (InputStream inputStream = Files.newInputStream(file)) {
            inputStream.transferTo(zipOut);
        }
        zipOut.closeEntry();
    }

    public long sizeOf(Path path) {
        try {
            return Files.size(path);
        } catch (IOException e) {
            return 0L;
        }
    }

    public java.time.Instant safeLastModified(Path path) {
        try {
            return Files.getLastModifiedTime(path).toInstant();
        } catch (IOException e) {
            return java.time.Instant.EPOCH;
        }
    }

    public String formatBytes(long bytes) {
        if (bytes < 1024) return bytes + " B";
        double kb = bytes / 1024.0;
        if (kb < 1024) return String.format(Locale.US, "%.1f KB", kb);
        double mb = kb / 1024.0;
        if (mb < 1024) return String.format(Locale.US, "%.1f MB", mb);
        return String.format(Locale.US, "%.2f GB", mb / 1024.0);
    }

    private void deleteDirectoryRecursively(Path directory) throws IOException {
        try (Stream<Path> stream = Files.walk(directory)) {
            stream.sorted(Comparator.reverseOrder())
                .forEach(path -> {
                    try {
                        Files.deleteIfExists(path);
                    } catch (IOException e) {
                        throw new RuntimeException(e);
                    }
                });
        } catch (RuntimeException e) {
            if (e.getCause() instanceof IOException ioException) {
                throw ioException;
            }
            throw e;
        }
    }
}
