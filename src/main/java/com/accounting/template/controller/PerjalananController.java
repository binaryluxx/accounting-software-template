package com.accounting.template.controller;

import com.accounting.template.constant.PengantaranVia;
import com.accounting.template.dto.request.PerjalananInfoRequest;
import com.accounting.template.dto.request.PerjalananRequest;
import com.accounting.template.dto.request.VerifikasiRequest;
import com.accounting.template.service.ExcelExportService;
import com.accounting.template.service.PerjalananFormService;
import com.accounting.template.service.StokMasukService;
import com.accounting.template.service.EstimasiJarakService;
import com.accounting.template.service.OptimasiRuteService;
import com.accounting.template.repository.BonRepository;
import com.accounting.template.model.Perjalanan;
import com.accounting.template.service.PerjalananService;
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
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/perjalanan")
public class PerjalananController {

    @Autowired private PerjalananService service;
    @Autowired private BonRepository bonRepo;
    @Autowired private StokMasukService stokMasukService;
    @Autowired private PerjalananFormService perjalananFormService;
    @Autowired private ExcelExportService excelExportService;
    @Autowired private EstimasiJarakService estimasiJarakService;
    @Autowired private OptimasiRuteService optimasiRuteService;

    @GetMapping
    public String index(Model model,
                        @RequestParam(defaultValue = "") String keyword,
                        @RequestParam(defaultValue = "") String status,
                        @RequestParam(required = false) Integer jumlahBon,
                        @RequestParam(required = false) String bulan,
                        @RequestParam(required = false) LocalDate tanggalDari,
                        @RequestParam(required = false) LocalDate tanggalSampai,
                        @RequestParam(defaultValue = "0") int page,
                        @RequestParam(defaultValue = "10") int size) {
        Map<String, Object> periodFilter = service.resolvePeriodFilter(bulan, tanggalDari, tanggalSampai);
        LocalDate filterFrom = (LocalDate) periodFilter.get("from");
        LocalDate filterTo = (LocalDate) periodFilter.get("to");
        Page<Perjalanan> data = service.findAll(keyword, status, jumlahBon, filterFrom, filterTo, page, size);
        Map<String, Long> statusSummary = service.getStatusSummary(filterFrom, filterTo);
        model.addAttribute("data", data);
        model.addAttribute("keyword", keyword);
        model.addAttribute("status", status);
        model.addAttribute("jumlahBon", jumlahBon);
        model.addAttribute("bulan", periodFilter.get("bulan"));
        model.addAttribute("tanggalDari", periodFilter.get("tanggalDari"));
        model.addAttribute("tanggalSampai", periodFilter.get("tanggalSampai"));
        model.addAttribute("periodFilter", periodFilter);
        model.addAttribute("statusSummary", statusSummary);
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", data.getTotalPages());
        model.addAttribute("pageSize", size);
        model.addAttribute("activePage", "perjalanan");
        return "perjalanan/index";
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> exportExcel(@RequestParam(defaultValue = "") String keyword,
                                              @RequestParam(defaultValue = "") String status,
                                              @RequestParam(required = false) Integer jumlahBon,
                                              @RequestParam(required = false) String bulan,
                                              @RequestParam(required = false) LocalDate tanggalDari,
                                              @RequestParam(required = false) LocalDate tanggalSampai) {
        Map<String, Object> periodFilter = service.resolvePeriodFilter(bulan, tanggalDari, tanggalSampai);
        LocalDate filterFrom = (LocalDate) periodFilter.get("from");
        LocalDate filterTo = (LocalDate) periodFilter.get("to");
        List<com.accounting.template.model.Perjalanan> rows = service.findAllForExport(keyword, status, jumlahBon, filterFrom, filterTo);
        service.enrichWithActualTotals(rows);
        byte[] content = excelExportService.exportPerjalanan(rows);

        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
            .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename("export-perjalanan.xlsx").build().toString())
            .body(content);
    }

    @GetMapping("/detail/{id}")
    public String detail(@PathVariable String id, Model model) {
        Perjalanan pj = service.findById(id);
        List<com.accounting.template.model.Bon> bons = bonRepo.findByPerjalananIdOrderByCreatedAtAsc(id);
        List<com.accounting.template.model.Bon> bonBaruList = bons.stream()
            .filter(bon -> !Boolean.FALSE.equals(bon.getEditableDariPerjalanan()))
            .toList();
        List<com.accounting.template.model.Bon> bonExistingList = bons.stream()
            .filter(bon -> Boolean.FALSE.equals(bon.getEditableDariPerjalanan()))
            .toList();
        long bonLunas = bons.stream()
            .filter(bon -> bon.getPembayaran() != null
                && "Lunas".equalsIgnoreCase(bon.getPembayaran().getStatusPembayaran())
                && "TERVERIFIKASI".equalsIgnoreCase(bon.getPembayaran().getStatusVerifikasiPelunasan()))
            .count();
        long bonBelumLunas = bons.stream()
            .filter(bon -> bon.getPerjalananStatus() == null || !"DIBATALKAN".equalsIgnoreCase(bon.getPerjalananStatus()))
            .filter(bon -> bon.getPembayaran() == null
                || bon.getPembayaran().getStatusPembayaran() == null
                || !"Lunas".equalsIgnoreCase(bon.getPembayaran().getStatusPembayaran())
                || !"TERVERIFIKASI".equalsIgnoreCase(bon.getPembayaran().getStatusVerifikasiPelunasan()))
            .count();
        long bonMenungguRevisi = bons.stream()
            .filter(bon -> "MENUNGGU_VERIFIKASI".equalsIgnoreCase(bon.getRevisiStatus()))
            .count();
        long bonDibatalkan = bons.stream()
            .filter(bon -> "DIBATALKAN".equalsIgnoreCase(bon.getPerjalananStatus()))
            .count();

        // Header detail memakai angka dari bon asli, bukan field total_* yang bisa basi.
        pj.setTotalBon(bons.size());
        pj.setTotalUnit(bons.stream().mapToInt(bon -> bon.getTotalUnit() != null ? bon.getTotalUnit() : 0).sum());
        pj.setTotalNilai(bons.stream().mapToLong(bon -> bon.getTotalHarga() != null ? bon.getTotalHarga() : 0L).sum());

        model.addAttribute("pj", pj);
        model.addAttribute("bons", bons);
        model.addAttribute("bonBaruList", bonBaruList);
        model.addAttribute("bonExistingList", bonExistingList);
        model.addAttribute("bonBaruTotalUnit", bonBaruList.stream().mapToInt(bon -> bon.getTotalUnit() != null ? bon.getTotalUnit() : 0).sum());
        model.addAttribute("bonExistingTotalUnit", bonExistingList.stream().mapToInt(bon -> bon.getTotalUnit() != null ? bon.getTotalUnit() : 0).sum());
        model.addAttribute("bonBaruTotalNilai", bonBaruList.stream().mapToLong(bon -> bon.getTotalHarga() != null ? bon.getTotalHarga() : 0L).sum());
        model.addAttribute("bonExistingTotalNilai", bonExistingList.stream().mapToLong(bon -> bon.getTotalHarga() != null ? bon.getTotalHarga() : 0L).sum());
        model.addAttribute("bonLunas", bonLunas);
        model.addAttribute("bonBelumLunas", bonBelumLunas);
        model.addAttribute("bonMenungguRevisi", bonMenungguRevisi);
        model.addAttribute("bonDibatalkan", bonDibatalkan);

        // Rute tercepat otomatis dari daftar mitra pada perjalanan ini.
        List<String> mitraIdsPerjalanan = new ArrayList<>();
        for (com.accounting.template.model.Bon bon : bons) {
            if (bon.getMitraId() != null && !bon.getMitraId().isBlank() && !mitraIdsPerjalanan.contains(bon.getMitraId())) {
                mitraIdsPerjalanan.add(bon.getMitraId());
            }
        }
        if (!mitraIdsPerjalanan.isEmpty()) {
            try {
                model.addAttribute("ruteOptimal", optimasiRuteService.rencanaRuteCepat(null, mitraIdsPerjalanan));
            } catch (Exception e) {
                model.addAttribute("ruteOptimalError", e.getMessage());
            }
        }

        if (!model.containsAttribute("infoReq")) {
            model.addAttribute("infoReq", service.buildInfoRequest(pj));
        }
        model.addAttribute("canEditInfo", service.canSubmitInfoRevision(pj));
        model.addAttribute("hasPendingInfoDraft", service.hasPendingInfoDraft(pj));
        model.addAttribute("pengantaranViaList", PengantaranVia.getAllAsMap());
        model.addAttribute("activePage", "perjalanan");
        return "perjalanan/detail";
    }

    @GetMapping("/tambah")
    public String tambahForm(Model model) {
        model.addAttribute("req", new PerjalananRequest());
        model.addAttribute("isEdit", false);
        model.addAttribute("activePage", "perjalanan");
        perjalananFormService.populateFormData(model, null);
        return "perjalanan/form";
    }

    @PostMapping(value = "/tambah", consumes = "multipart/form-data")
    public String tambahSave(@Valid @ModelAttribute("req") PerjalananRequest req,
                             BindingResult br,
                             @RequestParam(value = "dokumentasi", required = false) MultipartFile dokumentasi,
                             Model model, RedirectAttributes ra) {
        boolean noNewBon = req.getItems() == null || req.getItems().isEmpty();
        boolean noSelectedBon = req.getSelectedBonIds() == null || req.getSelectedBonIds().stream().noneMatch(id -> id != null && !id.isBlank());
        if (br.hasErrors() || (noNewBon && noSelectedBon)) {
            if (noNewBon && noSelectedBon)
                model.addAttribute("itemError", "Minimal tambahkan 1 bon baru atau pilih 1 bon existing.");
            model.addAttribute("isEdit", false);
            model.addAttribute("activePage", "perjalanan");
            perjalananFormService.populateFormData(model, null);
            perjalananFormService.populateExistingRequestItems(model, req.getItems());
            return "perjalanan/form";
        }
        try {
            service.save(req, dokumentasi);
            ra.addFlashAttribute("successMessage", "Perjalanan berhasil ditambahkan!");
        } catch (Exception e) {
            ra.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/perjalanan";
    }

    @GetMapping("/update/{id}")
    public String updateForm(@PathVariable String id, Model model) {
        Perjalanan pj = service.findById(id);
        PerjalananRequest req = new PerjalananRequest();
        req.setTanggalBerangkat(pj.getTanggalBerangkat());
        req.setKeterangan(pj.getKeterangan());
        req.setModaTransportasi(PengantaranVia.getIdByNama(pj.getModaTransportasi()));
        req.setDokumentasiPath(pj.getDokumentasiPath());
        req.setBbmLiter(pj.getBbmLiter());
        req.setBbmHargaPerLiter(pj.getBbmHargaPerLiter());
        req.setOdometerAwal(pj.getOdometerAwal());
        req.setOdometerAkhir(pj.getOdometerAkhir());
        req.setJarakAktualKm(pj.getJarakAktualKm());
        req.setEstimasiJarakKm(pj.getEstimasiJarakKm());
        model.addAttribute("req", req);
        model.addAttribute("pj", pj);
        model.addAttribute("id", id);
        model.addAttribute("isEdit", true);
        model.addAttribute("activePage", "perjalanan");
        perjalananFormService.populateEditFormData(model, id);
        return "perjalanan/form";
    }

    @PostMapping(value = "/update/{id}", consumes = "multipart/form-data")
    public String updateSave(@PathVariable String id,
                             @Valid @ModelAttribute("req") PerjalananRequest req,
                             BindingResult br,
                             @RequestParam(value = "dokumentasi", required = false) MultipartFile dokumentasi,
                             Model model, RedirectAttributes ra) {
        boolean noEditableBon = req.getItems() == null || req.getItems().isEmpty();
        boolean noSelectedExistingBon = req.getSelectedBonIds() == null || req.getSelectedBonIds().stream().noneMatch(item -> item != null && !item.isBlank());
        if (br.hasErrors() || (noEditableBon && noSelectedExistingBon)) {
            Perjalanan pj = service.findById(id);
            if (noEditableBon && noSelectedExistingBon)
                model.addAttribute("itemError", "Minimal pertahankan 1 bon existing atau 1 bon baru.");
            req.setDokumentasiPath(pj.getDokumentasiPath());
            model.addAttribute("id", id);
            model.addAttribute("pj", pj);
            model.addAttribute("isEdit", true);
            model.addAttribute("activePage", "perjalanan");
            perjalananFormService.populateFormData(model, id);
            perjalananFormService.populateExistingRequestItems(model, req.getItems());
            perjalananFormService.populateSelectedLockedExistingItems(model, req.getSelectedBonIds());
            return "perjalanan/form";
        }
        try {
            service.update(id, req, dokumentasi);
            ra.addFlashAttribute("successMessage", "Perjalanan berhasil diupdate!");
        } catch (Exception e) {
            ra.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/perjalanan";
    }

    @GetMapping("/cek-stok")
    @ResponseBody
    public Map<String, Object> cekStok(@RequestParam String jenisBarang,
                                       @RequestParam String ukuranBarang,
                                       @RequestParam(required = false) String excludePerjalananId) {
        int tersedia = stokMasukService.getStokTersedia(jenisBarang, ukuranBarang, excludePerjalananId);
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("tersedia", tersedia);
        return response;
    }

    @PostMapping("/hapus/{id}")
    public String hapus(@PathVariable String id, RedirectAttributes ra) {
        try {
            service.delete(id);
            ra.addFlashAttribute("successMessage", "Perjalanan dihapus.");
        }
        catch (Exception e) { ra.addFlashAttribute("errorMessage", e.getMessage()); }
        return "redirect:/perjalanan";
    }

    @PostMapping("/{id}/estimasi-jarak")
    public String hitungEstimasiJarak(@PathVariable String id, RedirectAttributes ra) {
        try {
            Perjalanan pj = service.findById(id);
            double km = estimasiJarakService.hitungDanSimpan(pj);
            ra.addFlashAttribute("successMessage", "Estimasi jarak rute berhasil dihitung: " + km + " km");
        } catch (Exception e) {
            ra.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/perjalanan/detail/" + id;
    }

    @PostMapping("/verifikasi/{id}/terima")
    public String terima(@PathVariable String id, RedirectAttributes ra) {
        try { service.verifikasi(id); ra.addFlashAttribute("successMessage", "Perjalanan berhasil diverifikasi!"); }
        catch (Exception e) { ra.addFlashAttribute("errorMessage", e.getMessage()); }
        return "redirect:/perjalanan/detail/" + id;
    }

    @PostMapping("/verifikasi/{id}/revisi")
    public String revisi(@PathVariable String id, @ModelAttribute VerifikasiRequest req, RedirectAttributes ra) {
        try { service.revisi(id, req.getAlasanRevisi()); ra.addFlashAttribute("successMessage", "Perjalanan dikembalikan untuk revisi."); }
        catch (Exception e) { ra.addFlashAttribute("errorMessage", e.getMessage()); }
        return "redirect:/perjalanan/detail/" + id;
    }

    @PostMapping(value = "/info/{id}/revisi", consumes = "multipart/form-data")
    public String revisiInformasi(@PathVariable String id,
                                  @ModelAttribute PerjalananInfoRequest req,
                                  @RequestParam(value = "dokumentasi", required = false) MultipartFile dokumentasi,
                                  RedirectAttributes ra) {
        try {
            service.submitInfoRevision(id, req, dokumentasi);
            ra.addFlashAttribute("successMessage", "Draft perubahan informasi perjalanan berhasil disimpan.");
        } catch (Exception e) {
            ra.addFlashAttribute("errorMessage", e.getMessage());
            ra.addFlashAttribute("openInfoModal", true);
            ra.addFlashAttribute("infoReq", req);
        }
        return "redirect:/perjalanan/detail/" + id;
    }

    @PostMapping("/info/{id}/terima")
    public String terimaRevisiInformasi(@PathVariable String id, RedirectAttributes ra) {
        try {
            service.terimaInfoRevisi(id);
            ra.addFlashAttribute("successMessage", "Perubahan informasi perjalanan diterima.");
        } catch (Exception e) {
            ra.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/perjalanan/detail/" + id;
    }

    @PostMapping("/info/{id}/tolak")
    public String tolakRevisiInformasi(@PathVariable String id, @ModelAttribute VerifikasiRequest req, RedirectAttributes ra) {
        try {
            service.tolakInfoRevisi(id, req.getAlasan());
            ra.addFlashAttribute("successMessage", "Perubahan informasi perjalanan ditolak.");
        } catch (Exception e) {
            ra.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/perjalanan/detail/" + id;
    }

    @PostMapping("/verifikasi/{id}/selesai")
    public String selesai(@PathVariable String id, RedirectAttributes ra) {
        try { service.selesai(id); ra.addFlashAttribute("successMessage", "Perjalanan dikonfirmasi selesai!"); }
        catch (Exception e) { ra.addFlashAttribute("errorMessage", e.getMessage()); }
        return "redirect:/perjalanan/detail/" + id;
    }

    @PostMapping("/verifikasi/{id}/tolak")
    public String tolak(@PathVariable String id, @ModelAttribute VerifikasiRequest req, RedirectAttributes ra) {
        try { service.tolak(id, req.getAlasan()); ra.addFlashAttribute("successMessage", "Perjalanan ditolak."); }
        catch (Exception e) { ra.addFlashAttribute("errorMessage", e.getMessage()); }
        return "redirect:/perjalanan/detail/" + id;
    }
}
