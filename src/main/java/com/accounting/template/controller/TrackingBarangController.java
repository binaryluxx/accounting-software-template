package com.accounting.template.controller;

import com.accounting.template.constant.JenisBarang;
import com.accounting.template.constant.UkuranBarang;
import com.accounting.template.dto.response.TrackingKategoriEvent;
import com.accounting.template.service.ExcelExportService;
import com.accounting.template.service.TrackingBarangService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;
import java.util.Map;

@Controller
@RequestMapping("/tracking-barang")
public class TrackingBarangController {

    @Autowired private TrackingBarangService trackingBarangService;
    @Autowired private ExcelExportService excelExportService;

    @GetMapping
    public String index(Model model,
                        @RequestParam(required = false) String jenisBarang,
                        @RequestParam(required = false) String ukuranBarang,
                        @RequestParam(required = false) LocalDate tanggalDari,
                        @RequestParam(required = false) LocalDate tanggalSampai) {
        Map<String, Object> data = trackingBarangService.buildPageData(jenisBarang, ukuranBarang, tanggalDari, tanggalSampai);
        model.addAllAttributes(data);
        model.addAttribute("jenisBarangList", JenisBarang.getAllAsMap());
        model.addAttribute("ukuranByJenis", UkuranBarang.getByJenisAsMap());
        model.addAttribute("activePage", "tracking-barang");
        return "tracking/index";
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> export(@RequestParam(required = false) String jenisBarang,
                                         @RequestParam(required = false) String ukuranBarang,
                                         @RequestParam(required = false) LocalDate tanggalDari,
                                         @RequestParam(required = false) LocalDate tanggalSampai) {
        Map<String, Object> data = trackingBarangService.buildPageData(jenisBarang, ukuranBarang, tanggalDari, tanggalSampai);
        @SuppressWarnings("unchecked")
        var timeline = (java.util.List<TrackingKategoriEvent>) data.get("timeline");
        String kategoriLabel = (String) data.get("selectedKategoriLabel");
        String periodeLabel = (String) data.get("periodeLabel");
        Integer stokDasarSaatIni = (Integer) data.get("stokDasarSaatIni");
        Integer stokTersediaSaatIni = (Integer) data.get("stokTersediaSaatIni");
        Integer totalMasukPeriode = (Integer) data.get("totalMasukPeriode");
        Integer totalKeluarPeriode = (Integer) data.get("totalKeluarPeriode");
        byte[] bytes = excelExportService.exportTrackingBarang(
            timeline,
            kategoriLabel,
            periodeLabel,
            stokDasarSaatIni,
            stokTersediaSaatIni,
            totalMasukPeriode,
            totalKeluarPeriode
        );
        String filename = "tracking-kategori-barang.xlsx";
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + filename)
            .contentType(MediaType.APPLICATION_OCTET_STREAM)
            .body(bytes);
    }
}
