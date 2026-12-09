package com.accounting.template.controller;

import com.accounting.template.constant.PengantaranVia;
import com.accounting.template.model.Mitra;
import com.accounting.template.model.Perjalanan;
import com.accounting.template.repository.MitraRepository;
import com.accounting.template.service.ExcelExportService;
import com.accounting.template.service.EstimasiJarakService;
import com.accounting.template.service.OptimasiRuteService;
import com.accounting.template.service.PerjalananService;
import com.accounting.template.service.RuteService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/rute")
public class RuteController {

    @Autowired private PerjalananService perjalananService;
    @Autowired private RuteService ruteService;
    @Autowired private ExcelExportService excelExportService;
    @Autowired private OptimasiRuteService optimasiRuteService;
    @Autowired private EstimasiJarakService estimasiJarakService;
    @Autowired private MitraRepository mitraRepo;

    @GetMapping
    public String index(Model model,
                        @RequestParam(defaultValue = "") String keyword,
                        @RequestParam(defaultValue = "") String moda,
                        @RequestParam(required = false) String bulan,
                        @RequestParam(required = false) LocalDate tanggalDari,
                        @RequestParam(required = false) LocalDate tanggalSampai,
                        @RequestParam(defaultValue = "0") int page,
                        @RequestParam(defaultValue = "10") int size) {
        Map<String, Object> periodFilter = perjalananService.resolvePeriodFilter(bulan, tanggalDari, tanggalSampai);
        LocalDate from = (LocalDate) periodFilter.get("from");
        LocalDate to = (LocalDate) periodFilter.get("to");

        List<Perjalanan> perjalanan = perjalananService.findAllForExport(keyword, null, null, from, to).stream()
            .filter(item -> moda == null || moda.isBlank() || moda.equalsIgnoreCase(item.getModaTransportasi()))
            .toList();

        List<Map<String, Object>> rows = ruteService.buildRows(perjalanan);
        Map<String, Object> summary = ruteService.buildSummary(rows);

        int total = rows.size();
        int fromIndex = Math.min(page * size, total);
        int toIndex = Math.min(fromIndex + size, total);
        List<Map<String, Object>> pageRows = rows.subList(fromIndex, toIndex);

        model.addAttribute("data", pageRows);
        model.addAttribute("keyword", keyword);
        model.addAttribute("moda", moda);
        model.addAttribute("bulan", periodFilter.get("bulan"));
        model.addAttribute("tanggalDari", periodFilter.get("tanggalDari"));
        model.addAttribute("tanggalSampai", periodFilter.get("tanggalSampai"));
        model.addAttribute("periodFilter", periodFilter);
        model.addAttribute("summary", summary);
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", size > 0 ? (int) Math.ceil((double) total / size) : 1);
        model.addAttribute("modaList", PengantaranVia.getAllAsMap());
        model.addAttribute("activePage", "rute");
        model.addAttribute("tab", "laporan");
        return "rute/index";
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> exportExcel(@RequestParam(defaultValue = "") String keyword,
                                              @RequestParam(defaultValue = "") String moda,
                                              @RequestParam(required = false) String bulan,
                                              @RequestParam(required = false) LocalDate tanggalDari,
                                              @RequestParam(required = false) LocalDate tanggalSampai) {
        Map<String, Object> periodFilter = perjalananService.resolvePeriodFilter(bulan, tanggalDari, tanggalSampai);
        LocalDate from = (LocalDate) periodFilter.get("from");
        LocalDate to = (LocalDate) periodFilter.get("to");
        List<Perjalanan> perjalanan = perjalananService.findAllForExport(keyword, null, null, from, to).stream()
            .filter(item -> moda == null || moda.isBlank() || moda.equalsIgnoreCase(item.getModaTransportasi()))
            .toList();
        byte[] content = excelExportService.exportRute(ruteService.buildRows(perjalanan));

        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
            .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename("export-rute.xlsx").build().toString())
            .body(content);
    }

    @GetMapping("/rencana")
    public String rencana(Model model) {
        populateRencana(model, null, List.of());
        return "rute/rencana";
    }

    @PostMapping("/rencana/hitung")
    public String hitungRencana(@RequestParam(required = false) List<String> mitraIds,
                                @RequestParam(defaultValue = "") String origin,
                                Model model) {
        populateRencana(model, origin, mitraIds);
        if (mitraIds == null || mitraIds.isEmpty()) {
            model.addAttribute("errorMessage", "Pilih minimal 1 mitra untuk menghitung rute optimal.");
            return "rute/rencana";
        }
        try {
            model.addAttribute("hasil", optimasiRuteService.rencanaRute(origin, mitraIds));
        } catch (Exception e) {
            model.addAttribute("errorMessage", e.getMessage());
        }
        return "rute/rencana";
    }

    private void populateRencana(Model model, String origin, List<String> mitraIds) {
        Object alamatDefault = estimasiJarakService.infoTitikAsal().get("alamat");
        List<Map<String, Object>> mitraList = new ArrayList<>();
        for (Mitra mitra : mitraRepo.findAll(Sort.by(Sort.Direction.ASC, "namaToko"))) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", mitra.getId());
            row.put("nama", mitra.getNamaToko());
            row.put("alamat", mitra.getAlamat() != null && !mitra.getAlamat().isBlank() ? mitra.getAlamat() : "-");
            row.put("linkMaps", mitra.getLinkMaps());
            row.put("punyaKoordinat", mitra.getLatitude() != null && mitra.getLongitude() != null);
            mitraList.add(row);
        }
        model.addAttribute("mitraList", mitraList);
        model.addAttribute("originDefault", alamatDefault != null ? alamatDefault : "");
        model.addAttribute("origin", origin != null && !origin.isBlank() ? origin : (alamatDefault != null ? alamatDefault : ""));
        model.addAttribute("mitraIdsTerpilih", mitraIds != null ? mitraIds : List.of());
        model.addAttribute("activePage", "rute");
        model.addAttribute("tab", "rencana");
    }
}
