package com.accounting.template.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class AccessDeniedController {

    @GetMapping("/akses-ditolak")
    public String accessDenied(Model model) {
        model.addAttribute("activePage", "");
        return "error/403";
    }
}
