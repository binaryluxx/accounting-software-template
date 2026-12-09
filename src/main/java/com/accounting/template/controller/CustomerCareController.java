package com.accounting.template.controller;

import com.accounting.template.service.CustomerCareService;
import com.accounting.template.service.ExcelExportService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Controller
@RequestMapping("/customer-care")
public class CustomerCareController {

    @Autowired private CustomerCareService service;
    @Autowired private ExcelExportService excelExportService;

    @GetMapping
    public String index(Model model,
                        @RequestParam(defaultValue = "") String keyword,
                        @RequestParam(defaultValue = "") String klasifikasi,
                        @RequestParam(defaultValue = "") String bulan,
                        @RequestParam(defaultValue = "0") int page,
                        @RequestParam(defaultValue = "20") int size) {
        YearMonth periode = parseBulan(bulan);
        Page<Map<String, Object>> data = service.findAll(keyword, klasifikasi, periode, page, size);

        model.addAttribute("data", data);
        model.addAttribute("keyword", keyword);
        model.addAttribute("klasifikasi", klasifikasi);
        model.addAttribute("bulan", periode.toString());
        model.addAttribute("bulanLabel", periode.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.forLanguageTag("id-ID"))));
        model.addAttribute("summary", service.getSummary(periode));
        model.addAttribute("klasifikasiList", CustomerCareService.SEMUA_KLASIFIKASI);
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", data.getTotalPages());
        model.addAttribute("activePage", "customer-care");
        return "customer-care/index";
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> exportExcel(@RequestParam(defaultValue = "") String keyword,
                                              @RequestParam(defaultValue = "") String klasifikasi,
                                              @RequestParam(defaultValue = "") String bulan) {
        YearMonth periode = parseBulan(bulan);
        String periodeLabel = periode.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.forLanguageTag("id-ID")));
        List<Map<String, Object>> rows = service.findAllForExport(keyword, klasifikasi, periode);
        byte[] content = excelExportService.exportCustomerCare(rows, periodeLabel);

        String namaFile = "customer-care-" + periode
            + (klasifikasi == null || klasifikasi.isBlank() ? "-semua-kategori" : "-" + klasifikasi.toLowerCase(Locale.ROOT).replace(' ', '-'))
            + ".xlsx";
        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
            .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(namaFile).build().toString())
            .body(content);
    }

    private YearMonth parseBulan(String bulan) {
        try {
            return bulan == null || bulan.isBlank() ? YearMonth.now() : YearMonth.parse(bulan.trim());
        } catch (Exception e) {
            return YearMonth.now();
        }
    }
}
