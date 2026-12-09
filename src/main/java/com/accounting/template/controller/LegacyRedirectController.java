package com.accounting.template.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * URL lama /pengguna dialihkan permanen ke /user (rename modul User).
 */
@Controller
public class LegacyRedirectController {

    @GetMapping({"/pengguna", "/pengguna/**"})
    public String penggunaRedirect(HttpServletRequest request) {
        String uri = request.getRequestURI();
        String sisa = uri.length() > "/pengguna".length() ? uri.substring("/pengguna".length()) : "";
        String query = request.getQueryString();
        return "redirect:/user" + sisa + (query != null && !query.isBlank() ? "?" + query : "");
    }
}
