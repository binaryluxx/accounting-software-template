package com.accounting.template.controller;

import com.accounting.template.constant.UkuranBarang;
import com.accounting.template.dto.request.BonRevisionRequest;
import com.accounting.template.dto.request.PembayaranRequest;
import com.accounting.template.model.Bon;
import com.accounting.template.model.Pembayaran;
import com.accounting.template.repository.BonRepository;
import com.accounting.template.service.BonService;
import com.accounting.template.service.ExcelExportService;
import com.accounting.template.service.BonInvoicePdfService;
import com.accounting.template.service.LogAktivitasService;
import com.accounting.template.service.UploadStorageService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Base64;
import java.util.LinkedHashMap;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Controller
@RequestMapping("/tagihan-bon")
public class TransaksiController {
    private static final DateTimeFormatter PDF_FILENAME_TS = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    @Autowired private BonRepository bonRepo;
    @Autowired private LogAktivitasService logService;
    @Autowired private BonInvoicePdfService bonInvoicePdfService;
    @Autowired private BonService bonService;
    @Autowired private ExcelExportService excelExportService;
    @Autowired private UploadStorageService uploadStorageService;

    @GetMapping
    public String index(Model model,
                        @RequestParam(defaultValue = "") String keyword,
                        @RequestParam(defaultValue = "") String filterStatus,
                        @RequestParam(defaultValue = "") String filterRevisi,
                        @RequestParam(defaultValue = "") String metodePembayaran,
                        @RequestParam(required = false) LocalDate tanggalDari,
                        @RequestParam(required = false) LocalDate tanggalSampai,
                        @RequestParam(defaultValue = "0") int page,
                        @RequestParam(defaultValue = "10") int size) {

        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        boolean tanpaFilter = keyword.isBlank() && filterStatus.isBlank() && filterRevisi.isBlank()
            && metodePembayaran.isBlank() && tanggalDari == null && tanggalSampai == null;
        Page<Bon> data;
        if (tanpaFilter) {
            // Jalur cepat: default list cukup 1 query Mongo berhalaman, tidak memuat seluruh koleksi.
            data = bonRepo.findAll(pageable);
        } else {
            List<Bon> bonList = bonService.findAllForExportRingkas(keyword, filterStatus, filterRevisi, metodePembayaran, tanggalDari, tanggalSampai);

            int total = bonList.size();
            int fromIdx = Math.min(page * size, total);
            int toIdx = Math.min(fromIdx + size, total);
            List<String> pageIds = bonList.subList(fromIdx, toIdx).stream().map(Bon::getId).toList();
            java.util.Map<String, Bon> fullById = new java.util.LinkedHashMap<>();
            bonRepo.findAllById(pageIds).forEach(b -> fullById.put(b.getId(), b));
            List<Bon> pageRows = pageIds.stream().map(fullById::get).filter(java.util.Objects::nonNull).toList();
            data = new PageImpl<>(pageRows, pageable, total);
        }
        YearMonth bulanIni = YearMonth.now();

        model.addAttribute("data", data);
        model.addAttribute("keyword", keyword);
        model.addAttribute("filterStatus", filterStatus);
        model.addAttribute("filterRevisi", filterRevisi);
        model.addAttribute("metodePembayaran", metodePembayaran);
        model.addAttribute("tanggalDari", tanggalDari);
        model.addAttribute("tanggalSampai", tanggalSampai);
        model.addAttribute("bulanIniDari", bulanIni.atDay(1));
        model.addAttribute("bulanIniSampai", bulanIni.atEndOfMonth());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", data.getTotalPages());
        model.addAttribute("pageSize", size);
        model.addAttribute("jenisHargaMasterList", bonService.getJenisHargaOptions());
        model.addAttribute("ukuranByJenis", UkuranBarang.getByJenisAsMap());
        model.addAttribute("activePage", "tagihan-bon");
        return "transaksi/index";
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> exportExcel(@RequestParam(defaultValue = "") String keyword,
                                              @RequestParam(defaultValue = "") String filterStatus,
                                              @RequestParam(defaultValue = "") String filterRevisi,
                                              @RequestParam(defaultValue = "") String metodePembayaran,
                                              @RequestParam(required = false) LocalDate tanggalDari,
                                              @RequestParam(required = false) LocalDate tanggalSampai) {
        byte[] content = excelExportService.exportTagihanBon(
            bonService.findAllForExport(keyword, filterStatus, filterRevisi, metodePembayaran, tanggalDari, tanggalSampai),
            bonService
        );

        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
            .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename("export-tagihan-bon.xlsx").build().toString())
            .body(content);
    }

    @GetMapping("/detail/{id}")
    public String detail(@PathVariable String id, Model model) {
        Bon bon = bonService.findById(id);
        model.addAttribute("bon", bon);
        if (!model.containsAttribute("revisionReq")) {
            model.addAttribute("revisionReq", bonService.buildRevisionRequest(bon));
        }
        model.addAttribute("jenisHargaMasterList", bonService.getJenisHargaOptions());
        model.addAttribute("ukuranByJenis", UkuranBarang.getByJenisAsMap());
        model.addAttribute("activePage", "tagihan-bon");
        return "transaksi/detail";
    }

    @GetMapping("/invoice/{id}")
    public Object downloadInvoice(@PathVariable String id, RedirectAttributes ra) {
        Bon bon = bonService.findById(id);
        try {
            byte[] pdfBytes = bonInvoicePdfService.generateMirroredInvoice(bon, true);
            String filename = (bon.getNoBon() != null ? bon.getNoBon() : "invoice-bon") + ".pdf";

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDisposition(ContentDisposition.attachment().filename(filename).build());
            headers.setCacheControl("no-store, no-cache, must-revalidate, max-age=0");
            headers.add("Pragma", "no-cache");
            headers.add("Expires", "0");

            return ResponseEntity.ok()
                .headers(headers)
                .body(pdfBytes);
        } catch (Exception e) {
            ra.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/tagihan-bon/detail/" + id;
        }
    }

    @PostMapping("/invoice/bulk")
    public Object downloadBulkInvoice(@RequestParam(name = "selectedIds", required = false) List<String> selectedIds,
                                      RedirectAttributes ra) {
        return bulkInvoiceResponse(selectedIds, "gabungan", ra);
    }

    @PostMapping("/invoice/bulk-compact")
    public Object downloadBulkCompactInvoice(@RequestParam(name = "selectedIds", required = false) List<String> selectedIds,
                                             RedirectAttributes ra) {
        return bulkInvoiceResponse(selectedIds, "hemat", ra);
    }

    @PostMapping("/invoice/bulk-zip")
    public Object downloadBulkZip(@RequestParam(name = "selectedIds", required = false) List<String> selectedIds,
                                  RedirectAttributes ra) {
        return bulkInvoiceResponse(selectedIds, "zip", ra);
    }

    private Object bulkInvoiceResponse(List<String> selectedIds, String mode, RedirectAttributes ra) {
        if (selectedIds == null || selectedIds.isEmpty()) {
            ra.addFlashAttribute("errorMessage", "Pilih minimal satu bon untuk diunduh.");
            return "redirect:/tagihan-bon";
        }
        try {
            List<Bon> selectedBons = new ArrayList<>();
            for (String id : selectedIds) {
                if (id == null || id.isBlank()) {
                    continue;
                }
                selectedBons.add(bonService.findById(id));
            }
            if (selectedBons.isEmpty()) {
                ra.addFlashAttribute("errorMessage", "Bon yang dipilih tidak ditemukan.");
                return "redirect:/tagihan-bon";
            }

            HttpHeaders headers = new HttpHeaders();
            byte[] content;
            String filename;
            if ("zip".equals(mode)) {
                content = bonInvoicePdfService.generateZipInvoices(selectedBons);
                headers.setContentType(MediaType.parseMediaType("application/zip"));
                filename = "invoice-bon-terpilih.zip";
            } else if ("hemat".equals(mode)) {
                content = bonInvoicePdfService.generateCompactCombinedInvoices(selectedBons);
                headers.setContentType(MediaType.APPLICATION_PDF);
                filename = "invoice-bon-hemat-kertas.pdf";
            } else {
                content = bonInvoicePdfService.generateCombinedInvoices(selectedBons);
                headers.setContentType(MediaType.APPLICATION_PDF);
                filename = "invoice-bon-terpilih.pdf";
            }
            headers.setContentDisposition(ContentDisposition.attachment().filename(filename).build());
            headers.setCacheControl("no-store, no-cache, must-revalidate, max-age=0");

            return ResponseEntity.ok().headers(headers).body(content);
        } catch (Exception e) {
            ra.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/tagihan-bon";
        }
    }

    @GetMapping("/pembayaran/{id}")
    public String pembayaranForm(@PathVariable String id, Model model, RedirectAttributes ra) {
        Bon bon = bonService.findById(id);
        if ("DIBATALKAN".equalsIgnoreCase(bon.getPerjalananStatus())) {
            ra.addFlashAttribute("errorMessage", "Bon yang dibatalkan tidak bisa diproses pembayarannya.");
            return "redirect:/tagihan-bon/detail/" + id;
        }
        if (!"SELESAI".equalsIgnoreCase(bon.getPerjalananStatus())) {
            ra.addFlashAttribute("errorMessage", "Pembayaran bon hanya bisa diproses setelah perjalanan selesai.");
            if (bon.getPerjalananId() != null) {
                ra.addFlashAttribute("paymentBlockedPerjalananUrl", "/perjalanan/detail/" + bon.getPerjalananId());
                ra.addFlashAttribute("paymentBlockedPerjalananLabel", bon.getNoPerjalanan() != null ? bon.getNoPerjalanan() : "Lihat Perjalanan");
            }
            return "redirect:/tagihan-bon/detail/" + id;
        }

        model.addAttribute("bon", bon);
        model.addAttribute("req", bonService.buildPembayaranRequest(bon));
        model.addAttribute("totalTerbayarSaatIni", bonService.getTotalTerbayar(bon));
        model.addAttribute("sisaPembayaranSaatIni", bonService.getSisaPembayaran(bon));
        model.addAttribute("activePage", "tagihan-bon");
        return "transaksi/pembayaran";
    }

    @PostMapping(value = "/pembayaran/{id}", consumes = "multipart/form-data")
    public String pembayaranSave(@PathVariable String id,
                                 @Valid @ModelAttribute("req") PembayaranRequest req,
                                 BindingResult br,
                                 @RequestParam(value = "buktiBayar", required = false) MultipartFile buktiBayar,
                                 @RequestParam(value = "buktiBonFisik", required = false) MultipartFile buktiBonFisik,
                                 Authentication auth,
                                 Model model,
                                 RedirectAttributes ra) {
        Bon bon = bonService.findById(id);
        if ("DIBATALKAN".equalsIgnoreCase(bon.getPerjalananStatus())) {
            ra.addFlashAttribute("errorMessage", "Bon yang dibatalkan tidak bisa diproses pembayarannya.");
            return "redirect:/tagihan-bon/detail/" + id;
        }
        if (!"SELESAI".equalsIgnoreCase(bon.getPerjalananStatus())) {
            ra.addFlashAttribute("errorMessage", "Pembayaran bon hanya bisa diproses setelah perjalanan selesai.");
            if (bon.getPerjalananId() != null) {
                ra.addFlashAttribute("paymentBlockedPerjalananUrl", "/perjalanan/detail/" + bon.getPerjalananId());
                ra.addFlashAttribute("paymentBlockedPerjalananLabel", bon.getNoPerjalanan() != null ? bon.getNoPerjalanan() : "Lihat Perjalanan");
            }
            return "redirect:/tagihan-bon/detail/" + id;
        }

        if (br.hasErrors()) {
            model.addAttribute("bon", bon);
            model.addAttribute("totalTerbayarSaatIni", bonService.getTotalTerbayar(bon));
            model.addAttribute("sisaPembayaranSaatIni", bonService.getSisaPembayaran(bon));
            model.addAttribute("activePage", "tagihan-bon");
            return "transaksi/pembayaran";
        }

        try {
            bonService.applyPembayaran(bon, req, buktiBayar, buktiBonFisik, auth.getName());
        } catch (IllegalArgumentException e) {
            br.reject("paymentError", e.getMessage());
            model.addAttribute("bon", bon);
            model.addAttribute("totalTerbayarSaatIni", bonService.getTotalTerbayar(bon));
            model.addAttribute("sisaPembayaranSaatIni", bonService.getSisaPembayaran(bon));
            model.addAttribute("activePage", "tagihan-bon");
            return "transaksi/pembayaran";
        }
        logService.catat("BON", "EDIT",
            "Update pembayaran bon " + bon.getNoBon() + " -> " + req.getStatusPembayaran(),
            bon.getId());

        ra.addFlashAttribute("successMessage",
            bonService.isWaitingPelunasanVerification(bon)
                ? "Pembayaran disimpan dan menunggu verifikasi pelunasan."
                : "Pembayaran bon berhasil diupdate!");
        return "redirect:/tagihan-bon/detail/" + id;
    }

    @GetMapping("/pelunasan/{id}/verifikasi")
    public String verifikasiPelunasanForm(@PathVariable String id, Model model, RedirectAttributes ra) {
        Bon bon = bonService.findById(id);
        if (!bonService.isWaitingPelunasanVerification(bon)) {
            ra.addFlashAttribute("errorMessage", "Bon ini tidak sedang menunggu verifikasi pelunasan.");
            return "redirect:/tagihan-bon/detail/" + id;
        }
        model.addAttribute("bon", bon);
        model.addAttribute("req", new PembayaranRequest());
        model.addAttribute("activePage", "tagihan-bon");
        return "transaksi/verifikasi-pelunasan";
    }

    @GetMapping("/pelunasan/{id}/preview/{type}")
    public ResponseEntity<byte[]> previewPelunasanFile(@PathVariable String id, @PathVariable String type) {
        Bon bon = bonService.findById(id);
        String relativePath = resolvePelunasanPreviewPath(bon, type);
        String contentType = uploadStorageService.detectContentType(relativePath);
        String filename = java.nio.file.Paths.get(relativePath).getFileName().toString();
        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType(contentType))
            .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + filename + "\"")
            .body(uploadStorageService.readBytes(relativePath));
    }

    @GetMapping("/pelunasan/{id}/preview-data/{type}")
    public ResponseEntity<java.util.Map<String, String>> previewPelunasanFileData(@PathVariable String id, @PathVariable String type) {
        Bon bon = bonService.findById(id);
        String relativePath = resolvePelunasanPreviewPath(bon, type);
        String contentType = uploadStorageService.detectContentType(relativePath);
        String filename = java.nio.file.Paths.get(relativePath).getFileName().toString();

        LinkedHashMap<String, String> body = new LinkedHashMap<>();
        body.put("filename", filename);
        body.put("contentType", contentType);
        body.put("base64", Base64.getEncoder().encodeToString(uploadStorageService.readBytes(relativePath)));
        return ResponseEntity.ok(body);
    }

    @PostMapping("/pelunasan/{id}/terima")
    public String terimaPelunasan(@PathVariable String id, Authentication auth, RedirectAttributes ra) {
        Bon bon = bonService.findById(id);
        bonService.verifyPelunasan(bon, auth.getName());
        logService.catat("BON", "VERIFIKASI_PELUNASAN", "Verifikasi pelunasan bon " + bon.getNoBon(), bon.getId());
        ra.addFlashAttribute("successMessage", "Pelunasan bon berhasil diverifikasi.");
        return "redirect:/tagihan-bon/detail/" + id;
    }

    @PostMapping("/pelunasan/bulk-terima")
    public String terimaPelunasanSemua(Authentication auth, RedirectAttributes ra) {
        int berhasil = 0;
        for (Bon bon : bonRepo.findAll()) {
            if (!bonService.isWaitingPelunasanVerification(bon)) continue;
            try {
                bonService.verifyPelunasan(bon, auth.getName());
                logService.catat("BON", "VERIFIKASI_PELUNASAN", "Verifikasi pelunasan bon " + bon.getNoBon(), bon.getId());
                berhasil++;
            } catch (Exception ignored) {
                // bon bermasalah dilewati; sisanya tetap diverifikasi
            }
        }
        if (berhasil > 0) {
            ra.addFlashAttribute("successMessage", berhasil + " pelunasan bon berhasil diverifikasi.");
        } else {
            ra.addFlashAttribute("errorMessage", "Tidak ada pelunasan yang menunggu verifikasi.");
        }
        return "redirect:/tagihan-bon";
    }

    @PostMapping("/pelunasan/{id}/tolak")
    public String tolakPelunasan(@PathVariable String id,
                                 @ModelAttribute("req") PembayaranRequest req,
                                 Authentication auth,
                                 RedirectAttributes ra) {
        Bon bon = bonService.findById(id);
        bonService.rejectPelunasan(bon, auth.getName(), req.getAlasanTolakVerifikasi());
        logService.catat("BON", "TOLAK_VERIFIKASI_PELUNASAN", "Tolak verifikasi pelunasan bon " + bon.getNoBon(), bon.getId());
        ra.addFlashAttribute("successMessage", "Verifikasi pelunasan bon ditolak.");
        return "redirect:/tagihan-bon/detail/" + id;
    }

    @GetMapping("/pelunasan/{id}/download")
    public Object downloadBonPelunasan(@PathVariable String id, RedirectAttributes ra) {
        Bon bon = bonService.findById(id);
        if (!bonService.isLunasVerified(bon)) {
            ra.addFlashAttribute("errorMessage", "Bon pelunasan hanya bisa diunduh setelah pelunasan diverifikasi.");
            return "redirect:/tagihan-bon/detail/" + id;
        }
        try {
            byte[] pdfBytes = bonInvoicePdfService.generatePelunasanInvoice(bon);
            String suffix = bon.getPembayaran() != null && bon.getPembayaran().getVerifikasiPelunasanAt() != null
                ? bon.getPembayaran().getVerifikasiPelunasanAt().format(PDF_FILENAME_TS)
                : LocalDateTime.now().format(PDF_FILENAME_TS);
            String filename = (bon.getNoBon() != null ? bon.getNoBon() : "bon-pelunasan") + "-pelunasan-" + suffix + ".pdf";

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDisposition(ContentDisposition.attachment().filename(filename).build());
            headers.setCacheControl("no-store, no-cache, must-revalidate, max-age=0");
            headers.add("Pragma", "no-cache");
            headers.add("Expires", "0");
            return ResponseEntity.ok().headers(headers).body(pdfBytes);
        } catch (Exception e) {
            ra.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/tagihan-bon/detail/" + id;
        }
    }

    private String resolvePelunasanPreviewPath(Bon bon, String type) {
        if (bon.getPembayaran() == null) {
            throw new IllegalArgumentException("Bukti pelunasan tidak ditemukan.");
        }
        if ("pembayaran".equalsIgnoreCase(type)) {
            if (bon.getPembayaran().getBuktiBayarPath() == null || bon.getPembayaran().getBuktiBayarPath().isBlank()) {
                throw new IllegalArgumentException("Bukti pembayaran tidak ditemukan.");
            }
            return bon.getPembayaran().getBuktiBayarPath();
        }
        if ("bon-fisik".equalsIgnoreCase(type)) {
            if (bon.getPembayaran().getBuktiBonFisikPath() == null || bon.getPembayaran().getBuktiBonFisikPath().isBlank()) {
                throw new IllegalArgumentException("Bukti bon fisik tidak ditemukan.");
            }
            return bon.getPembayaran().getBuktiBonFisikPath();
        }
        throw new IllegalArgumentException("Tipe preview tidak valid.");
    }

    @GetMapping("/edit/{id}")
    public String editForm(@PathVariable String id, Model model) {
        Bon bon = bonService.findById(id);
        model.addAttribute("bon", bon);
        model.addAttribute("activePage", "tagihan-bon");
        return "transaksi/edit";
    }

    @PostMapping("/edit/{id}")
    public String editSave(@PathVariable String id,
                           @RequestParam Integer jumlahKirim,
                           @RequestParam Long hargaSatuan,
                           @RequestParam(required = false) Long diskon,
                           RedirectAttributes ra) {
        Bon bon = bonService.findById(id);

        bonService.updateSimpleBon(bon, jumlahKirim, hargaSatuan, diskon);

        logService.catat("BON", "EDIT",
            "Edit bon " + bon.getNoBon(), bon.getId());
        ra.addFlashAttribute("successMessage", "Bon berhasil diupdate!");
        return "redirect:/tagihan-bon/detail/" + id;
    }

    @PostMapping("/revisi/{id}/ajukan")
    public String ajukanRevisi(@PathVariable String id,
                               @ModelAttribute BonRevisionRequest req,
                               Authentication auth,
                               RedirectAttributes ra) {
        Bon bon = bonService.findById(id);
        boolean pembayaranBelumDiset = bon.getPembayaran() == null
            || bon.getPembayaran().getMetodePembayaran() == null
            || bon.getPembayaran().getMetodePembayaran().isBlank();
        boolean bolehAjukanRevisi = "DIVERIFIKASI".equalsIgnoreCase(bon.getPerjalananStatus())
            || ("SELESAI".equalsIgnoreCase(bon.getPerjalananStatus()) && pembayaranBelumDiset);
        boolean sedangMenungguVerifikasi = "MENUNGGU_VERIFIKASI".equalsIgnoreCase(bon.getRevisiStatus());
        if (!bolehAjukanRevisi && !sedangMenungguVerifikasi) {
            throw new RuntimeException("Revisi tagihan hanya bisa diajukan saat perjalanan sudah diverifikasi, atau saat perjalanan selesai tetapi pembayaran belum diset");
        }

        try {
            List<com.accounting.template.model.ItemPerjalanan> itemsSebelumLog = sedangMenungguVerifikasi
                ? (bon.getDraftItems() != null ? new ArrayList<>(bon.getDraftItems()) : new ArrayList<>())
                : (bon.getItems() != null ? new ArrayList<>(bon.getItems()) : new ArrayList<>());
            Integer totalUnitSebelumLog = sedangMenungguVerifikasi ? bon.getDraftTotalUnit() : bon.getTotalUnit();
            Long totalHargaSebelumLog = sedangMenungguVerifikasi ? bon.getDraftTotalHarga() : bon.getTotalHarga();
            Long diskonSebelumLog = sedangMenungguVerifikasi ? bon.getDraftDiskon() : bon.getDiskon();
            String keteranganSebelumLog = sedangMenungguVerifikasi ? bon.getDraftKeterangan() : bon.getKeterangan();

            var draftItems = bonService.buildDraftItems(bon, req);
            bonService.validateDraftStock(bon, draftItems);
            int draftTotalUnit = 0;
            long draftSubtotal = 0L;
            for (var item : draftItems) {
                draftTotalUnit += item.getJumlahKirim() != null ? item.getJumlahKirim() : 0;
                draftSubtotal += item.getTotalHarga() != null ? item.getTotalHarga() : 0L;
            }
            long draftDiskon = Math.min(bonService.sanitizeDiscount(req.getDiskon()), draftSubtotal);
            long draftTotalHarga = Math.max(0L, draftSubtotal - draftDiskon);

            bon.setDraftItems(draftItems);
            bon.setDraftKeterangan(req.getKeterangan());
            bon.setDraftTotalUnit(draftTotalUnit);
            bon.setDraftTotalHarga(draftTotalHarga);
            bon.setDraftDiskon(draftDiskon);
            bon.setRevisiStatus("MENUNGGU_VERIFIKASI");
            bon.setRevisiDiajukanOleh(auth != null ? auth.getName() : "system");
            bon.setRevisiDiajukanAt(LocalDateTime.now());
            bon.setRevisiDiverifikasiOleh(null);
            bon.setRevisiDiverifikasiAt(null);
            bon.setAlasanPenolakanRevisi(null);
            bonService.appendRevisionLog(
                bon,
                sedangMenungguVerifikasi ? "EDIT_DRAFT_REVISI" : "AJUKAN_REVISI",
                "MENUNGGU_VERIFIKASI",
                sedangMenungguVerifikasi ? "Draft revisi bon diperbarui sebelum diverifikasi" : "Pengajuan revisi bon untuk diverifikasi",
                null,
                itemsSebelumLog,
                draftItems,
                totalUnitSebelumLog,
                draftTotalUnit,
                totalHargaSebelumLog,
                draftTotalHarga,
                diskonSebelumLog,
                draftDiskon,
                keteranganSebelumLog,
                req.getKeterangan(),
                auth != null ? auth.getName() : "system",
                bon.getRevisiDiajukanAt()
            );
            bonRepo.save(bon);

            logService.catat("BON", sedangMenungguVerifikasi ? "EDIT_DRAFT_REVISI" : "AJUKAN_REVISI",
                (sedangMenungguVerifikasi ? "Perbarui draft revisi bon " : "Ajukan revisi bon ") + bon.getNoBon(),
                bon.getId());
            ra.addFlashAttribute("successMessage", sedangMenungguVerifikasi
                ? "Draft revisi bon berhasil diperbarui."
                : "Revisi tagihan bon berhasil diajukan.");
            return "redirect:/tagihan-bon/detail/" + id;
        } catch (RuntimeException e) {
            ra.addFlashAttribute("openRevisiModal", true);
            ra.addFlashAttribute("revisionErrorMessage", e.getMessage());
            ra.addFlashAttribute("revisionReq", req);
            return "redirect:/tagihan-bon/detail/" + id;
        }
    }

    @PostMapping("/revisi/{id}/terima")
    public String terimaRevisi(@PathVariable String id,
                               Authentication auth,
                               RedirectAttributes ra) {
        Bon bon = bonService.findById(id);
        if (!"MENUNGGU_VERIFIKASI".equalsIgnoreCase(bon.getRevisiStatus())) {
            throw new RuntimeException("Tidak ada revisi bon yang menunggu verifikasi");
        }

        bonService.validateDraftStock(bon);
        List<com.accounting.template.model.ItemPerjalanan> itemsSebelum = bon.getItems() != null ? new ArrayList<>(bon.getItems()) : new ArrayList<>();
        Integer totalUnitSebelum = bon.getTotalUnit();
        Long totalHargaSebelum = bon.getTotalHarga();
        Long diskonSebelum = bon.getDiskon();
        String keteranganSebelum = bon.getKeterangan();
        List<com.accounting.template.model.ItemPerjalanan> itemsSesudah = bon.getDraftItems() != null ? new ArrayList<>(bon.getDraftItems()) : new ArrayList<>();
        Integer totalUnitSesudah = bon.getDraftTotalUnit();
        Long totalHargaSesudah = bon.getDraftTotalHarga();
        Long diskonSesudah = bon.getDraftDiskon();
        String keteranganSesudah = bon.getDraftKeterangan();
        bonService.applyDraftToBon(bon);
        bon.setRevisiStatus("DITERIMA");
        bon.setRevisiDiverifikasiOleh(auth != null ? auth.getName() : "system");
        bon.setRevisiDiverifikasiAt(LocalDateTime.now());
        bon.setAlasanPenolakanRevisi(null);
        bonService.appendRevisionLog(
            bon,
            "TERIMA_REVISI",
            "DITERIMA",
            "Revisi bon diterima dan diterapkan ke data aktif",
            null,
            itemsSebelum,
            itemsSesudah,
            totalUnitSebelum,
            totalUnitSesudah,
            totalHargaSebelum,
            totalHargaSesudah,
            diskonSebelum,
            diskonSesudah,
            keteranganSebelum,
            keteranganSesudah,
            auth != null ? auth.getName() : "system",
            bon.getRevisiDiverifikasiAt()
        );
        bonRepo.save(bon);

        logService.catat("BON", "TERIMA_REVISI",
            "Terima revisi bon " + bon.getNoBon(),
            bon.getId());
        ra.addFlashAttribute("successMessage", "Revisi bon diterima dan data bon diperbarui.");
        return "redirect:/tagihan-bon";
    }

    @PostMapping("/revisi/{id}/tolak")
    public String tolakRevisi(@PathVariable String id,
                              @RequestParam(required = false) String alasan,
                              Authentication auth,
                              RedirectAttributes ra) {
        Bon bon = bonService.findById(id);
        if (!"MENUNGGU_VERIFIKASI".equalsIgnoreCase(bon.getRevisiStatus())) {
            throw new RuntimeException("Tidak ada revisi bon yang menunggu verifikasi");
        }

        bon.setRevisiStatus("DITOLAK");
        bon.setRevisiDiverifikasiOleh(auth != null ? auth.getName() : "system");
        bon.setRevisiDiverifikasiAt(LocalDateTime.now());
        bon.setAlasanPenolakanRevisi(alasan);
        bonService.appendRevisionLog(
            bon,
            "TOLAK_REVISI",
            "DITOLAK",
            "Revisi bon ditolak, data aktif tidak berubah",
            alasan,
            bon.getItems(),
            bon.getDraftItems(),
            bon.getTotalUnit(),
            bon.getDraftTotalUnit(),
            bon.getTotalHarga(),
            bon.getDraftTotalHarga(),
            bon.getDiskon(),
            bon.getDraftDiskon(),
            bon.getKeterangan(),
            bon.getDraftKeterangan(),
            auth != null ? auth.getName() : "system",
            bon.getRevisiDiverifikasiAt()
        );
        bon.setDraftItems(new ArrayList<>());
        bon.setDraftKeterangan(null);
        bon.setDraftTotalUnit(null);
        bon.setDraftTotalHarga(null);
        bon.setDraftDiskon(null);
        bonRepo.save(bon);

        logService.catat("BON", "TOLAK_REVISI",
            "Tolak revisi bon " + bon.getNoBon(),
            bon.getId());
        ra.addFlashAttribute("successMessage", "Revisi bon ditolak. Data bon aktif tidak berubah.");
        return "redirect:/tagihan-bon";
    }
}
