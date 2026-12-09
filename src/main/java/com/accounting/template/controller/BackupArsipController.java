package com.accounting.template.controller;

import com.accounting.template.rbac.PermissionEvaluator;
import com.accounting.template.service.BackupArsipService;
import com.accounting.template.service.UploadBrowserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/backup-arsip")
public class BackupArsipController {

    @Autowired private BackupArsipService backupArsipService;
    @Autowired private UploadBrowserService uploadBrowserService;
    @Autowired private PermissionEvaluator perm;

    @GetMapping
    public String index(Model model,
                        @RequestParam(defaultValue = "arsip") String tab,
                        @RequestParam(defaultValue = "") String dir) {
        String activeTab = determineActiveTab(tab);
        if (perm.can("BACKUP_VIEW")) {
            model.addAttribute("data", backupArsipService.findAllArchives());
        }
        if (perm.can("UPLOAD_STORAGE_VIEW")) {
            model.addAttribute("uploadItems", uploadBrowserService.listDirectory(dir));
            model.addAttribute("uploadBreadcrumbs", uploadBrowserService.buildBreadcrumbs(dir));
            model.addAttribute("uploadCurrentDir", dir);
            model.addAttribute("uploadParentDir", uploadBrowserService.getParentPath(dir));
        }
        model.addAttribute("activeTab", activeTab);
        model.addAttribute("activePage", "backup-arsip");
        return "backup/index";
    }

    @GetMapping("/download")
    public ResponseEntity<Resource> download(@RequestParam String path) {
        Resource resource = backupArsipService.getArchiveResource(path);
        String filename = backupArsipService.getDownloadFilename(path);
        return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_OCTET_STREAM)
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
            .body(resource);
    }

    @GetMapping("/uploads/download-file")
    public ResponseEntity<byte[]> downloadUploadFile(@RequestParam String path) {
        byte[] content = uploadBrowserService.getFileBytes(path);
        String filename = uploadBrowserService.getDownloadFilename(path);
        return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_OCTET_STREAM)
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
            .contentLength(content.length)
            .body(content);
    }

    @GetMapping("/uploads/preview")
    public ResponseEntity<byte[]> previewUploadFile(@RequestParam String path) {
        byte[] content = uploadBrowserService.getFileBytes(path);
        String filename = uploadBrowserService.getDownloadFilename(path);
        String contentType = uploadBrowserService.detectContentType(path);
        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType(contentType))
            .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + filename + "\"")
            .contentLength(content.length)
            .body(content);
    }

    @GetMapping("/uploads/download-folder")
    public ResponseEntity<Resource> downloadUploadFolder(@RequestParam String path) {
        String filename = buildZipFilename(path, "folder-uploads");
        Resource resource = uploadBrowserService.buildZipResource(List.of(path), filename);
        return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_OCTET_STREAM)
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
            .body(resource);
    }

    @GetMapping("/uploads/download-selected")
    public ResponseEntity<Resource> downloadSelectedUploads(@RequestParam("selectedPaths") List<String> selectedPaths,
                                                            @RequestParam(defaultValue = "uploads-terpilih.zip") String zipName) {
        String filename = sanitizeZipFilename(zipName);
        Resource resource = uploadBrowserService.buildZipResource(selectedPaths, filename);
        return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_OCTET_STREAM)
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
            .body(resource);
    }

    @PostMapping("/uploads/delete")
    public String deleteUpload(@RequestParam String path,
                               @RequestParam(defaultValue = "") String dir,
                               RedirectAttributes ra) {
        try {
            uploadBrowserService.deletePath(path);
            ra.addFlashAttribute("successMessage", "File/folder berhasil dihapus dari server.");
        } catch (Exception e) {
            ra.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/backup-arsip?tab=server&dir=" + dir;
    }

    public String determineActiveTab(String requestedTab) {
        boolean canViewArchive = perm.can("BACKUP_VIEW");
        boolean canViewUploads = perm.can("UPLOAD_STORAGE_VIEW");

        if ("server".equalsIgnoreCase(requestedTab) && canViewUploads) {
            return "server";
        }
        if ("arsip".equalsIgnoreCase(requestedTab) && canViewArchive) {
            return "arsip";
        }
        if (canViewArchive) {
            return "arsip";
        }
        return canViewUploads ? "server" : "arsip";
    }

    public String buildZipFilename(String relativePath, String fallback) {
        if (relativePath == null || relativePath.isBlank()) {
            return fallback + ".zip";
        }
        String sanitized = relativePath.replace("\\", "-").replace("/", "-").replace(" ", "-");
        return sanitized + ".zip";
    }

    public String sanitizeZipFilename(String zipName) {
        if (zipName == null || zipName.isBlank()) {
            return "uploads-terpilih.zip";
        }
        String sanitized = zipName.replace("\\", "-").replace("/", "-").replace(" ", "-");
        return sanitized.toLowerCase().endsWith(".zip") ? sanitized : sanitized + ".zip";
    }
}
