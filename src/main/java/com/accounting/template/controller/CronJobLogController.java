package com.accounting.template.controller;

import com.accounting.template.model.CronJobLog;
import com.accounting.template.service.CronJobLogService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/log-cron")
public class CronJobLogController {

    @Autowired private CronJobLogService cronJobLogService;

    @GetMapping
    public String index(Model model,
                        @RequestParam(defaultValue = "") String jobName,
                        @RequestParam(defaultValue = "") String status,
                        @RequestParam(defaultValue = "0") int page,
                        @RequestParam(defaultValue = "10") int size) {
        Page<CronJobLog> data = cronJobLogService.findAll(jobName, status, page, size);
        model.addAttribute("data", data);
        model.addAttribute("filterJobName", jobName);
        model.addAttribute("filterStatus", status);
        model.addAttribute("currentPage", page);
        model.addAttribute("pageSize", size);
        model.addAttribute("activePage", "log-cron");
        return "log-cron/index";
    }
}
