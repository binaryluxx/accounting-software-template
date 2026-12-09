package com.accounting.template.service;

import com.accounting.template.exception.UploadFileTooLargeException;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Iterator;
import java.util.Locale;

@Service
public class UploadStorageService {

    private static final DateTimeFormatter FOLDER_DATE_FORMAT = DateTimeFormatter.ofPattern("dd-MM-yyyy");
    private static final float JPEG_QUALITY = 0.85f;
    private static final long MAX_UPLOAD_SIZE_BYTES = 3L * 1024L * 1024L;

    public String save(String moduleFolder, String ref, MultipartFile file, LocalDate folderDate) {
        try {
            validateFileSize(file);
            String dateFolder = (folderDate != null ? folderDate : LocalDate.now()).format(FOLDER_DATE_FORMAT);
            String uploadDir = "uploads/" + trimSlashes(moduleFolder) + "/" + dateFolder + "/";
            Path dir = Paths.get(uploadDir);
            Files.createDirectories(dir);

            String originalName = file.getOriginalFilename();
            String ext = originalName != null && originalName.contains(".")
                ? originalName.substring(originalName.lastIndexOf('.'))
                : "";
            String filename = sanitizeRef(ref) + "_" + System.currentTimeMillis() + ext;
            Path target = dir.resolve(filename);
            if (!saveCompressedImageIfPossible(file, target, ext)) {
                Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
            }
            return uploadDir + filename;
        } catch (IOException e) {
            throw new RuntimeException("Gagal menyimpan file upload", e);
        }
    }

    public void deleteIfExists(String relativePath) {
        // Penghapusan fisik file sekarang ditangani cron job arsip upload.
        // File dibiarkan tetap ada di storage aktif sampai berumur >= 30 hari,
        // lalu dipindahkan ke zip bulanan dan dihapus oleh scheduler.
    }

    public void cleanupEmptyUploadParents(Path dir) {
        if (dir == null) {
            return;
        }
        try {
            deleteEmptyParents(dir);
        } catch (IOException ignored) {
        }
    }

    public byte[] readBytes(String relativePath) {
        try {
            return Files.readAllBytes(resolveUploadFile(relativePath));
        } catch (IOException e) {
            throw new RuntimeException("Gagal membaca file upload", e);
        }
    }

    public String detectContentType(String relativePath) {
        try {
            Path file = resolveUploadFile(relativePath);
            String contentType = Files.probeContentType(file);
            if (contentType == null || "application/octet-stream".equalsIgnoreCase(contentType)) {
                String filename = file.getFileName().toString().toLowerCase(Locale.ROOT);
                if (filename.endsWith(".pdf")) {
                    return "application/pdf";
                }
                if (filename.endsWith(".png")) {
                    return "image/png";
                }
                if (filename.endsWith(".jpg") || filename.endsWith(".jpeg")) {
                    return "image/jpeg";
                }
                if (filename.endsWith(".webp")) {
                    return "image/webp";
                }
            }
            return contentType != null ? contentType : "application/octet-stream";
        } catch (IOException e) {
            throw new RuntimeException("Gagal mendeteksi tipe file upload", e);
        }
    }

    private void deleteEmptyParents(Path dir) throws IOException {
        Path uploadsRoot = Paths.get("uploads").toAbsolutePath().normalize();
        Path current = dir;
        while (current != null) {
            Path normalized = current.toAbsolutePath().normalize();
            if (!normalized.startsWith(uploadsRoot) || normalized.equals(uploadsRoot)) {
                break;
            }
            if (Files.exists(current) && isDirectoryEmpty(current)) {
                Files.deleteIfExists(current);
                current = current.getParent();
                continue;
            }
            break;
        }
    }

    private boolean isDirectoryEmpty(Path dir) throws IOException {
        try (var stream = Files.list(dir)) {
            return stream.findAny().isEmpty();
        }
    }

    private String sanitizeRef(String ref) {
        return (ref != null ? ref : "file").replace("/", "-").replace("\\", "-").replace(":", "-");
    }

    private String trimSlashes(String value) {
        return value.replace("\\", "/").replaceAll("^/+", "").replaceAll("/+$", "");
    }

    private boolean saveCompressedImageIfPossible(MultipartFile file, Path target, String ext) throws IOException {
        String extension = normalizeExtension(ext);
        if (!isCompressibleImage(extension)) {
            return false;
        }

        BufferedImage image;
        try (InputStream inputStream = file.getInputStream()) {
            image = ImageIO.read(inputStream);
        }
        if (image == null) {
            return false;
        }

        BufferedImage outputImage = ensureCompatibleImage(image, extension);
        ImageWriter writer = findWriter(extension);
        if (writer == null) {
            return false;
        }

        try (ImageOutputStream outputStream = ImageIO.createImageOutputStream(Files.newOutputStream(target))) {
            writer.setOutput(outputStream);
            ImageWriteParam writeParam = writer.getDefaultWriteParam();
            configureCompression(writeParam, extension);
            writer.write(null, new IIOImage(outputImage, null, null), writeParam);
            return true;
        } finally {
            writer.dispose();
        }
    }

    private void configureCompression(ImageWriteParam writeParam, String extension) {
        if (!writeParam.canWriteCompressed()) {
            return;
        }
        writeParam.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
        if ("jpg".equals(extension) || "jpeg".equals(extension)) {
            writeParam.setCompressionQuality(JPEG_QUALITY);
            return;
        }
        if ("png".equals(extension) && writeParam.getCompressionTypes() != null && writeParam.getCompressionTypes().length > 0) {
            writeParam.setCompressionType(writeParam.getCompressionTypes()[0]);
        }
    }

    private BufferedImage ensureCompatibleImage(BufferedImage image, String extension) {
        if ("png".equals(extension)) {
            return image;
        }
        if (image.getType() == BufferedImage.TYPE_INT_RGB) {
            return image;
        }
        BufferedImage rgbImage = new BufferedImage(image.getWidth(), image.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = rgbImage.createGraphics();
        try {
            graphics.setColor(Color.WHITE);
            graphics.fillRect(0, 0, image.getWidth(), image.getHeight());
            graphics.drawImage(image, 0, 0, null);
        } finally {
            graphics.dispose();
        }
        return rgbImage;
    }

    private ImageWriter findWriter(String extension) {
        Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName(extension);
        return writers.hasNext() ? writers.next() : null;
    }

    private boolean isCompressibleImage(String extension) {
        return "jpg".equals(extension) || "jpeg".equals(extension) || "png".equals(extension);
    }

    private String normalizeExtension(String ext) {
        return ext == null ? "" : ext.replace(".", "").trim().toLowerCase(Locale.ROOT);
    }

    private void validateFileSize(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return;
        }
        if (file.getSize() > MAX_UPLOAD_SIZE_BYTES) {
            throw new UploadFileTooLargeException("Ukuran file melebihi batas maksimal 3MB.");
        }
    }

    private Path resolveUploadFile(String relativePath) {
        if (relativePath == null || relativePath.isBlank()) {
            throw new IllegalArgumentException("Path file upload tidak valid");
        }
        Path uploadsRoot = Paths.get("uploads").toAbsolutePath().normalize();
        Path resolved = Paths.get(relativePath).toAbsolutePath().normalize();
        if (!resolved.startsWith(uploadsRoot) || !Files.exists(resolved) || Files.isDirectory(resolved)) {
            throw new IllegalArgumentException("File upload tidak ditemukan");
        }
        return resolved;
    }
}
