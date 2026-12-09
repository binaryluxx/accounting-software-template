package com.accounting.template.controller;

import com.accounting.template.model.Mitra;
import com.accounting.template.model.TransaksiKas;
import com.accounting.template.rbac.Permission;
import com.accounting.template.rbac.PermissionEvaluator;
import com.accounting.template.repository.MitraRepository;
import com.accounting.template.service.ExcelExportService;
import com.accounting.template.service.LaporanKeuanganService;
import com.accounting.template.service.PerjalananService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/laporan-keuangan")
public class LaporanKeuanganController {

    @Autowired private LaporanKeuanganService service;
    @Autowired private PerjalananService perjalananService;
    @Autowired private ExcelExportService excelExportService;
    @Autowired private MitraRepository mitraRepo;
    @Autowired private PermissionEvaluator perm;

    @GetMapping
    public String index(Model model,
                        @RequestParam(defaultValue = "") String mitraId,
                        @RequestParam(required = false) String bulan,
                        @RequestParam(required = false) LocalDate tanggalDari,
                        @RequestParam(required = false) LocalDate tanggalSampai) {
        Map<String, Object> periodFilter = perjalananService.resolvePeriodFilter(bulan, tanggalDari, tanggalSampai);
        LocalDate from = (LocalDate) periodFilter.get("from");
        LocalDate to = (LocalDate) periodFilter.get("to");

        boolean showModal = perm.has(Permission.LAPORAN_KEUANGAN_MODAL_VIEW);
        List<Map<String, Object>> tokoRows = service.buildTokoRows(from, to, mitraId);
        model.addAttribute("tokoRows", tokoRows);
        model.addAttribute("summary", service.buildSummary(tokoRows));
        model.addAttribute("akunRows", service.buildAkunRows());
        model.addAttribute("kasRows", service.listKas(from, to, showModal));
        model.addAttribute("kasSummary", service.buildKasSummary(from, to, showModal));
        model.addAttribute("labaRugi", service.buildLabaRugi(from, to, showModal));
        model.addAttribute("kasChart", service.buildKasChart(12));
        model.addAttribute("tipeOptions", LaporanKeuanganService.TIPE_OPTIONS);
        model.addAttribute("akunOptions", service.buildAkunOptions());
        model.addAttribute("showModal", showModal);
        model.addAttribute("canPost", perm.has(Permission.LAPORAN_KEUANGAN_POST));
        model.addAttribute("today", LocalDate.now());
        model.addAttribute("periodeLabel", service.periodeLabel(from, to));
        model.addAttribute("bulan", periodFilter.get("bulan"));
        model.addAttribute("tanggalDari", periodFilter.get("tanggalDari"));
        model.addAttribute("tanggalSampai", periodFilter.get("tanggalSampai"));
        model.addAttribute("mitraId", mitraId);
        model.addAttribute("mitraList", mitraOptions());
        model.addAttribute("activePage", "laporan-keuangan");
        return "laporan-keuangan/index";
    }

    @PostMapping("/kas")
    public String simpanKas(@ModelAttribute TransaksiKas req, Authentication auth, RedirectAttributes ra) {
        boolean owner = perm.has(Permission.LAPORAN_KEUANGAN_MODAL_VIEW);
        boolean tipeOwner = LaporanKeuanganService.TIPE_MODAL.equalsIgnoreCase(req.getTipe())
            || LaporanKeuanganService.TIPE_PEMUTIHAN.equalsIgnoreCase(req.getTipe());
        if (tipeOwner && !owner) {
            ra.addFlashAttribute("errorMessage", "Hanya owner yang bisa posting modal / pemutihan.");
            return "redirect:/laporan-keuangan";
        }
        if (!perm.has(Permission.LAPORAN_KEUANGAN_POST)) {
            ra.addFlashAttribute("errorMessage", "Anda tidak berhak posting transaksi kas.");
            return "redirect:/laporan-keuangan";
        }
        try {
            service.saveKas(req, auth != null ? auth.getName() : "system");
            ra.addFlashAttribute("successMessage", "Transaksi kas berhasil disimpan.");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/laporan-keuangan";
    }

    @PostMapping("/kas/hapus/{id}")
    public String hapusKas(@PathVariable String id, RedirectAttributes ra) {
        if (!perm.has(Permission.LAPORAN_KEUANGAN_POST)) {
            ra.addFlashAttribute("errorMessage", "Anda tidak berhak menghapus transaksi kas.");
            return "redirect:/laporan-keuangan";
        }
        TransaksiKas trx = service.findKas(id);
        boolean tipeOwner = LaporanKeuanganService.TIPE_MODAL.equalsIgnoreCase(trx.getTipe())
            || LaporanKeuanganService.TIPE_PEMUTIHAN.equalsIgnoreCase(trx.getTipe());
        if (tipeOwner && !perm.has(Permission.LAPORAN_KEUANGAN_MODAL_VIEW)) {
            ra.addFlashAttribute("errorMessage", "Hanya owner yang bisa menghapus modal / pemutihan.");
            return "redirect:/laporan-keuangan";
        }
        service.deleteKas(id);
        ra.addFlashAttribute("successMessage", "Transaksi kas dihapus.");
        return "redirect:/laporan-keuangan";
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> exportExcel(@RequestParam(defaultValue = "") String mitraId,
                                              @RequestParam(required = false) String bulan,
                                              @RequestParam(required = false) LocalDate tanggalDari,
                                              @RequestParam(required = false) LocalDate tanggalSampai) {
        Map<String, Object> periodFilter = perjalananService.resolvePeriodFilter(bulan, tanggalDari, tanggalSampai);
        LocalDate from = (LocalDate) periodFilter.get("from");
        LocalDate to = (LocalDate) periodFilter.get("to");
        List<Map<String, Object>> tokoRows = service.buildTokoRows(from, to, mitraId);
        List<Map<String, Object>> akunRows = service.buildAkunRows();
        boolean showModal = perm.has(Permission.LAPORAN_KEUANGAN_MODAL_VIEW);
        byte[] content = excelExportService.exportLaporanKeuangan(
            tokoRows,
            akunRows,
            service.listKas(from, to, showModal),
            service.buildKasSummary(from, to, showModal),
            service.buildLabaRugi(from, to, showModal),
            service.periodeLabel(from, to));

        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
            .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename("laporan-keuangan.xlsx").build().toString())
            .body(content);
    }

    private List<Mitra> mitraOptions() {
        return mitraRepo.findAll(Sort.by(Sort.Direction.ASC, "namaToko"));
    }
}
