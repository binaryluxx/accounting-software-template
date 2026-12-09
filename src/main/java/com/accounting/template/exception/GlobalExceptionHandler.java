package com.accounting.template.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.servlet.FlashMap;
import org.springframework.web.servlet.support.RequestContextUtils;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

@ControllerAdvice
public class GlobalExceptionHandler {
    private static final Pattern ID_PATTERN = Pattern.compile(".*/([^/]+)/([^/]+)$");

    @ExceptionHandler(ResourceNotFoundException.class)
    public String handleNotFound(ResourceNotFoundException ex, Model model) {
        model.addAttribute("errorMessage", ex.getMessage());
        return "error/404";
    }

    @ExceptionHandler({UploadFileTooLargeException.class, MaxUploadSizeExceededException.class, MultipartException.class})
    public String handleUploadTooLarge(Exception ex, HttpServletRequest request) {
        FlashMap flashMap = RequestContextUtils.getOutputFlashMap(request);
        flashMap.put("errorMessage", "Ukuran file melebihi batas maksimal 3MB.");

        String requestUri = request.getRequestURI();
        if (requestUri != null && requestUri.matches("^/perjalanan/info/[^/]+/revisi$")) {
            flashMap.put("openInfoModal", true);
        }
        return "redirect:" + resolveRedirectTarget(requestUri);
    }

    @ExceptionHandler(Exception.class)
    public Object handleGeneral(Exception ex, Model model, HttpServletRequest request) {
        String requestUri = request != null ? request.getRequestURI() : null;
        if (requestUri != null && isBinaryEndpoint(requestUri)) {
            return ResponseEntity.internalServerError()
                .contentType(MediaType.TEXT_PLAIN)
                .body("Terjadi kesalahan saat memproses file: " + ex.getMessage());
        }
        model.addAttribute("errorMessage", "Terjadi kesalahan: " + ex.getMessage());
        return "error/500";
    }

    private boolean isBinaryEndpoint(String requestUri) {
        return requestUri.startsWith("/backup-arsip/")
            || requestUri.startsWith("/tagihan-bon/invoice/")
            || requestUri.matches("^/tagihan-bon/pelunasan/[^/]+/download$")
            || requestUri.startsWith("/gudang/export")
            || requestUri.startsWith("/perjalanan/export")
            || requestUri.startsWith("/tagihan-bon/export");
    }

    private String resolveRedirectTarget(String requestUri) {
        if (requestUri == null || requestUri.isBlank()) {
            return "/";
        }
        if (requestUri.matches("^/gudang/tambah$")) {
            return "/gudang/tambah";
        }
        if (requestUri.matches("^/gudang/update/[^/]+$")) {
            return requestUri;
        }
        if (requestUri.matches("^/perjalanan/tambah$")) {
            return "/perjalanan/tambah";
        }
        if (requestUri.matches("^/perjalanan/update/[^/]+$")) {
            return requestUri;
        }
        if (requestUri.matches("^/perjalanan/info/[^/]+/revisi$")) {
            String id = extractMiddleId(requestUri);
            return id != null ? "/perjalanan/detail/" + id : "/perjalanan";
        }
        if (requestUri.matches("^/tagihan-bon/pembayaran/[^/]+$")) {
            return requestUri;
        }
        return requestUri;
    }

    private String extractMiddleId(String requestUri) {
        Matcher matcher = ID_PATTERN.matcher(requestUri);
        if (!matcher.matches()) {
            return null;
        }
        return matcher.group(1);
    }
}
