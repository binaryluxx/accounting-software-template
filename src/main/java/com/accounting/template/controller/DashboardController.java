package com.accounting.template.controller;

import org.springframework.beans.factory.annotation.Autowired;
import com.accounting.template.service.DashboardService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;
import java.util.Map;

@Controller
public class DashboardController {

    @Autowired
    private DashboardService dashboardService;

    @GetMapping({"/", "/dashboard"})
    public String dashboard(
            @RequestParam(required = false) String bulan,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate tanggalDari,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate tanggalSampai,
            Model model) {
        Map<String, Object> summaryFilter = dashboardService.resolveSummaryFilter(bulan, tanggalDari, tanggalSampai);

        model.addAttribute("activePage", "dashboard");
        model.addAttribute("summary", dashboardService.getSummary(
            (LocalDate) summaryFilter.get("from"),
            (LocalDate) summaryFilter.get("to")
        ));
        model.addAttribute("summaryFilter", summaryFilter);
        model.addAttribute("recentLog", dashboardService.getRecentLog());
        model.addAttribute("todayReminderWidget", dashboardService.getTodayReminderWidget());
        model.addAttribute("paymentSummaryWidget", dashboardService.getPaymentSummary(
            (LocalDate) summaryFilter.get("from"),
            (LocalDate) summaryFilter.get("to")
        ));
        model.addAttribute("dueSoonWidget", dashboardService.getJatuhTempoTerdekatWidget());
        model.addAttribute("perjalananActionWidget", dashboardService.getPerjalananPerluTindakan(
            (LocalDate) summaryFilter.get("from"),
            (LocalDate) summaryFilter.get("to")
        ));
        boolean isFilterActive = Boolean.TRUE.equals(summaryFilter.get("isFilterActive"));
        model.addAttribute("chartData", dashboardService.getChart7Hari(
            isFilterActive ? (LocalDate) summaryFilter.get("from") : null,
            isFilterActive ? (LocalDate) summaryFilter.get("to") : null
        ));
        return "dashboard/index";
    }
}
