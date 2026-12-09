package com.accounting.template.service;

import com.accounting.template.constant.JenisBarang;
import com.accounting.template.constant.PengantaranVia;
import com.accounting.template.constant.UkuranBarang;
import com.accounting.template.dto.request.DetailBonRequest;
import com.accounting.template.dto.request.ItemPerjalananRequest;
import com.accounting.template.dto.request.PerjalananInfoRequest;
import com.accounting.template.dto.request.PerjalananRequest;
import com.accounting.template.exception.ResourceNotFoundException;
import com.accounting.template.model.Bon;
import com.accounting.template.model.ItemPerjalanan;
import com.accounting.template.model.Perjalanan;
import com.accounting.template.model.PerjalananInfoChangeLog;
import com.accounting.template.model.Pembayaran;
import com.accounting.template.model.PerjalananVerifikasiLog;
import com.accounting.template.repository.JenisHargaRepository;
import com.accounting.template.repository.MitraRepository;
import com.accounting.template.repository.BonRepository;
import com.accounting.template.repository.PerjalananRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Locale;

@Service
public class PerjalananService {
    private static final Locale LOCALE_ID = Locale.forLanguageTag("id-ID");

    @Autowired private PerjalananRepository repo;
    @Autowired private BonRepository bonRepo;
    @Autowired private MitraRepository mitraRepo;
    @Autowired private JenisHargaRepository jenisHargaRepo;
    @Autowired private LogAktivitasService logService;
    @Autowired private StokMasukService stokMasukService;
    @Autowired private SequenceCounterService sequenceCounterService;
    @Autowired private UploadStorageService uploadStorageService;
    @Autowired private RequestDataCache dataCache;

    public Page<Perjalanan> findAll(String keyword, String status, Integer jumlahBon, LocalDate tanggalDari, LocalDate tanggalSampai, int page, int size) {
        List<Perjalanan> filtered = findAllForExport(keyword, status, jumlahBon, tanggalDari, tanggalSampai);

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        int total = filtered.size();
        int fromIndex = Math.min(page * size, total);
        int toIndex = Math.min(fromIndex + size, total);
        List<Perjalanan> pageRows = filtered.subList(fromIndex, toIndex);
        enrichWithActualTotals(pageRows);
        return new PageImpl<>(pageRows, pageable, total);
    }

    public List<Perjalanan> findAllForExport(String keyword, String status, Integer jumlahBon, LocalDate tanggalDari, LocalDate tanggalSampai) {
        return repo.findAll(Sort.by(Sort.Direction.DESC, "createdAt")).stream()
            .filter(item -> keyword == null || keyword.isBlank()
                || containsIgnoreCase(item.getNoPerjalanan(), keyword)
                || containsIgnoreCase(item.getModaTransportasi(), keyword)
                || containsIgnoreCase(item.getHariBerangkat(), keyword))
            .filter(item -> status == null || status.isBlank() || status.equalsIgnoreCase(item.getStatus()))
            .filter(item -> jumlahBon == null || (item.getTotalBon() != null && item.getTotalBon().equals(jumlahBon)))
            .filter(item -> isWithinRange(basisTanggal(item), tanggalDari, tanggalSampai))
            .toList();
    }

    /** Tanggal acuan periode: tanggal berangkat, fallback tanggal dibuat (sama dengan dashboard). */
    private LocalDate basisTanggal(Perjalanan item) {
        if (item.getTanggalBerangkat() != null) return item.getTanggalBerangkat();
        return item.getCreatedAt() != null ? item.getCreatedAt().toLocalDate() : null;
    }

    /** Hitung total bon/unit/nilai dari dokumen bon asli, jangan percaya field total_* yang bisa basi. */
    public void enrichWithActualTotals(List<Perjalanan> items) {
        if (items == null || items.isEmpty()) return;
        List<String> ids = items.stream().map(Perjalanan::getId).filter(id -> id != null).toList();
        if (ids.isEmpty()) return;
        Map<String, List<Bon>> byPerjalanan = new HashMap<>();
        for (Bon bon : bonRepo.findByPerjalananIdInRingkas(ids)) {
            if (bon.getPerjalananId() != null) {
                byPerjalanan.computeIfAbsent(bon.getPerjalananId(), key -> new ArrayList<>()).add(bon);
            }
        }
        for (Perjalanan pj : items) {
            List<Bon> bons = byPerjalanan.getOrDefault(pj.getId(), List.of());
            int totalUnit = 0;
            long totalNilai = 0L;
            for (Bon bon : bons) {
                totalUnit += bon.getTotalUnit() != null ? bon.getTotalUnit() : 0;
                totalNilai += bon.getTotalHarga() != null ? bon.getTotalHarga() : 0L;
            }
            pj.setTotalBon(bons.size());
            pj.setTotalUnit(totalUnit);
            pj.setTotalNilai(totalNilai);
        }
    }

    public Perjalanan findById(String id) {
        return repo.findById(id).orElseThrow(() -> new ResourceNotFoundException("Perjalanan tidak ditemukan"));
    }

    public Map<String, Object> resolvePeriodFilter(String bulan, LocalDate tanggalDari, LocalDate tanggalSampai) {
        Map<String, Object> filter = new LinkedHashMap<>();
        boolean hasCustomRange = tanggalDari != null || tanggalSampai != null;
        LocalDate from;
        LocalDate to;
        String resolvedBulan;

        if (hasCustomRange) {
            from = tanggalDari != null ? tanggalDari : tanggalSampai;
            to = tanggalSampai != null ? tanggalSampai : tanggalDari;
            if (from != null && to != null && from.isAfter(to)) {
                LocalDate temp = from;
                from = to;
                to = temp;
            }
            resolvedBulan = from != null ? YearMonth.from(from).toString() : YearMonth.now().toString();
        } else {
            YearMonth selectedMonth = (bulan != null && !bulan.isBlank()) ? YearMonth.parse(bulan) : YearMonth.now();
            from = selectedMonth.atDay(1);
            to = selectedMonth.atEndOfMonth();
            resolvedBulan = selectedMonth.toString();
        }

        String periodeLabel = hasCustomRange
            ? from.format(DateTimeFormatter.ofPattern("dd MMM yyyy", LOCALE_ID))
                + " - " +
                to.format(DateTimeFormatter.ofPattern("dd MMM yyyy", LOCALE_ID))
            : from.getMonth().getDisplayName(TextStyle.FULL, LOCALE_ID) + " " + from.getYear();

        filter.put("from", from);
        filter.put("to", to);
        filter.put("bulan", resolvedBulan);
        filter.put("tanggalDari", hasCustomRange ? from : null);
        filter.put("tanggalSampai", hasCustomRange ? to : null);
        filter.put("periodeLabel", periodeLabel);
        filter.put("isCustomRange", hasCustomRange);
        return filter;
    }

    public Map<String, Long> getStatusSummary(LocalDate from, LocalDate to) {
        List<Perjalanan> all = dataCache.get("perjalanan.findAll", repo::findAll).stream()
            .filter(item -> isWithinRange(basisTanggal(item), from, to))
            .toList();
        Map<String, Long> summary = new HashMap<>();

        long butuhVerifikasi = all.stream()
            .filter(item -> "PENDING".equalsIgnoreCase(item.getStatus()))
            .count();
        long sudahDiverifikasi = all.stream()
            .filter(item -> "DIVERIFIKASI".equalsIgnoreCase(item.getStatus()) || "SELESAI".equalsIgnoreCase(item.getStatus()))
            .count();
        long dalamPerjalanan = all.stream()
            .filter(item -> "DIVERIFIKASI".equalsIgnoreCase(item.getStatus()))
            .count();
        long sudahSelesai = all.stream()
            .filter(item -> "SELESAI".equalsIgnoreCase(item.getStatus()))
            .count();

        summary.put("butuhVerifikasi", butuhVerifikasi);
        summary.put("sudahDiverifikasi", sudahDiverifikasi);
        summary.put("dalamPerjalanan", dalamPerjalanan);
        summary.put("sudahSelesai", sudahSelesai);
        return summary;
    }

    public Perjalanan save(PerjalananRequest req, MultipartFile dokumentasi) {
        if (!hasAnyBonInput(req))
            throw new IllegalArgumentException("Minimal tambahkan 1 bon baru atau pilih 1 bon existing.");

        String noPj = generateNoPerjalanan();
        List<Bon> selectedExistingBons = findSelectedExistingBons(req.getSelectedBonIds());

        int totalUnit = 0;
        long totalNilai = 0L;
        for (ItemPerjalananRequest bonReq : safeBonRequests(req.getItems())) {
            long subtotalBon = 0L;
            for (DetailBonRequest detail : bonReq.getDetails()) {
                int jumlah = detail.getJumlahKirim() != null ? detail.getJumlahKirim() : 0;
                long harga = detail.getHargaSatuan() != null ? detail.getHargaSatuan() : 0L;
                totalUnit += jumlah;
                subtotalBon += jumlah * harga;
            }
            long discount = sanitizeDiscount(bonReq.getDiskon(), subtotalBon);
            totalNilai += Math.max(0L, subtotalBon - discount);
        }
        for (Bon bon : selectedExistingBons) {
            totalUnit += bon.getTotalUnit() != null ? bon.getTotalUnit() : 0;
            totalNilai += bon.getTotalHarga() != null ? bon.getTotalHarga() : 0L;
        }

        Perjalanan pj = new Perjalanan();
        pj.setNoPerjalanan(noPj);
        pj.setTanggalBerangkat(req.getTanggalBerangkat());
        pj.setHariBerangkat(formatHariIndonesia(req.getTanggalBerangkat()));
        pj.setKeterangan(req.getKeterangan());
        pj.setModaTransportasi(PengantaranVia.getNamaById(req.getModaTransportasi()));
        pj.setStatus("PENDING");
        pj.setAlasanPenolakan(null);
        pj.setAlasanRevisi(null);
        validateStokTersedia(safeBonRequests(req.getItems()), null);
        pj.setTotalBon(safeBonRequests(req.getItems()).size() + selectedExistingBons.size());
        pj.setTotalUnit(totalUnit);
        pj.setTotalNilai(totalNilai);
        if (dokumentasi != null && !dokumentasi.isEmpty()) {
            pj.setDokumentasiPath(uploadStorageService.save("perjalanan", noPj, dokumentasi, pj.getTanggalBerangkat()));
        }
        applyLogistik(pj, req);

        Perjalanan saved = repo.save(pj);
        List<Bon> createdBons = buildBonItems(saved, safeBonRequests(req.getItems()));
        if (!createdBons.isEmpty()) {
            bonRepo.saveAll(createdBons);
        }
        attachExistingBons(saved, selectedExistingBons);
        recalculatePerjalananTotals(saved.getId());
        logService.catat("PERJALANAN", "TAMBAH",
            "Tambah perjalanan " + noPj + " (" + totalUnit + " unit)",
            saved.getId());
        return saved;
    }

    public Perjalanan update(String id, PerjalananRequest req, MultipartFile dokumentasi) {
        Perjalanan pj = findById(id);
        if (!"PENDING".equals(pj.getStatus()) && !"DIREVISI".equals(pj.getStatus()))
            throw new IllegalStateException("Hanya perjalanan PENDING atau DIREVISI yang bisa diedit");
        boolean noEditableBon = req.getItems() == null || req.getItems().isEmpty();
        List<String> selectedExistingIds = req.getSelectedBonIds() != null
            ? req.getSelectedBonIds().stream().filter(value -> value != null && !value.isBlank()).distinct().toList()
            : List.of();
        List<Bon> selectedExistingBons = findSelectedExistingBons(selectedExistingIds);
        List<Bon> existingBons = bonRepo.findByPerjalananIdOrderByCreatedAtAsc(id);
        if (noEditableBon && selectedExistingBons.isEmpty()) {
            throw new IllegalArgumentException("Minimal pertahankan 1 bon existing atau 1 bon baru.");
        }
        validateStokTersedia(req.getItems() != null ? req.getItems() : List.of(), id);
        List<Bon> detachedExistingBons = existingBons.stream()
            .filter(bon -> Boolean.FALSE.equals(bon.getEditableDariPerjalanan()))
            .filter(bon -> !selectedExistingIds.contains(bon.getId()))
            .toList();

        int totalUnit = 0;
        long totalNilai = 0L;
        for (ItemPerjalananRequest bonReq : req.getItems()) {
            long subtotalBon = 0L;
            for (DetailBonRequest detail : bonReq.getDetails()) {
                int jumlah = detail.getJumlahKirim() != null ? detail.getJumlahKirim() : 0;
                long harga = detail.getHargaSatuan() != null ? detail.getHargaSatuan() : 0L;
                totalUnit += jumlah;
                subtotalBon += jumlah * harga;
            }
            long discount = sanitizeDiscount(bonReq.getDiskon(), subtotalBon);
            totalNilai += Math.max(0L, subtotalBon - discount);
        }
        for (Bon bon : selectedExistingBons) {
            totalUnit += bon.getTotalUnit() != null ? bon.getTotalUnit() : 0;
            totalNilai += bon.getTotalHarga() != null ? bon.getTotalHarga() : 0L;
        }

        pj.setTanggalBerangkat(req.getTanggalBerangkat());
        pj.setHariBerangkat(formatHariIndonesia(req.getTanggalBerangkat()));
        pj.setKeterangan(req.getKeterangan());
        pj.setModaTransportasi(PengantaranVia.getNamaById(req.getModaTransportasi()));
        pj.setStatus("PENDING");
        pj.setAlasanPenolakan(null);
        pj.setAlasanRevisi(null);
        pj.setTotalBon(req.getItems().size() + selectedExistingBons.size());
        pj.setTotalUnit(totalUnit);
        pj.setTotalNilai(totalNilai);
        if (dokumentasi != null && !dokumentasi.isEmpty()) {
            uploadStorageService.deleteIfExists(pj.getDokumentasiPath());
            pj.setDokumentasiPath(uploadStorageService.save("perjalanan", pj.getNoPerjalanan(), dokumentasi, pj.getTanggalBerangkat()));
        }
        applyLogistik(pj, req);

        Perjalanan saved = repo.save(pj);
        List<Bon> editableBons = existingBons.stream()
            .filter(bon -> !Boolean.FALSE.equals(bon.getEditableDariPerjalanan()))
            .toList();
        if (!editableBons.isEmpty()) {
            editableBons.forEach(bon -> {
                if (bon.getPembayaran() != null) {
                    uploadStorageService.deleteIfExists(bon.getPembayaran().getBuktiBayarPath());
                }
            });
            bonRepo.deleteAll(editableBons);
        }
        if (!detachedExistingBons.isEmpty()) {
            for (Bon bon : detachedExistingBons) {
                // Hanya lepaskan dari perjalanan ini. Tanggal/status/verifikasi historis
                // TIDAK dihapus supaya bon tetap muncul di tagihan & laporan periode yang benar.
                bon.setPerjalananId(null);
                bon.setNoPerjalanan(null);
                bon.setDokumentasiPath(null);
            }
            bonRepo.saveAll(detachedExistingBons);
        }
        List<Bon> rebuiltBons = buildBonItems(saved, req.getItems());
        if (!rebuiltBons.isEmpty()) {
            bonRepo.saveAll(rebuiltBons);
        }
        attachExistingBons(saved, selectedExistingBons);
        syncBonStatus(saved);
        recalculatePerjalananTotals(saved.getId());
        logService.catat("PERJALANAN", "EDIT", "Edit perjalanan " + pj.getNoPerjalanan(), saved.getId());
        return saved;
    }

    /**
     * Isi data logistik rute: BBM, odometer/jarak. Biaya BBM dan konsumsi km/liter dihitung otomatis.
     */
    private void applyLogistik(Perjalanan pj, PerjalananRequest req) {
        pj.setBbmLiter(sanitizePositif(req.getBbmLiter()));
        pj.setBbmHargaPerLiter(sanitizePositifLong(req.getBbmHargaPerLiter()));
        pj.setOdometerAwal(req.getOdometerAwal());
        pj.setOdometerAkhir(req.getOdometerAkhir());

        Double jarak = req.getJarakAktualKm();
        if (jarak == null && req.getOdometerAwal() != null && req.getOdometerAkhir() != null
                && req.getOdometerAkhir() >= req.getOdometerAwal()) {
            jarak = (double) (req.getOdometerAkhir() - req.getOdometerAwal());
        }
        pj.setJarakAktualKm(sanitizePositif(jarak));
        pj.setEstimasiJarakKm(sanitizePositif(req.getEstimasiJarakKm()));

        if (pj.getBbmLiter() != null && pj.getBbmLiter() > 0) {
            pj.setBbmBiaya(pj.getBbmHargaPerLiter() != null
                ? Math.round(pj.getBbmLiter() * pj.getBbmHargaPerLiter())
                : null);
            pj.setKonsumsiKmPerLiter(pj.getJarakAktualKm() != null
                ? Math.round((pj.getJarakAktualKm() / pj.getBbmLiter()) * 100.0) / 100.0
                : null);
        } else {
            pj.setBbmBiaya(null);
            pj.setKonsumsiKmPerLiter(null);
        }
    }

    private Double sanitizePositif(Double value) {
        return value != null && value >= 0 ? value : null;
    }

    private Long sanitizePositifLong(Long value) {
        return value != null && value >= 0 ? value : null;
    }

    public void delete(String id) {
        Perjalanan pj = findById(id);
        if (!"PENDING".equals(pj.getStatus()) && !"DIREVISI".equals(pj.getStatus()))
            throw new IllegalStateException("Hanya perjalanan PENDING atau DIREVISI yang bisa dihapus");
        logService.catat("PERJALANAN", "HAPUS", "Hapus perjalanan " + pj.getNoPerjalanan(), id);
        List<Bon> bons = bonRepo.findByPerjalananIdOrderByCreatedAtAsc(id);
        List<Bon> editableBons = bons.stream()
            .filter(bon -> !Boolean.FALSE.equals(bon.getEditableDariPerjalanan()))
            .toList();
        List<Bon> lockedExistingBons = bons.stream()
            .filter(bon -> Boolean.FALSE.equals(bon.getEditableDariPerjalanan()))
            .toList();
        uploadStorageService.deleteIfExists(pj.getDokumentasiPath());
        if (!editableBons.isEmpty()) {
            editableBons.forEach(bon -> {
                if (bon.getPembayaran() != null) {
                    uploadStorageService.deleteIfExists(bon.getPembayaran().getBuktiBayarPath());
                }
            });
            bonRepo.deleteAll(editableBons);
        }
        for (Bon bon : lockedExistingBons) {
            // Sama seperti edit: lepaskan dari perjalanan tanpa menghapus jejak historis.
            bon.setPerjalananId(null);
            bon.setNoPerjalanan(null);
            bon.setDokumentasiPath(null);
        }
        if (!lockedExistingBons.isEmpty()) {
            bonRepo.saveAll(lockedExistingBons);
        }
        repo.delete(pj);
    }

    public Perjalanan verifikasi(String id) {
        Perjalanan pj = findById(id);
        if (hasPendingInfoDraft(pj)) {
            return terimaInfoRevisi(id);
        }
        if (!"PENDING".equals(pj.getStatus()) && !"DIREVISI".equals(pj.getStatus()))
            throw new IllegalStateException("Hanya perjalanan PENDING atau DIREVISI yang bisa diverifikasi");
        String username = currentUsername();
        LocalDateTime now = LocalDateTime.now();
        pj.setStatus("DIVERIFIKASI");
        pj.setAlasanPenolakan(null);
        pj.setAlasanRevisi(null);
        pj.setDiverifikasiOleh(username);
        pj.setDiverifikasiAt(now);
        appendVerificationLog(pj, "DIVERIFIKASI", "VERIFIKASI", null, username, now);
        Perjalanan saved = repo.save(pj);
        syncBonStatus(saved);
        logService.catat("PERJALANAN", "VERIFIKASI",
            "Verifikasi perjalanan " + pj.getNoPerjalanan() + " (" + pj.getTotalUnit() + " unit siap dikirim)",
            saved.getId());
        return saved;
    }

    public Perjalanan selesai(String id) {
        Perjalanan pj = findById(id);
        if (!"DIVERIFIKASI".equals(pj.getStatus()))
            throw new IllegalStateException("Perjalanan harus diverifikasi lebih dulu sebelum diselesaikan");
        String username = currentUsername();
        LocalDateTime now = LocalDateTime.now();
        pj.setStatus("SELESAI");
        pj.setDiverifikasiOleh(username);
        pj.setDiverifikasiAt(now);
        appendVerificationLog(pj, "SELESAI", "KONFIRMASI_SELESAI", null, username, now);
        Perjalanan saved = repo.save(pj);
        syncBonStatus(saved);
        logService.catat("PERJALANAN", "SELESAI",
            "Konfirmasi selesai perjalanan " + pj.getNoPerjalanan() + " (" + pj.getTotalUnit() + " unit keluar)",
            saved.getId());
        return saved;
    }

    public Perjalanan revisi(String id, String alasanRevisi) {
        Perjalanan pj = findById(id);
        if (!"PENDING".equals(pj.getStatus()) && !"DIREVISI".equals(pj.getStatus()))
            throw new IllegalStateException("Hanya perjalanan PENDING atau DIREVISI yang bisa direvisi");
        String username = currentUsername();
        LocalDateTime now = LocalDateTime.now();
        pj.setStatus("DIREVISI");
        pj.setAlasanRevisi(alasanRevisi);
        pj.setAlasanPenolakan(null);
        pj.setDiverifikasiOleh(username);
        pj.setDiverifikasiAt(now);
        appendVerificationLog(pj, "DIREVISI", "REVISI", alasanRevisi, username, now);
        Perjalanan saved = repo.save(pj);
        syncBonStatus(saved);
        logService.catat("PERJALANAN", "REVISI",
            "Minta revisi perjalanan " + pj.getNoPerjalanan() + ": " + alasanRevisi,
            saved.getId());
        return saved;
    }

    public Perjalanan tolak(String id, String alasan) {
        Perjalanan pj = findById(id);
        if (hasPendingInfoDraft(pj)) {
            return tolakInfoRevisi(id, alasan);
        }
        if ("SELESAI".equals(pj.getStatus()))
            throw new IllegalStateException("Perjalanan selesai tidak bisa ditolak");
        String username = currentUsername();
        LocalDateTime now = LocalDateTime.now();
        pj.setStatus("DITOLAK");
        pj.setAlasanPenolakan(alasan);
        pj.setAlasanRevisi(null);
        pj.setDiverifikasiOleh(username);
        pj.setDiverifikasiAt(now);
        appendVerificationLog(pj, "DITOLAK", "TOLAK", alasan, username, now);
        Perjalanan saved = repo.save(pj);
        syncBonStatus(saved);
        logService.catat("PERJALANAN", "TOLAK",
            "Tolak perjalanan " + pj.getNoPerjalanan() + ": " + alasan, saved.getId());
        return saved;
    }

    public PerjalananInfoRequest buildInfoRequest(Perjalanan pj) {
        PerjalananInfoRequest req = new PerjalananInfoRequest();
        boolean useDraft = hasPendingInfoDraft(pj);
        req.setTanggalBerangkat(useDraft ? pj.getDraftTanggalBerangkat() : pj.getTanggalBerangkat());
        req.setModaTransportasi(PengantaranVia.getIdByNama(useDraft ? pj.getDraftModaTransportasi() : pj.getModaTransportasi()));
        req.setKeterangan(useDraft ? pj.getDraftKeterangan() : pj.getKeterangan());
        req.setDokumentasiPath(useDraft ? pj.getDraftDokumentasiPath() : pj.getDokumentasiPath());
        return req;
    }

    public boolean canSubmitInfoRevision(Perjalanan pj) {
        return "DIVERIFIKASI".equalsIgnoreCase(pj.getStatus())
            || "SELESAI".equalsIgnoreCase(pj.getStatus())
            || hasPendingInfoDraft(pj);
    }

    public boolean hasPendingInfoDraft(Perjalanan pj) {
        return pj.getDraftTanggalBerangkat() != null
            || pj.getDraftHariBerangkat() != null
            || pj.getDraftModaTransportasi() != null
            || pj.getDraftKeterangan() != null
            || pj.getDraftDokumentasiPath() != null;
    }

    public Perjalanan submitInfoRevision(String id, PerjalananInfoRequest req, MultipartFile dokumentasi) {
        Perjalanan pj = findById(id);
        if (!canSubmitInfoRevision(pj)) {
            throw new IllegalStateException("Informasi perjalanan hanya bisa direvisi setelah diverifikasi atau selesai.");
        }

        boolean sedangEditDraft = hasPendingInfoDraft(pj);
        String modaSebelum = sedangEditDraft ? coalesce(pj.getDraftModaTransportasi(), pj.getModaTransportasi()) : pj.getModaTransportasi();
        LocalDate tanggalSebelum = sedangEditDraft && pj.getDraftTanggalBerangkat() != null ? pj.getDraftTanggalBerangkat() : pj.getTanggalBerangkat();
        String hariSebelum = sedangEditDraft ? coalesce(pj.getDraftHariBerangkat(), pj.getHariBerangkat()) : pj.getHariBerangkat();
        String keteranganSebelum = sedangEditDraft ? coalesce(pj.getDraftKeterangan(), pj.getKeterangan()) : pj.getKeterangan();
        String dokumentasiSebelum = sedangEditDraft ? coalesce(pj.getDraftDokumentasiPath(), pj.getDokumentasiPath()) : pj.getDokumentasiPath();

        String modaBaru = PengantaranVia.getNamaById(req.getModaTransportasi());
        String hariBaru = formatHariIndonesia(req.getTanggalBerangkat());

        if (!sedangEditDraft) {
            pj.setDraftStatusSebelum(pj.getStatus());
        }
        pj.setDraftTanggalBerangkat(req.getTanggalBerangkat());
        pj.setDraftHariBerangkat(hariBaru);
        pj.setDraftModaTransportasi(modaBaru);
        pj.setDraftKeterangan(req.getKeterangan());

        if (dokumentasi != null && !dokumentasi.isEmpty()) {
            uploadStorageService.deleteIfExists(pj.getDraftDokumentasiPath());
            pj.setDraftDokumentasiPath(uploadStorageService.save("perjalanan", pj.getNoPerjalanan() + "-draft", dokumentasi, req.getTanggalBerangkat()));
        } else if (!sedangEditDraft) {
            pj.setDraftDokumentasiPath(pj.getDokumentasiPath());
        }

        LocalDateTime now = LocalDateTime.now();
        String username = currentUsername();
        pj.setStatus("DIREVISI");
        pj.setAlasanRevisi("Menunggu verifikasi ulang perubahan informasi perjalanan");
        pj.setAlasanPenolakan(null);
        appendVerificationLog(pj, "DIREVISI", "REVISI_INFORMASI", sedangEditDraft ? "Draft informasi perjalanan diperbarui" : "Perubahan informasi perjalanan diajukan", username, now);
        appendInfoChangeLog(
            pj,
            sedangEditDraft ? "EDIT_DRAFT_INFORMASI" : "AJUKAN_REVISI_INFORMASI",
            "MENUNGGU_VERIFIKASI",
            sedangEditDraft ? "Draft informasi perjalanan diperbarui" : "Pengajuan revisi informasi perjalanan",
            null,
            modaSebelum,
            modaBaru,
            tanggalSebelum,
            req.getTanggalBerangkat(),
            hariSebelum,
            hariBaru,
            keteranganSebelum,
            req.getKeterangan(),
            dokumentasiSebelum,
            pj.getDraftDokumentasiPath(),
            username,
            now
        );
        Perjalanan saved = repo.save(pj);
        syncBonStatus(saved);
        logService.catat("PERJALANAN", sedangEditDraft ? "EDIT_DRAFT_INFORMASI" : "AJUKAN_REVISI_INFORMASI",
            (sedangEditDraft ? "Perbarui draft informasi perjalanan " : "Ajukan revisi informasi perjalanan ") + pj.getNoPerjalanan(),
            saved.getId());
        return saved;
    }

    public Perjalanan terimaInfoRevisi(String id) {
        Perjalanan pj = findById(id);
        if (!hasPendingInfoDraft(pj)) {
            throw new IllegalStateException("Tidak ada draft perubahan informasi perjalanan.");
        }
        if (pj.getDraftTanggalBerangkat() != null) pj.setTanggalBerangkat(pj.getDraftTanggalBerangkat());
        if (pj.getDraftHariBerangkat() != null) pj.setHariBerangkat(pj.getDraftHariBerangkat());
        if (pj.getDraftModaTransportasi() != null) pj.setModaTransportasi(pj.getDraftModaTransportasi());
        pj.setKeterangan(pj.getDraftKeterangan());
        if (pj.getDraftDokumentasiPath() != null) {
            if (pj.getDokumentasiPath() != null && !pj.getDokumentasiPath().equals(pj.getDraftDokumentasiPath())) {
                uploadStorageService.deleteIfExists(pj.getDokumentasiPath());
            }
            pj.setDokumentasiPath(pj.getDraftDokumentasiPath());
        }
        clearInfoDraft(pj);
        LocalDateTime now = LocalDateTime.now();
        String username = currentUsername();
        pj.setStatus("DIVERIFIKASI");
        pj.setAlasanRevisi(null);
        pj.setAlasanPenolakan(null);
        pj.setDiverifikasiOleh(username);
        pj.setDiverifikasiAt(now);
        appendVerificationLog(pj, "DIVERIFIKASI", "TERIMA_REVISI_INFORMASI", "Perubahan informasi perjalanan diterima", username, now);
        appendInfoChangeLog(pj, "TERIMA_REVISI_INFORMASI", "DITERIMA", "Perubahan informasi perjalanan diterima", null,
            null, pj.getModaTransportasi(), null, pj.getTanggalBerangkat(), null, pj.getHariBerangkat(),
            null, pj.getKeterangan(), null, pj.getDokumentasiPath(), username, now);
        Perjalanan saved = repo.save(pj);
        syncBonStatus(saved);
        logService.catat("PERJALANAN", "TERIMA_REVISI_INFORMASI",
            "Terima revisi informasi perjalanan " + pj.getNoPerjalanan(), saved.getId());
        return saved;
    }

    public Perjalanan tolakInfoRevisi(String id, String alasan) {
        Perjalanan pj = findById(id);
        if (!hasPendingInfoDraft(pj)) {
            throw new IllegalStateException("Tidak ada draft perubahan informasi perjalanan.");
        }
        uploadStorageService.deleteIfExists(pj.getDraftDokumentasiPath());
        String statusSebelum = pj.getDraftStatusSebelum() != null ? pj.getDraftStatusSebelum() : "DIVERIFIKASI";
        clearInfoDraft(pj);
        pj.setStatus(statusSebelum);
        pj.setAlasanPenolakan(alasan);
        pj.setAlasanRevisi(null);
        pj.setDiverifikasiOleh(currentUsername());
        pj.setDiverifikasiAt(LocalDateTime.now());
        appendVerificationLog(pj, statusSebelum, "TOLAK_REVISI_INFORMASI", alasan, pj.getDiverifikasiOleh(), pj.getDiverifikasiAt());
        appendInfoChangeLog(pj, "TOLAK_REVISI_INFORMASI", "DITOLAK", "Perubahan informasi perjalanan ditolak", alasan,
            null, null, null, null, null, null, null, null, null, null, pj.getDiverifikasiOleh(), pj.getDiverifikasiAt());
        Perjalanan saved = repo.save(pj);
        syncBonStatus(saved);
        logService.catat("PERJALANAN", "TOLAK_REVISI_INFORMASI",
            "Tolak revisi informasi perjalanan " + pj.getNoPerjalanan() + ": " + alasan, saved.getId());
        return saved;
    }

    public int hitungTotalKeluar() {
        int total = 0;
        for (Perjalanan pj : repo.findByStatus("SELESAI")) {
            total += pj.getTotalUnit() != null ? pj.getTotalUnit() : 0;
        }
        return total;
    }

    private List<Bon> buildBonItems(Perjalanan perjalanan, List<ItemPerjalananRequest> reqs) {
        List<Bon> result = new ArrayList<>();
        if (reqs == null) return result;
        for (ItemPerjalananRequest req : reqs) {
            var mitra = mitraRepo.findById(req.getMitraId()).orElse(null);
            String mitraNama = mitra != null ? mitra.getNamaToko() : req.getMitraId();
            String mitraKode = mitra != null ? mitra.getKodeToko() : "-";

            List<ItemPerjalanan> details = buildBonDetails(req.getDetails());
            int totalUnit = 0;
            long totalHarga = 0L;
            for (ItemPerjalanan detail : details) {
                totalUnit += detail.getJumlahKirim() != null ? detail.getJumlahKirim() : 0;
                totalHarga += detail.getTotalHarga() != null ? detail.getTotalHarga() : 0L;
            }
            long discount = sanitizeDiscount(req.getDiskon(), totalHarga);
            ItemPerjalanan firstDetail = details.isEmpty() ? null : details.get(0);

            Bon bon = new Bon();
            bon.setPerjalananId(perjalanan.getId());
            bon.setNoBon(generateNoBon());
            bon.setNoPerjalanan(perjalanan.getNoPerjalanan());
            bon.setTanggalBerangkat(perjalanan.getTanggalBerangkat());
            bon.setModaTransportasi(perjalanan.getModaTransportasi());
            bon.setDokumentasiPath(perjalanan.getDokumentasiPath());
            bon.setPerjalananStatus(perjalanan.getStatus());
            bon.setDiverifikasiOleh(perjalanan.getDiverifikasiOleh());
            bon.setDiverifikasiAt(perjalanan.getDiverifikasiAt());
            bon.setMitraId(req.getMitraId());
            bon.setMitraNama(mitraNama);
            bon.setMitraKode(mitraKode);
            bon.setTanggalPemesanan(req.getTanggalPemesanan() != null ? req.getTanggalPemesanan() : LocalDate.now());
            bon.setHariPemesanan(formatHariIndonesia(bon.getTanggalPemesanan()));
            bon.setEditableDariPerjalanan(true);
            bon.setItems(details);
            bon.setTotalUnit(totalUnit);
            bon.setDiskon(discount);
            bon.setTotalHarga(Math.max(0L, totalHarga - discount));
            bon.setKeterangan(req.getKeterangan());
            bon.setPembayaran(new Pembayaran());
            if (firstDetail != null) {
                bon.setJenisBarang(firstDetail.getJenisBarang());
                bon.setJenisBarangNama(firstDetail.getJenisBarangNama());
                bon.setUkuranBarang(firstDetail.getUkuranBarang());
                bon.setUkuranBarangNama(firstDetail.getUkuranBarangNama());
                bon.setJenisHargaId(firstDetail.getJenisHargaId());
                bon.setJenisHargaNama(firstDetail.getJenisHargaNama());
                bon.setJumlahKirim(firstDetail.getJumlahKirim());
                bon.setHargaSatuan(firstDetail.getHargaSatuan());
            }
            result.add(bon);
        }
        return result;
    }

    private long sanitizeDiscount(Long discount, long subtotal) {
        long safeDiscount = discount != null && discount > 0 ? discount : 0L;
        return Math.min(safeDiscount, Math.max(0L, subtotal));
    }

    private List<ItemPerjalanan> buildBonDetails(List<DetailBonRequest> reqs) {
        List<ItemPerjalanan> result = new ArrayList<>();
        if (reqs == null) return result;

        Map<String, String> hargaNamaById = new HashMap<>();
        for (var harga : dataCache.get("jenisHarga.findAll", jenisHargaRepo::findAll)) {
            hargaNamaById.put(harga.getId(), harga.getNamaJenisHarga());
        }

        for (DetailBonRequest req : reqs) {
            String jenisBarangNama = JenisBarang.getAll().stream()
                .filter(j -> j.getId().equals(req.getJenisBarang()))
                .map(JenisBarang::getNama).findFirst().orElse(req.getJenisBarang());

            String ukuranBarangNama = UkuranBarang.getAll().stream()
                .filter(u -> u.getId().equals(req.getUkuranBarang()))
                .map(UkuranBarang::getNama).findFirst().orElse(req.getUkuranBarang());

            String jenisHargaNama = hargaNamaById.getOrDefault(req.getJenisHargaId(), req.getJenisHargaId());

            long total = 0L;
            if (req.getJumlahKirim() != null && req.getHargaSatuan() != null) {
                total = (long) req.getJumlahKirim() * req.getHargaSatuan();
            }

            ItemPerjalanan item = new ItemPerjalanan();
            item.setJenisBarang(req.getJenisBarang());
            item.setJenisBarangNama(jenisBarangNama);
            item.setUkuranBarang(req.getUkuranBarang());
            item.setUkuranBarangNama(ukuranBarangNama);
            item.setJenisHargaId(req.getJenisHargaId());
            item.setJenisHargaNama(jenisHargaNama);
            item.setJumlahKirim(req.getJumlahKirim());
            item.setHargaSatuan(req.getHargaSatuan());
            item.setTotalHarga(total);
            result.add(item);
        }

        return result;
    }

    private String generateNoPerjalanan() {
        String prefix = "PJ-" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd")) + "-";
        long seq = sequenceCounterService.nextValue("perjalanan_" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE));
        return prefix + String.format("%03d", seq);
    }

    private String generateNoBon() {
        String prefix = "BON-" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd")) + "-";
        long seq = sequenceCounterService.nextValue("bon_" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE));
        return prefix + String.format("%03d", seq);
    }

    private String currentUsername() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null ? auth.getName() : "system";
    }

    private void syncBonStatus(Perjalanan perjalanan) {
        List<Bon> bons = bonRepo.findByPerjalananIdOrderByCreatedAtAsc(perjalanan.getId());
        for (Bon bon : bons) {
            bon.setNoPerjalanan(perjalanan.getNoPerjalanan());
            bon.setTanggalBerangkat(perjalanan.getTanggalBerangkat());
            bon.setModaTransportasi(perjalanan.getModaTransportasi());
            bon.setDokumentasiPath(perjalanan.getDokumentasiPath());
            bon.setPerjalananStatus("DITOLAK".equals(perjalanan.getStatus()) ? "DIBATALKAN" : perjalanan.getStatus());
            bon.setDiverifikasiOleh(perjalanan.getDiverifikasiOleh());
            bon.setDiverifikasiAt(perjalanan.getDiverifikasiAt());
        }
        bonRepo.saveAll(bons);
    }

    private void validateStokTersedia(List<ItemPerjalananRequest> bonRequests, String excludePerjalananId) {
        Map<String, Integer> stokTersedia = stokMasukService.hitungStokTersediaPerKategori(excludePerjalananId);
        Map<String, Integer> totalRequestPerKategori = new LinkedHashMap<>();

        for (ItemPerjalananRequest bonReq : bonRequests) {
            if (bonReq.getDetails() == null) continue;
            for (DetailBonRequest detail : bonReq.getDetails()) {
                if (detail.getJenisBarang() == null || detail.getUkuranBarang() == null) continue;
                String key = buildKategoriKey(detail.getJenisBarang(), detail.getUkuranBarang());
                totalRequestPerKategori.merge(key, detail.getJumlahKirim() != null ? detail.getJumlahKirim() : 0, Integer::sum);
            }
        }

        for (Map.Entry<String, Integer> entry : totalRequestPerKategori.entrySet()) {
            int tersedia = Math.max(0, stokTersedia.getOrDefault(entry.getKey(), 0));
            if (entry.getValue() > tersedia) {
                throw new IllegalArgumentException("Stok tersedia tidak cukup untuk kategori " + formatKategori(entry.getKey())
                    + ". Diminta " + entry.getValue() + " unit, tersedia " + tersedia + " unit.");
            }
        }
    }

    private String buildKategoriKey(String jenisId, String ukuranId) {
        return (jenisId != null ? jenisId : "-") + "::" + (ukuranId != null ? ukuranId : "-");
    }

    private String formatKategori(String key) {
        String[] parts = key != null ? key.split("::", 2) : new String[0];
        String jenisId = parts.length > 0 ? parts[0] : "-";
        String ukuranId = parts.length > 1 ? parts[1] : "-";

        String jenisNama = JenisBarang.getAll().stream()
            .filter(item -> item.getId().equals(jenisId))
            .map(JenisBarang::getNama)
            .findFirst()
            .orElse(jenisId);

        String ukuranNama = UkuranBarang.getAll().stream()
            .filter(item -> item.getId().equals(ukuranId))
            .map(UkuranBarang::getNama)
            .findFirst()
            .orElse(ukuranId);

        return jenisNama + " / " + ukuranNama;
    }

    private boolean hasAnyBonInput(PerjalananRequest req) {
        return !safeBonRequests(req.getItems()).isEmpty()
            || (req.getSelectedBonIds() != null && req.getSelectedBonIds().stream().anyMatch(id -> id != null && !id.isBlank()));
    }

    private List<ItemPerjalananRequest> safeBonRequests(List<ItemPerjalananRequest> items) {
        if (items == null) return List.of();
        return items.stream()
            .filter(item -> item != null)
            .filter(item -> item.getMitraId() != null || (item.getDetails() != null && !item.getDetails().isEmpty()))
            .toList();
    }

    private List<Bon> findSelectedExistingBons(List<String> selectedBonIds) {
        if (selectedBonIds == null || selectedBonIds.isEmpty()) {
            return List.of();
        }
        List<String> cleanIds = selectedBonIds.stream()
            .filter(id -> id != null && !id.isBlank())
            .distinct()
            .toList();
        if (cleanIds.isEmpty()) {
            return List.of();
        }
        List<Bon> bons = bonRepo.findAllById(cleanIds);
        if (bons.size() != cleanIds.size()) {
            throw new IllegalArgumentException("Ada bon existing yang tidak ditemukan.");
        }
        return bons;
    }

    private void attachExistingBons(Perjalanan perjalanan, List<Bon> selectedExistingBons) {
        if (selectedExistingBons == null || selectedExistingBons.isEmpty()) {
            return;
        }
        List<String> oldPerjalananIds = new ArrayList<>();
        for (Bon bon : selectedExistingBons) {
            if (bon.getPerjalananId() != null && !bon.getPerjalananId().isBlank()) {
                oldPerjalananIds.add(bon.getPerjalananId());
            }
            bon.setPerjalananId(perjalanan.getId());
            bon.setNoPerjalanan(perjalanan.getNoPerjalanan());
            bon.setTanggalBerangkat(perjalanan.getTanggalBerangkat());
            bon.setModaTransportasi(perjalanan.getModaTransportasi());
            bon.setDokumentasiPath(perjalanan.getDokumentasiPath());
            bon.setPerjalananStatus(perjalanan.getStatus());
            bon.setDiverifikasiOleh(perjalanan.getDiverifikasiOleh());
            bon.setDiverifikasiAt(perjalanan.getDiverifikasiAt());
            if (bon.getTanggalPemesanan() != null) {
                bon.setHariPemesanan(formatHariIndonesia(bon.getTanggalPemesanan()));
            }
            bon.setEditableDariPerjalanan(false);
        }
        bonRepo.saveAll(selectedExistingBons);
        oldPerjalananIds.stream().distinct()
            .filter(oldId -> !oldId.equals(perjalanan.getId()))
            .forEach(this::recalculatePerjalananTotals);
    }

    private void recalculatePerjalananTotals(String perjalananId) {
        if (perjalananId == null || perjalananId.isBlank()) return;
        repo.findById(perjalananId).ifPresent(perjalanan -> {
            List<Bon> bons = bonRepo.findByPerjalananIdOrderByCreatedAtAsc(perjalananId);
            int totalUnit = 0;
            long totalNilai = 0L;
            for (Bon bon : bons) {
                totalUnit += bon.getTotalUnit() != null ? bon.getTotalUnit() : 0;
                totalNilai += bon.getTotalHarga() != null ? bon.getTotalHarga() : 0L;
            }
            perjalanan.setTotalBon(bons.size());
            perjalanan.setTotalUnit(totalUnit);
            perjalanan.setTotalNilai(totalNilai);
            repo.save(perjalanan);
        });
    }

    private void appendVerificationLog(Perjalanan perjalanan, String status, String aksi, String alasan, String username, LocalDateTime waktu) {
        List<PerjalananVerifikasiLog> logs = perjalanan.getVerifikasiLogs() != null
            ? perjalanan.getVerifikasiLogs()
            : new ArrayList<>();
        PerjalananVerifikasiLog log = new PerjalananVerifikasiLog();
        log.setStatus(status);
        log.setAksi(aksi);
        log.setAlasan(alasan);
        log.setOleh(username);
        log.setWaktu(waktu);
        logs.add(0, log);
        perjalanan.setVerifikasiLogs(logs);
    }

    private void appendInfoChangeLog(Perjalanan perjalanan,
                                     String aksi,
                                     String status,
                                     String catatan,
                                     String alasanPenolakan,
                                     String modaSebelum,
                                     String modaSesudah,
                                     LocalDate tanggalSebelum,
                                     LocalDate tanggalSesudah,
                                     String hariSebelum,
                                     String hariSesudah,
                                     String keteranganSebelum,
                                     String keteranganSesudah,
                                     String dokumentasiSebelum,
                                     String dokumentasiSesudah,
                                     String oleh,
                                     LocalDateTime waktu) {
        List<PerjalananInfoChangeLog> logs = perjalanan.getInfoChangeLogs() != null
            ? perjalanan.getInfoChangeLogs()
            : new ArrayList<>();
        PerjalananInfoChangeLog log = new PerjalananInfoChangeLog();
        log.setAksi(aksi);
        log.setStatus(status);
        log.setCatatan(catatan);
        log.setAlasanPenolakan(alasanPenolakan);
        log.setOleh(oleh);
        log.setWaktu(waktu);
        log.setModaTransportasiSebelum(modaSebelum);
        log.setModaTransportasiSesudah(modaSesudah);
        log.setTanggalBerangkatSebelum(tanggalSebelum);
        log.setTanggalBerangkatSesudah(tanggalSesudah);
        log.setHariBerangkatSebelum(hariSebelum);
        log.setHariBerangkatSesudah(hariSesudah);
        log.setKeteranganSebelum(keteranganSebelum);
        log.setKeteranganSesudah(keteranganSesudah);
        log.setDokumentasiPathSebelum(dokumentasiSebelum);
        log.setDokumentasiPathSesudah(dokumentasiSesudah);
        logs.add(0, log);
        perjalanan.setInfoChangeLogs(logs);
    }

    private void clearInfoDraft(Perjalanan perjalanan) {
        perjalanan.setDraftStatusSebelum(null);
        perjalanan.setDraftTanggalBerangkat(null);
        perjalanan.setDraftHariBerangkat(null);
        perjalanan.setDraftModaTransportasi(null);
        perjalanan.setDraftKeterangan(null);
        perjalanan.setDraftDokumentasiPath(null);
    }

    private String coalesce(String primary, String fallback) {
        return primary != null ? primary : fallback;
    }

    private boolean containsIgnoreCase(String source, String keyword) {
        return source != null && keyword != null && source.toLowerCase().contains(keyword.trim().toLowerCase());
    }

    private boolean isWithinRange(LocalDate target, LocalDate from, LocalDate to) {
        if (target == null) {
            return false;
        }
        return (from == null || !target.isBefore(from)) && (to == null || !target.isAfter(to));
    }

    private String formatHariIndonesia(LocalDate tanggal) {
        if (tanggal == null) return null;
        return tanggal.getDayOfWeek().getDisplayName(TextStyle.FULL, LOCALE_ID);
    }
}
