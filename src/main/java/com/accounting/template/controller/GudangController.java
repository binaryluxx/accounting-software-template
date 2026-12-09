package com.accounting.template.controller;

import com.accounting.template.constant.JenisBarang;
import com.accounting.template.constant.UkuranBarang;
import com.accounting.template.dto.request.StokMasukRequest;
import com.accounting.template.dto.request.VerifikasiRequest;
import com.accounting.template.model.StokMasuk;
import com.accounting.template.rbac.Permission;
import com.accounting.template.rbac.PermissionEvaluator;
import com.accounting.template.service.ExcelExportService;
import com.accounting.template.service.StokMasukService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.Map;
import java.util.List;

@Controller
@RequestMapping("/gudang")
public class GudangController {

    @Autowired private StokMasukService service;
    @Autowired private ExcelExportService excelExportService;
    @Autowired private PermissionEvaluator perm;

    @GetMapping
    public String index(Model model,
                        @RequestParam(defaultValue = "") String keyword,
                        @RequestParam(defaultValue = "") String status,
                        @RequestParam(required = false) String bulan,
                        @RequestParam(required = false) LocalDate tanggalDari,
                        @RequestParam(required = false) LocalDate tanggalSampai,
                        @RequestParam(defaultValue = "0") int page,
                        @RequestParam(defaultValue = "10") int size) {
        Map<String, Object> periodFilter = service.resolvePeriodFilter(bulan, tanggalDari, tanggalSampai);
        LocalDate filterFrom = (LocalDate) periodFilter.get("from");
        LocalDate filterTo = (LocalDate) periodFilter.get("to");
        Page<StokMasuk> data = service.findAll(keyword, status, filterFrom, filterTo, page, size);
        model.addAttribute("data", data);
        model.addAttribute("keyword", keyword);
        model.addAttribute("status", status);
        model.addAttribute("bulan", periodFilter.get("bulan"));
        model.addAttribute("tanggalDari", periodFilter.get("tanggalDari"));
        model.addAttribute("tanggalSampai", periodFilter.get("tanggalSampai"));
        model.addAttribute("periodFilter", periodFilter);
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", data.getTotalPages());
        model.addAttribute("pageSize", size);
        model.addAttribute("activePage", "gudang");
        model.addAttribute("summary", service.hitungStokSummary(filterFrom, filterTo));
        model.addAttribute("batchSummary", service.hitungBatchStatusSummary(filterFrom, filterTo));
        model.addAttribute("stockComposition", service.hitungKomposisiStokGudang());
        return "gudang/index";
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> exportExcel(@RequestParam(defaultValue = "") String keyword,
                                              @RequestParam(defaultValue = "") String status,
                                              @RequestParam(required = false) String bulan,
                                              @RequestParam(required = false) LocalDate tanggalDari,
                                              @RequestParam(required = false) LocalDate tanggalSampai) {
        Map<String, Object> periodFilter = service.resolvePeriodFilter(bulan, tanggalDari, tanggalSampai);
        LocalDate filterFrom = (LocalDate) periodFilter.get("from");
        LocalDate filterTo = (LocalDate) periodFilter.get("to");
        byte[] content = excelExportService.exportStokMasuk(service.findAllForExport(keyword, status, filterFrom, filterTo));

        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
            .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename("export-stok-masuk.xlsx").build().toString())
            .body(content);
    }

    @GetMapping("/tambah")
    public String tambahForm(Model model) {
        model.addAttribute("req", new StokMasukRequest());
        model.addAttribute("isEdit", false);
        model.addAttribute("activePage", "gudang");

        // Pass ukuran grouped by jenis for JS

        model.addAttribute("jenisBarangList", JenisBarang.getAllAsMap());
        model.addAttribute("ukuranByJenis", UkuranBarang.getByJenisAsMap());
        return "gudang/form";
    }

    @PostMapping(value = "/tambah", consumes = "multipart/form-data")
    public String tambahSave(@Valid @ModelAttribute("req") StokMasukRequest req,
                             BindingResult br,
                             @RequestParam(value = "foto", required = false) MultipartFile foto,
                             Model model, RedirectAttributes ra) {
        if (br.hasErrors() || req.getItems() == null || req.getItems().isEmpty()) {
            if (req.getItems() == null || req.getItems().isEmpty()) {
                model.addAttribute("itemError", "Minimal 1 item barang harus ditambahkan.");
            } else if (br.hasErrors()) {
                model.addAttribute("itemError", br.getAllErrors().get(0).getDefaultMessage());
            }
            model.addAttribute("isEdit", false);
            model.addAttribute("activePage", "gudang");
            model.addAttribute("jenisBarangList", JenisBarang.getAllAsMap());
            model.addAttribute("ukuranByJenis", UkuranBarang.getByJenisAsMap());
            model.addAttribute("existingItems", req.getItems() != null ? req.getItems() : List.of());
            return "gudang/form";
        }
        try {
            service.save(req, foto);
            ra.addFlashAttribute("successMessage", "Stok masuk berhasil ditambahkan!");
        } catch (Exception e) {
            model.addAttribute("itemError", e.getMessage());
            model.addAttribute("isEdit", false);
            model.addAttribute("activePage", "gudang");
            model.addAttribute("jenisBarangList", JenisBarang.getAllAsMap());
            model.addAttribute("ukuranByJenis", UkuranBarang.getByJenisAsMap());
            model.addAttribute("existingItems", req.getItems() != null ? req.getItems() : List.of());
            return "gudang/form";
        }
        return "redirect:/gudang";
    }

    @GetMapping("/update/{id}")
    public String updateForm(@PathVariable String id, Model model) {
        StokMasuk stok = service.findById(id);
        if (!hasGudangUpdatePermission(stok)) {
            return "redirect:/akses-ditolak";
        }
        model.addAttribute("stok", stok);
        model.addAttribute("req", service.toRequest(stok));
        model.addAttribute("existingItems", stok.getItems() != null ? stok.getItems() : List.of());
        model.addAttribute("id", id);
        model.addAttribute("isEdit", true);
        model.addAttribute("activePage", "gudang");
        model.addAttribute("jenisBarangList", JenisBarang.getAllAsMap());
        model.addAttribute("ukuranByJenis", UkuranBarang.getByJenisAsMap());
        return "gudang/form";
    }

    @PostMapping(value = "/update/{id}", consumes = "multipart/form-data")
    public String updateSave(@PathVariable String id,
                             @Valid @ModelAttribute("req") StokMasukRequest req,
                             BindingResult br,
                             @RequestParam(value = "foto", required = false) MultipartFile foto,
                             Model model, RedirectAttributes ra) {
        StokMasuk stok = service.findById(id);
        if (!hasGudangUpdatePermission(stok)) {
            ra.addFlashAttribute("errorMessage", "Anda tidak memiliki akses untuk aksi ini");
            return "redirect:/akses-ditolak";
        }
        if (br.hasErrors()) {
            if (req.getItems() == null || req.getItems().isEmpty()) {
                model.addAttribute("itemError", "Minimal 1 item barang harus ditambahkan.");
            } else {
                model.addAttribute("itemError", br.getAllErrors().get(0).getDefaultMessage());
            }
            model.addAttribute("stok", stok);
            model.addAttribute("id", id);
            model.addAttribute("isEdit", true);
            model.addAttribute("activePage", "gudang");
            model.addAttribute("jenisBarangList", JenisBarang.getAllAsMap());
            model.addAttribute("ukuranByJenis", UkuranBarang.getByJenisAsMap());
            model.addAttribute("existingItems", req.getItems() != null ? req.getItems() : List.of());
            return "gudang/form";
        }
        try {
            service.update(id, req, foto);
            ra.addFlashAttribute("successMessage", "Stok masuk berhasil diupdate!");
        } catch (Exception e) {
            model.addAttribute("itemError", e.getMessage());
            model.addAttribute("stok", stok);
            model.addAttribute("id", id);
            model.addAttribute("isEdit", true);
            model.addAttribute("activePage", "gudang");
            model.addAttribute("jenisBarangList", JenisBarang.getAllAsMap());
            model.addAttribute("ukuranByJenis", UkuranBarang.getByJenisAsMap());
            model.addAttribute("existingItems", req.getItems() != null ? req.getItems() : List.of());
            return "gudang/form";
        }
        return "redirect:/gudang";
    }

    private boolean hasGudangUpdatePermission(StokMasuk stok) {
        boolean isRevisionFlow = "DIVERIFIKASI".equalsIgnoreCase(stok.getStatus())
            || "DIREVISI".equalsIgnoreCase(stok.getStatus());
        Permission needed = isRevisionFlow ? Permission.GUDANG_SUBMIT_REVISION : Permission.GUDANG_EDIT;
        return perm.has(needed);
    }

    @PostMapping("/hapus/{id}")
    public String hapus(@PathVariable String id, RedirectAttributes ra) {
        try { service.delete(id); ra.addFlashAttribute("successMessage", "Stok masuk dihapus."); }
        catch (Exception e) { ra.addFlashAttribute("errorMessage", e.getMessage()); }
        return "redirect:/gudang";
    }

    @GetMapping("/verifikasi/{id}")
    public String verifikasiForm(@PathVariable String id, Model model) {
        if (!perm.has(Permission.GUDANG_DETAIL_VIEW)) {
            return "redirect:/akses-ditolak";
        }
        model.addAttribute("stok", service.findById(id));
        model.addAttribute("req", new VerifikasiRequest());
        model.addAttribute("activePage", "gudang");
        return "gudang/verifikasi";
    }

    @PostMapping("/verifikasi/{id}/terima")
    public String terima(@PathVariable String id, RedirectAttributes ra) {
        try { service.verifikasi(id); ra.addFlashAttribute("successMessage", "Stok masuk berhasil diterima!"); }
        catch (Exception e) { ra.addFlashAttribute("errorMessage", e.getMessage()); }
        return "redirect:/gudang";
    }

    @PostMapping("/verifikasi/{id}/tolak")
    public String tolak(@PathVariable String id, @ModelAttribute VerifikasiRequest req, RedirectAttributes ra) {
        try { service.tolak(id, req.getAlasan()); ra.addFlashAttribute("successMessage", "Stok masuk ditolak."); }
        catch (Exception e) { ra.addFlashAttribute("errorMessage", e.getMessage()); }
        return "redirect:/gudang";
    }
}
