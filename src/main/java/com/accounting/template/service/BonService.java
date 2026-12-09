package com.accounting.template.service;

import com.accounting.template.constant.JenisBarang;
import com.accounting.template.constant.UkuranBarang;
import com.accounting.template.dto.request.BonRevisionDetailRequest;
import com.accounting.template.dto.request.BonRevisionRequest;
import com.accounting.template.dto.request.PembayaranRequest;
import com.accounting.template.model.Bon;
import com.accounting.template.model.BonRevisionLog;
import com.accounting.template.model.ItemPerjalanan;
import com.accounting.template.model.Pembayaran;
import com.accounting.template.model.PembayaranNominalLog;
import com.accounting.template.model.PembayaranStatusLog;
import com.accounting.template.model.Perjalanan;
import com.accounting.template.model.JenisHarga;
import com.accounting.template.repository.BonRepository;
import com.accounting.template.repository.JenisHargaRepository;
import com.accounting.template.repository.PerjalananRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class BonService {

    @Autowired private BonRepository bonRepo;
    @Autowired private PerjalananRepository perjalananRepo;
    @Autowired private JenisHargaRepository jenisHargaRepo;
    @Autowired private StokMasukService stokMasukService;
    @Autowired private UploadStorageService uploadStorageService;
    @Autowired private NotifikasiService notifikasiService;

    public List<Bon> findAllForExport(String keyword,
                                      String filterStatus,
                                      String filterRevisi,
                                      String metodePembayaran,
                                      LocalDate tanggalDari,
                                      LocalDate tanggalSampai) {
        List<Bon> bonList;
        if (keyword != null && !keyword.isBlank()) {
            bonList = bonRepo.findByKeyword(keyword, org.springframework.data.domain.Pageable.unpaged()).getContent();
        } else {
            bonList = bonRepo.findAll(org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.DESC, "createdAt"));
        }
        return filterBonList(bonList, filterStatus, filterRevisi, metodePembayaran, tanggalDari, tanggalSampai);
    }

    /** Sama seperti findAllForExport tapi tanpa items/draft/riwayat — untuk daftar halaman. */
    public List<Bon> findAllForExportRingkas(String keyword,
                                             String filterStatus,
                                             String filterRevisi,
                                             String metodePembayaran,
                                             LocalDate tanggalDari,
                                             LocalDate tanggalSampai) {
        List<Bon> bonList;
        if (keyword != null && !keyword.isBlank()) {
            bonList = bonRepo.findByKeywordRingkas(keyword, org.springframework.data.domain.Pageable.unpaged()).getContent();
        } else {
            bonList = bonRepo.findAllRingkas(org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.DESC, "createdAt"));
        }
        return filterBonList(bonList, filterStatus, filterRevisi, metodePembayaran, tanggalDari, tanggalSampai);
    }

    private List<Bon> filterBonList(List<Bon> bonList,
                                    String filterStatus,
                                    String filterRevisi,
                                    String metodePembayaran,
                                    LocalDate tanggalDari,
                                    LocalDate tanggalSampai) {
        return bonList.stream()
            .filter(bon -> matchesPaymentStatus(bon, filterStatus))
            .filter(bon -> matchesPaymentMethod(bon, metodePembayaran))
            .filter(bon -> matchesRevisionFilter(bon, filterRevisi))
            .filter(bon -> matchesDateRange(bon, tanggalDari, tanggalSampai))
            .toList();
    }

    public Bon findById(String id) {
        return bonRepo.findById(id)
            .orElseThrow(() -> new RuntimeException("Bon tidak ditemukan"));
    }

    public PembayaranRequest buildPembayaranRequest(Bon bon) {
        PembayaranRequest req = new PembayaranRequest();
        if (bon.getPembayaran() != null) {
            Pembayaran existing = bon.getPembayaran();
            req.setMetodePembayaran(existing.getMetodePembayaran());
            req.setStatusPembayaran("Menunggu Verifikasi Pelunasan".equalsIgnoreCase(existing.getStatusPembayaran()) ? "Lunas" : existing.getStatusPembayaran());
            req.setTanggalJatuhTempo(existing.getTanggalJatuhTempo());
            req.setTanggalPembayaran(existing.getTanggalPembayaran());
            req.setCatatan(existing.getCatatan());
        }
        return req;
    }

    public BonRevisionRequest buildRevisionRequest(Bon bon) {
        BonRevisionRequest req = new BonRevisionRequest();
        boolean useDraft = "MENUNGGU_VERIFIKASI".equalsIgnoreCase(bon.getRevisiStatus())
            && bon.getDraftItems() != null
            && !bon.getDraftItems().isEmpty();
        req.setDiskon(useDraft ? bon.getDraftDiskon() : bon.getDiskon());
        req.setKeterangan(useDraft ? bon.getDraftKeterangan() : bon.getKeterangan());

        List<BonRevisionDetailRequest> items = new ArrayList<>();
        List<ItemPerjalanan> sourceItems = useDraft
            ? bon.getDraftItems()
            : (bon.getItems() != null ? bon.getItems() : List.of());
        for (ItemPerjalanan item : sourceItems) {
            BonRevisionDetailRequest detail = new BonRevisionDetailRequest();
            detail.setJenisBarang(item.getJenisBarang());
            detail.setUkuranBarang(item.getUkuranBarang());
            detail.setJenisHargaId(item.getJenisHargaId());
            detail.setJumlahKirim(item.getJumlahKirim());
            detail.setHargaSatuan(item.getHargaSatuan());
            items.add(detail);
        }
        req.setItems(items);
        return req;
    }

    public void applyPembayaran(Bon bon,
                                PembayaranRequest req,
                                MultipartFile buktiBayar,
                                MultipartFile buktiBonFisik,
                                String username) {
        validatePembayaranUpdate(bon, req);

        Pembayaran bayar = bon.getPembayaran() != null ? bon.getPembayaran() : new Pembayaran();
        ensurePembayaranLogsInitialized(bayar);

        long totalBon = bon.getTotalHarga() != null ? bon.getTotalHarga() : 0L;
        long totalTerbayarSebelumnya = bayar.getNominalDibayar() != null ? bayar.getNominalDibayar() : 0L;
        long nominalUpdate = req.getNominalDibayar() != null ? req.getNominalDibayar() : 0L;
        long totalTerbayarBaru = totalTerbayarSebelumnya + nominalUpdate;
        LocalDate tanggalPembayaranEfektif = req.getTanggalPembayaran() != null ? req.getTanggalPembayaran() : LocalDate.now();
        LocalDateTime waktuUpdate = LocalDateTime.now();

        boolean statusChanged = isDifferent(bayar.getMetodePembayaran(), req.getMetodePembayaran())
            || isDifferent(bayar.getStatusPembayaran(), req.getStatusPembayaran())
            || isDifferent(bayar.getTanggalJatuhTempo(), req.getTanggalJatuhTempo())
            || (bayar.getRiwayatStatus() == null || bayar.getRiwayatStatus().isEmpty());

        bayar.setMetodePembayaran(req.getMetodePembayaran());
        bayar.setStatusPembayaran(resolveStoredPaymentStatus(req, totalBon, totalTerbayarBaru));
        bayar.setTanggalJatuhTempo(req.getTanggalJatuhTempo());
        bayar.setTanggalPembayaran(nominalUpdate > 0 ? tanggalPembayaranEfektif : req.getTanggalPembayaran());
        bayar.setNominalDibayar(totalTerbayarBaru);
        bayar.setCatatan(req.getCatatan());
        bayar.setDiupdateOleh(username);
        bayar.setDiupdateAt(waktuUpdate);
        if (isWaitingPelunasanVerificationStatus(bayar.getStatusPembayaran())) {
            bayar.setStatusVerifikasiPelunasan("MENUNGGU_VERIFIKASI");
            bayar.setVerifikasiPelunasanOleh(null);
            bayar.setVerifikasiPelunasanAt(null);
            bayar.setAlasanTolakVerifikasi(null);
        } else {
            bayar.setStatusVerifikasiPelunasan(null);
            bayar.setVerifikasiPelunasanOleh(null);
            bayar.setVerifikasiPelunasanAt(null);
            bayar.setAlasanTolakVerifikasi(null);
        }

        if (buktiBayar != null && !buktiBayar.isEmpty()) {
            uploadStorageService.deleteIfExists(bayar.getBuktiBayarPath());
            bayar.setBuktiBayarPath(savePaymentProof(buktiBayar, bon.getNoBon(), tanggalPembayaranEfektif));
        }
        if (buktiBonFisik != null && !buktiBonFisik.isEmpty()) {
            uploadStorageService.deleteIfExists(bayar.getBuktiBonFisikPath());
            bayar.setBuktiBonFisikPath(savePaymentPhysicalProof(buktiBonFisik, bon.getNoBon(), tanggalPembayaranEfektif));
        }

        if (nominalUpdate > 0) {
            PembayaranNominalLog nominalLog = new PembayaranNominalLog();
            nominalLog.setNominalBayar(nominalUpdate);
            nominalLog.setTotalTerbayar(totalTerbayarBaru);
            nominalLog.setSisaTagihan(Math.max(0L, totalBon - totalTerbayarBaru));
            nominalLog.setTanggalPembayaran(tanggalPembayaranEfektif);
            nominalLog.setCatatan(req.getCatatan());
            nominalLog.setDiupdateOleh(username);
            nominalLog.setDiupdateAt(waktuUpdate);
            bayar.getRiwayatNominal().add(0, nominalLog);
        }

        if (statusChanged) {
            PembayaranStatusLog statusLog = new PembayaranStatusLog();
            statusLog.setMetodePembayaran(req.getMetodePembayaran());
            statusLog.setStatusPembayaran(resolveDisplayPaymentStatus(bon, bayar));
            statusLog.setTanggalJatuhTempo(req.getTanggalJatuhTempo());
            statusLog.setCatatan(req.getCatatan());
            statusLog.setDiupdateOleh(username);
            statusLog.setDiupdateAt(waktuUpdate);
            bayar.getRiwayatStatus().add(0, statusLog);
        }

        bon.setPembayaran(bayar);
        bonRepo.save(bon);
        if (isLunasVerified(bon)) {
            notifikasiService.deleteByReferensiId(bon.getId());
        }
    }

    public void verifyPelunasan(Bon bon, String username) {
        Pembayaran bayar = bon.getPembayaran();
        if (bayar == null || !"MENUNGGU_VERIFIKASI".equalsIgnoreCase(bayar.getStatusVerifikasiPelunasan())) {
            throw new IllegalArgumentException("Tidak ada pelunasan yang menunggu verifikasi.");
        }
        bayar.setStatusVerifikasiPelunasan("TERVERIFIKASI");
        bayar.setStatusPembayaran("Lunas");
        bayar.setVerifikasiPelunasanOleh(username);
        bayar.setVerifikasiPelunasanAt(LocalDateTime.now());
        bayar.setAlasanTolakVerifikasi(null);
        bon.setPembayaran(bayar);
        bonRepo.save(bon);
        notifikasiService.deleteByReferensiId(bon.getId());
    }

    public void rejectPelunasan(Bon bon, String username, String alasan) {
        Pembayaran bayar = bon.getPembayaran();
        if (bayar == null || !"MENUNGGU_VERIFIKASI".equalsIgnoreCase(bayar.getStatusVerifikasiPelunasan())) {
            throw new IllegalArgumentException("Tidak ada pelunasan yang menunggu verifikasi.");
        }
        bayar.setStatusVerifikasiPelunasan("DITOLAK");
        bayar.setStatusPembayaran("Belum Lunas");
        bayar.setVerifikasiPelunasanOleh(username);
        bayar.setVerifikasiPelunasanAt(LocalDateTime.now());
        bayar.setAlasanTolakVerifikasi(alasan);
        bon.setPembayaran(bayar);
        bonRepo.save(bon);
    }

    public void updateSimpleBon(Bon bon, Integer jumlahKirim, Long hargaSatuan) {
        updateSimpleBon(bon, jumlahKirim, hargaSatuan, bon.getDiskon());
    }

    public void updateSimpleBon(Bon bon, Integer jumlahKirim, Long hargaSatuan, Long diskon) {
        long safeDiscount = sanitizeDiscount(diskon);
        long grossTotal = (long) jumlahKirim * hargaSatuan;
        bon.setJumlahKirim(jumlahKirim);
        bon.setHargaSatuan(hargaSatuan);
        bon.setDiskon(Math.min(safeDiscount, grossTotal));
        bon.setTotalHarga(Math.max(0L, grossTotal - bon.getDiskon()));
        bonRepo.save(bon);
        syncPerjalananTotals(bon.getPerjalananId());
    }

    public List<JenisHarga> getJenisHargaOptions() {
        return jenisHargaRepo.findAll();
    }

    public List<ItemPerjalanan> buildDraftItems(Bon bon, BonRevisionRequest req) {
        if (bon.getItems() == null || bon.getItems().isEmpty()) {
            throw new RuntimeException("Bon tidak memiliki rincian yang bisa direvisi");
        }
        if (req.getItems() == null || req.getItems().size() != bon.getItems().size()) {
            throw new RuntimeException("Jumlah rincian revisi tidak sesuai dengan data bon");
        }

        List<ItemPerjalanan> result = new ArrayList<>();
        for (int i = 0; i < bon.getItems().size(); i++) {
            ItemPerjalanan current = bon.getItems().get(i);
            BonRevisionDetailRequest draft = req.getItems().get(i);
            String jenisBarang = draft.getJenisBarang() != null ? draft.getJenisBarang().trim() : null;
            String ukuranBarang = draft.getUkuranBarang() != null ? draft.getUkuranBarang().trim() : null;
            String jenisHargaId = draft.getJenisHargaId() != null ? draft.getJenisHargaId().trim() : null;
            int jumlahKirim = draft.getJumlahKirim() != null ? draft.getJumlahKirim() : 0;
            long hargaSatuan = draft.getHargaSatuan() != null ? draft.getHargaSatuan() : 0L;

            if (jenisBarang == null || jenisBarang.isBlank()) {
                throw new RuntimeException("Jenis barang pada revisi wajib dipilih");
            }
            if (ukuranBarang == null || ukuranBarang.isBlank()) {
                throw new RuntimeException("Ukuran barang pada revisi wajib dipilih");
            }
            if (jenisHargaId == null || jenisHargaId.isBlank()) {
                throw new RuntimeException("Jenis harga pada revisi wajib dipilih");
            }
            if (jumlahKirim <= 0) {
                throw new RuntimeException("Jumlah kirim pada revisi harus lebih dari 0");
            }
            if (hargaSatuan <= 0) {
                throw new RuntimeException("Harga satuan pada revisi harus lebih dari 0");
            }

            ItemPerjalanan item = copyItem(current);
            item.setJenisBarang(jenisBarang);
            item.setJenisBarangNama(resolveJenisBarangName(jenisBarang));
            item.setUkuranBarang(ukuranBarang);
            item.setUkuranBarangNama(resolveUkuranBarangName(ukuranBarang));
            item.setJenisHargaId(jenisHargaId);
            item.setJenisHargaNama(resolveJenisHargaName(jenisHargaId, current.getJenisHargaNama()));
            item.setJumlahKirim(jumlahKirim);
            item.setHargaSatuan(hargaSatuan);
            item.setTotalHarga((long) jumlahKirim * hargaSatuan);
            result.add(item);
        }
        return result;
    }

    public long calculateGrossTotal(List<ItemPerjalanan> items) {
        long total = 0L;
        if (items == null) return total;
        for (ItemPerjalanan item : items) {
            total += item != null && item.getTotalHarga() != null ? item.getTotalHarga() : 0L;
        }
        return total;
    }

    public long sanitizeDiscount(Long discount) {
        return discount != null && discount > 0 ? discount : 0L;
    }

    public void validateDraftStock(Bon bon, List<ItemPerjalanan> draftItems) {
        Map<String, Integer> stokTersedia = stokMasukService.hitungStokTersediaPerKategori(null, bon.getId());
        Map<String, Integer> totalDraftPerKategori = new LinkedHashMap<>();

        for (ItemPerjalanan item : draftItems) {
            if (item == null) continue;
            String key = buildKategoriKey(item.getJenisBarang(), item.getUkuranBarang());
            totalDraftPerKategori.merge(key, item.getJumlahKirim() != null ? item.getJumlahKirim() : 0, Integer::sum);
        }

        for (Map.Entry<String, Integer> entry : totalDraftPerKategori.entrySet()) {
            int tersedia = Math.max(0, stokTersedia.getOrDefault(entry.getKey(), 0));
            if (entry.getValue() > tersedia) {
                throw new RuntimeException("Stok tersedia tidak cukup untuk revisi kategori " + formatKategori(entry.getKey())
                    + ". Diminta " + entry.getValue() + " unit, tersedia " + tersedia + " unit.");
            }
        }
    }

    public void validateDraftStock(Bon bon) {
        validateDraftStock(bon, bon.getDraftItems() != null ? bon.getDraftItems() : List.of());
    }

    public void applyDraftToBon(Bon bon) {
        List<ItemPerjalanan> draftItems = bon.getDraftItems() != null ? bon.getDraftItems() : List.of();
        bon.setItems(new ArrayList<>(draftItems));
        bon.setTotalUnit(bon.getDraftTotalUnit());
        bon.setTotalHarga(bon.getDraftTotalHarga());
        bon.setDiskon(bon.getDraftDiskon());
        bon.setKeterangan(bon.getDraftKeterangan());

        ItemPerjalanan firstDetail = draftItems.isEmpty() ? null : draftItems.get(0);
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

        bon.setDraftItems(new ArrayList<>());
        bon.setDraftKeterangan(null);
        bon.setDraftTotalUnit(null);
        bon.setDraftTotalHarga(null);
        bon.setDraftDiskon(null);
        bonRepo.save(bon);
        syncPerjalananTotals(bon.getPerjalananId());
    }

    public void appendRevisionLog(Bon bon,
                                  String aksi,
                                  String status,
                                  String catatan,
                                  String alasanPenolakan,
                                  List<ItemPerjalanan> itemsSebelum,
                                  List<ItemPerjalanan> itemsSesudah,
                                  Integer totalUnitSebelum,
                                  Integer totalUnitSesudah,
                                  Long totalHargaSebelum,
                                  Long totalHargaSesudah,
                                  Long diskonSebelum,
                                  Long diskonSesudah,
                                  String keteranganSebelum,
                                  String keteranganSesudah,
                                  String diprosesOleh,
                                  LocalDateTime diprosesAt) {
        if (bon.getRiwayatRevisi() == null) {
            bon.setRiwayatRevisi(new ArrayList<>());
        }
        BonRevisionLog log = new BonRevisionLog();
        log.setAksi(aksi);
        log.setStatus(status);
        log.setCatatan(catatan);
        log.setAlasanPenolakan(alasanPenolakan);
        log.setItemsSebelum(copyItems(itemsSebelum));
        log.setItemsSesudah(copyItems(itemsSesudah));
        log.setTotalUnitSebelum(totalUnitSebelum);
        log.setTotalUnitSesudah(totalUnitSesudah);
        log.setTotalHargaSebelum(totalHargaSebelum);
        log.setTotalHargaSesudah(totalHargaSesudah);
        log.setDiskonSebelum(diskonSebelum);
        log.setDiskonSesudah(diskonSesudah);
        log.setKeteranganSebelum(keteranganSebelum);
        log.setKeteranganSesudah(keteranganSesudah);
        log.setDiprosesOleh(diprosesOleh);
        log.setDiprosesAt(diprosesAt != null ? diprosesAt : LocalDateTime.now());
        bon.getRiwayatRevisi().add(0, log);
    }

    public void syncPerjalananTotals(String perjalananId) {
        if (perjalananId == null) return;
        perjalananRepo.findById(perjalananId).ifPresent(perjalanan -> {
            List<Bon> bons = bonRepo.findByPerjalananIdOrderByCreatedAtAsc(perjalananId);
            int totalBon = bons.size();
            int totalUnit = 0;
            long totalNilai = 0L;
            for (Bon item : bons) {
                totalUnit += item.getTotalUnit() != null ? item.getTotalUnit() : 0;
                totalNilai += item.getTotalHarga() != null ? item.getTotalHarga() : 0L;
            }
            perjalanan.setTotalBon(totalBon);
            perjalanan.setTotalUnit(totalUnit);
            perjalanan.setTotalNilai(totalNilai);
            perjalananRepo.save(perjalanan);
        });
    }

    public String savePaymentProof(MultipartFile file, String ref, LocalDate folderDate) {
        return uploadStorageService.save("bukti-bayar", ref, file, folderDate);
    }

    public String savePaymentPhysicalProof(MultipartFile file, String ref, LocalDate folderDate) {
        return uploadStorageService.save("bukti-bon-fisik", ref, file, folderDate);
    }

    public long getSisaPembayaran(Bon bon) {
        long totalBon = bon.getTotalHarga() != null ? bon.getTotalHarga() : 0L;
        long totalTerbayar = getTotalTerbayar(bon);
        return Math.max(0L, totalBon - totalTerbayar);
    }

    public long getTotalTerbayar(Bon bon) {
        if (bon.getPembayaran() == null || bon.getPembayaran().getNominalDibayar() == null) {
            return 0L;
        }
        if ("DITOLAK".equalsIgnoreCase(bon.getPembayaran().getStatusVerifikasiPelunasan())) {
            return 0L;
        }
        return bon.getPembayaran().getNominalDibayar();
    }

    public String resolveDisplayPaymentStatus(Bon bon) {
        return resolveDisplayPaymentStatus(bon, bon.getPembayaran());
    }

    public String resolveDisplayPaymentStatus(Bon bon, Pembayaran pembayaran) {
        if ("DIBATALKAN".equalsIgnoreCase(bon.getPerjalananStatus())) {
            return "DIBATALKAN";
        }
        if (pembayaran != null && "MENUNGGU_VERIFIKASI".equalsIgnoreCase(pembayaran.getStatusVerifikasiPelunasan())) {
            return "MENUNGGU VERIFIKASI PELUNASAN";
        }
        if (pembayaran != null
            && "Lunas".equalsIgnoreCase(pembayaran.getStatusPembayaran())
            && "TERVERIFIKASI".equalsIgnoreCase(pembayaran.getStatusVerifikasiPelunasan())) {
            return "LUNAS";
        }
        long totalBon = bon.getTotalHarga() != null ? bon.getTotalHarga() : 0L;
        long totalTerbayar = getTotalTerbayar(bon);
        if (totalTerbayar > 0L && totalTerbayar < totalBon) {
            return "SEBAGIAN DIBAYAR";
        }
        return "BELUM LUNAS";
    }

    private void validatePembayaranUpdate(Bon bon, PembayaranRequest req) {
        long totalBon = bon.getTotalHarga() != null ? bon.getTotalHarga() : 0L;
        long totalTerbayarSebelumnya = getTotalTerbayar(bon);
        long nominalUpdate = req.getNominalDibayar() != null ? req.getNominalDibayar() : 0L;
        long totalTerbayarBaru = totalTerbayarSebelumnya + nominalUpdate;

        if (nominalUpdate < 0) {
            throw new IllegalArgumentException("Nominal pembayaran tidak boleh kurang dari 0.");
        }
        if (nominalUpdate > 0 && req.getTanggalPembayaran() == null) {
            req.setTanggalPembayaran(LocalDate.now());
        }
        if (totalTerbayarBaru > totalBon) {
            throw new IllegalArgumentException("Total pembayaran melebihi nilai bon. Sisa tagihan saat ini Rp "
                + String.format("%,d", Math.max(0L, totalBon - totalTerbayarSebelumnya)) + ".");
        }
        if ("Lunas".equalsIgnoreCase(req.getStatusPembayaran()) && totalTerbayarBaru < totalBon) {
            throw new IllegalArgumentException("Status Lunas hanya bisa dipilih jika total pembayaran sudah sama dengan nilai bon.");
        }
        if ("Belum Lunas".equalsIgnoreCase(req.getStatusPembayaran()) && totalBon > 0 && totalTerbayarBaru >= totalBon) {
            throw new IllegalArgumentException("Status pembayaran harus Lunas karena total pembayaran sudah memenuhi nilai bon.");
        }
    }

    private void ensurePembayaranLogsInitialized(Pembayaran pembayaran) {
        if (pembayaran.getRiwayatNominal() == null) {
            pembayaran.setRiwayatNominal(new ArrayList<>());
        }
        if (pembayaran.getRiwayatStatus() == null) {
            pembayaran.setRiwayatStatus(new ArrayList<>());
        }
    }

    private boolean isDifferent(Object current, Object updated) {
        if (current == null) return updated != null;
        return !current.equals(updated);
    }

    public boolean isLunasVerified(Bon bon) {
        Pembayaran pembayaran = bon.getPembayaran();
        if (pembayaran == null) return false;
        return "Lunas".equalsIgnoreCase(pembayaran.getStatusPembayaran())
            && "TERVERIFIKASI".equalsIgnoreCase(pembayaran.getStatusVerifikasiPelunasan());
    }

    public boolean isWaitingPelunasanVerification(Bon bon) {
        Pembayaran pembayaran = bon.getPembayaran();
        return pembayaran != null
            && "MENUNGGU_VERIFIKASI".equalsIgnoreCase(pembayaran.getStatusVerifikasiPelunasan());
    }

    private String resolveStoredPaymentStatus(PembayaranRequest req, long totalBon, long totalTerbayarBaru) {
        if ("Lunas".equalsIgnoreCase(req.getStatusPembayaran()) && totalBon > 0L && totalTerbayarBaru >= totalBon) {
            return "Menunggu Verifikasi Pelunasan";
        }
        return "Belum Lunas";
    }

    private boolean isWaitingPelunasanVerificationStatus(String status) {
        return "Menunggu Verifikasi Pelunasan".equalsIgnoreCase(status);
    }

    /**
     * Satu-satunya sumber kategori pembayaran. Dipakai filter Tagihan Bon dan
     * ringkasan dashboard supaya angka di kedua menu selalu sama.
     */
    public String kategoriPembayaran(Bon bon) {
        if (bon == null) return "BELUM";
        if ("DIBATALKAN".equalsIgnoreCase(bon.getPerjalananStatus())) return "DIBATALKAN";
        if (isWaitingPelunasanVerification(bon)) return "MENUNGGU";
        if (isLunasVerified(bon)) return "LUNAS";
        long totalBon = bon.getTotalHarga() != null ? bon.getTotalHarga() : 0L;
        long totalTerbayar = getTotalTerbayar(bon);
        if (totalTerbayar > 0L && totalTerbayar < totalBon) return "SEBAGIAN";
        return "BELUM";
    }

    private boolean matchesPaymentStatus(Bon bon, String filterStatus) {
        if (filterStatus == null || filterStatus.isBlank()) return true;
        String kategori = kategoriPembayaran(bon);
        if ("DIBATALKAN".equalsIgnoreCase(filterStatus)) return "DIBATALKAN".equals(kategori);
        if ("MENUNGGU VERIFIKASI PELUNASAN".equalsIgnoreCase(filterStatus)) return "MENUNGGU".equals(kategori);
        if ("Lunas".equalsIgnoreCase(filterStatus)) return "LUNAS".equals(kategori);
        if ("Sebagian Dibayar".equalsIgnoreCase(filterStatus)) return "SEBAGIAN".equals(kategori);
        // "Belum Lunas" = superset (termasuk yang menunggu verifikasi), sama seperti card dashboard.
        if ("Belum Lunas".equalsIgnoreCase(filterStatus)) {
            return "BELUM".equals(kategori) || "MENUNGGU".equals(kategori);
        }

        Pembayaran bayar = bon.getPembayaran();
        return bayar != null && bayar.getStatusPembayaran() != null
            && filterStatus.equalsIgnoreCase(bayar.getStatusPembayaran());
    }

    private boolean matchesPaymentMethod(Bon bon, String metodePembayaran) {
        if (metodePembayaran == null || metodePembayaran.isBlank()) return true;
        Pembayaran bayar = bon.getPembayaran();
        return bayar != null && bayar.getMetodePembayaran() != null
            && metodePembayaran.equalsIgnoreCase(bayar.getMetodePembayaran());
    }

    private boolean matchesRevisionFilter(Bon bon, String filterRevisi) {
        if (filterRevisi == null || filterRevisi.isBlank()) return true;
        boolean pembayaranBelumDiset = bon.getPembayaran() == null
            || bon.getPembayaran().getMetodePembayaran() == null
            || bon.getPembayaran().getMetodePembayaran().isBlank();
        boolean bisaDirevisi = !"MENUNGGU_VERIFIKASI".equalsIgnoreCase(bon.getRevisiStatus())
            && ("DIVERIFIKASI".equalsIgnoreCase(bon.getPerjalananStatus())
            || ("SELESAI".equalsIgnoreCase(bon.getPerjalananStatus()) && pembayaranBelumDiset));
        return "BISA_DIREVISI".equalsIgnoreCase(filterRevisi) ? bisaDirevisi : true;
    }

    private boolean matchesDateRange(Bon bon, LocalDate tanggalDari, LocalDate tanggalSampai) {
        if (tanggalDari == null && tanggalSampai == null) return true;
        // Samakan dengan dashboard, customer care, dan laporan keuangan:
        // periode bon = tanggal berangkat (fallback tanggal dibuat).
        LocalDate tanggal = bon.getTanggalBerangkat() != null
            ? bon.getTanggalBerangkat()
            : (bon.getCreatedAt() != null ? bon.getCreatedAt().toLocalDate() : null);
        if (tanggal == null) return false;
        if (tanggalDari != null && tanggal.isBefore(tanggalDari)) return false;
        if (tanggalSampai != null && tanggal.isAfter(tanggalSampai)) return false;
        return true;
    }

    private ItemPerjalanan copyItem(ItemPerjalanan source) {
        ItemPerjalanan item = new ItemPerjalanan();
        item.setMitraId(source.getMitraId());
        item.setMitraNama(source.getMitraNama());
        item.setMitraKode(source.getMitraKode());
        item.setJenisBarang(source.getJenisBarang());
        item.setJenisBarangNama(source.getJenisBarangNama());
        item.setUkuranBarang(source.getUkuranBarang());
        item.setUkuranBarangNama(source.getUkuranBarangNama());
        item.setJenisHargaId(source.getJenisHargaId());
        item.setJenisHargaNama(resolveJenisHargaName(source.getJenisHargaId(), source.getJenisHargaNama()));
        item.setJumlahKirim(source.getJumlahKirim());
        item.setHargaSatuan(source.getHargaSatuan());
        item.setTotalHarga(source.getTotalHarga());
        item.setKeterangan(source.getKeterangan());
        return item;
    }

    private List<ItemPerjalanan> copyItems(List<ItemPerjalanan> source) {
        if (source == null) return new ArrayList<>();
        List<ItemPerjalanan> result = new ArrayList<>();
        for (ItemPerjalanan item : source) {
            if (item != null) {
                result.add(copyItem(item));
            }
        }
        return result;
    }

    private String resolveJenisHargaName(String jenisHargaId, String fallback) {
        if (jenisHargaId == null) return fallback;
        return jenisHargaRepo.findById(jenisHargaId)
            .map(item -> item.getNamaJenisHarga())
            .orElse(fallback);
    }

    private String resolveJenisBarangName(String jenisBarangId) {
        return JenisBarang.getAll().stream()
            .filter(item -> item.getId().equals(jenisBarangId))
            .map(JenisBarang::getNama)
            .findFirst()
            .orElse(jenisBarangId);
    }

    private String resolveUkuranBarangName(String ukuranBarangId) {
        return UkuranBarang.getAll().stream()
            .filter(item -> item.getId().equals(ukuranBarangId))
            .map(UkuranBarang::getNama)
            .findFirst()
            .orElse(ukuranBarangId);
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
}
