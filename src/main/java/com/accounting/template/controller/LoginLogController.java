package com.accounting.template.controller;

import com.accounting.template.model.LoginLog;
import com.accounting.template.service.LoginLogService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/log-login")
public class LoginLogController {

    @Autowired private LoginLogService loginLogService;

    @GetMapping
    public String index(Model model,
                        @RequestParam(defaultValue = "") String username,
                        @RequestParam(defaultValue = "") String eventType,
                        @RequestParam(defaultValue = "0") int page,
                        @RequestParam(defaultValue = "10") int size) {
        Page<LoginLog> data = loginLogService.findAll(username, eventType, page, size);
        model.addAttribute("data", data);
        model.addAttribute("filterUsername", username);
        model.addAttribute("filterEventType", eventType);
        model.addAttribute("currentPage", page);
        model.addAttribute("pageSize", size);
        model.addAttribute("activePage", "log-login");
        return "login-log/index";
    }
}
