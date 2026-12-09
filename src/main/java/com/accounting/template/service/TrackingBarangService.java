package com.accounting.template.service;

import com.accounting.template.constant.JenisBarang;
import com.accounting.template.constant.UkuranBarang;
import com.accounting.template.dto.response.TrackingKategoriEvent;
import com.accounting.template.dto.response.TrackingKategoriSummary;
import com.accounting.template.model.Bon;
import com.accounting.template.model.ItemPerjalanan;
import com.accounting.template.model.ItemStokMasuk;
import com.accounting.template.model.Pembayaran;
import com.accounting.template.model.StokMasuk;
import com.accounting.template.model.StokMasukVerifikasiLog;
import com.accounting.template.repository.BonRepository;
import com.accounting.template.repository.StokMasukRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.HashSet;
import java.util.Set;
import java.util.TreeSet;

@Service
public class TrackingBarangService {

    @Autowired private StokMasukRepository stokMasukRepository;
    @Autowired private BonRepository bonRepository;

    private static final DateTimeFormatter DATE_LABEL = DateTimeFormatter.ofPattern("dd MMM yyyy", new Locale("id", "ID"));
    private static final DateTimeFormatter TIME_LABEL = DateTimeFormatter.ofPattern("HH:mm");

    public Map<String, Object> buildPageData(String jenisBarang,
                                             String ukuranBarang,
                                             LocalDate tanggalDari,
                                             LocalDate tanggalSampai) {
        Map<String, Object> data = new LinkedHashMap<>();

        List<TrackingKategoriSummary> summaryList = buildSummaryList(jenisBarang, ukuranBarang, tanggalDari, tanggalSampai);
        List<TrackingKategoriEvent> timeline = buildTimeline(jenisBarang, ukuranBarang, tanggalDari, tanggalSampai);

        int stokDasarSaatIni = 0;
        int stokTersediaSaatIni = 0;
        int totalMasukPeriode = 0;
        int totalKeluarPeriode = 0;
        int batchMasuk = 0;
        int bonKeluar = 0;
        int saldoAwalPeriode = 0;

        if (jenisBarang != null && !jenisBarang.isBlank() && ukuranBarang != null && !ukuranBarang.isBlank()) {
            TrackingKategoriSummary selected = summaryList.stream()
                .filter(item -> jenisBarang.equals(item.getJenisId()) && ukuranBarang.equals(item.getUkuranId()))
                .findFirst()
                .orElse(null);
            if (selected != null) {
                stokDasarSaatIni = safe(selected.getStokDasarSaatIni());
                stokTersediaSaatIni = safe(selected.getStokTersediaSaatIni());
                totalMasukPeriode = safe(selected.getTotalMasukPeriode());
                totalKeluarPeriode = safe(selected.getTotalKeluarPeriode());
                batchMasuk = safe(selected.getJumlahBatchMasuk());
                bonKeluar = safe(selected.getJumlahBonKeluar());
            }
            saldoAwalPeriode = hitungSaldoSebelumPeriode(jenisBarang, ukuranBarang, tanggalDari);
            data.put("selectedKategoriLabel", resolveJenisNama(jenisBarang) + " / " + resolveUkuranNama(ukuranBarang));
        } else {
            data.put("selectedKategoriLabel", null);
        }

        data.put("summaryList", summaryList);
        data.put("timeline", timeline);
        data.put("stokDasarSaatIni", stokDasarSaatIni);
        data.put("stokTersediaSaatIni", stokTersediaSaatIni);
        data.put("totalMasukPeriode", totalMasukPeriode);
        data.put("totalKeluarPeriode", totalKeluarPeriode);
        data.put("batchMasuk", batchMasuk);
        data.put("bonKeluar", bonKeluar);
        data.put("saldoAwalPeriode", saldoAwalPeriode);
        data.put("jenisBarang", jenisBarang);
        data.put("ukuranBarang", ukuranBarang);
        data.put("tanggalDari", tanggalDari);
        data.put("tanggalSampai", tanggalSampai);
        data.put("periodeLabel", buildPeriodeLabel(tanggalDari, tanggalSampai));
        return data;
    }

    public List<TrackingKategoriSummary> buildSummaryList(String jenisBarangFilter,
                                                          String ukuranBarangFilter,
                                                          LocalDate tanggalDari,
                                                          LocalDate tanggalSampai) {
        Map<String, TrackingKategoriSummary> summaryMap = initializeSummaryMap(jenisBarangFilter, ukuranBarangFilter);
        Map<String, Set<String>> countedBatchMap = new LinkedHashMap<>();

        for (StokMasuk stok : findVerifiedStocks()) {
            if (stok.getItems() == null) continue;
            for (ItemStokMasuk item : stok.getItems()) {
                if (!matchesKategoriFilter(item.getJenisBarang(), item.getUkuranBarang(), jenisBarangFilter, ukuranBarangFilter)) {
                    continue;
                }
                TrackingKategoriSummary summary = summaryMap.get(buildKategoriKey(item.getJenisBarang(), item.getUkuranBarang()));
                if (summary == null) continue;

                int jumlahBagus = safe(item.getJumlahBagus());
                summary.setStokDasarSaatIni(safe(summary.getStokDasarSaatIni()) + jumlahBagus);
                summary.setStokTersediaSaatIni(safe(summary.getStokTersediaSaatIni()) + jumlahBagus);

                if (isWithinRange(stok.getTanggalMasuk(), tanggalDari, tanggalSampai)) {
                    summary.setTotalMasukPeriode(safe(summary.getTotalMasukPeriode()) + jumlahBagus);
                    String kategoriKey = buildKategoriKey(item.getJenisBarang(), item.getUkuranBarang());
                    countedBatchMap.computeIfAbsent(kategoriKey, key -> new HashSet<>());
                    if (stok.getId() != null && countedBatchMap.get(kategoriKey).add(stok.getId())) {
                        summary.setJumlahBatchMasuk(safe(summary.getJumlahBatchMasuk()) + 1);
                    }
                }
            }
        }

        for (Bon bon : findActiveBons()) {
            if (bon.getItems() == null) continue;
            LocalDate tanggalKeluar = resolveBonTanggal(bon);
            Set<String> countedBonKeys = new TreeSet<>();
            for (ItemPerjalanan item : bon.getItems()) {
                if (!matchesKategoriFilter(item.getJenisBarang(), item.getUkuranBarang(), jenisBarangFilter, ukuranBarangFilter)) {
                    continue;
                }
                TrackingKategoriSummary summary = summaryMap.get(buildKategoriKey(item.getJenisBarang(), item.getUkuranBarang()));
                if (summary == null) continue;

                int jumlahKirim = safe(item.getJumlahKirim());
                summary.setStokTersediaSaatIni(safe(summary.getStokTersediaSaatIni()) - jumlahKirim);

                if (isWithinRange(tanggalKeluar, tanggalDari, tanggalSampai)) {
                    summary.setTotalKeluarPeriode(safe(summary.getTotalKeluarPeriode()) + jumlahKirim);
                    String countedKey = buildKategoriKey(item.getJenisBarang(), item.getUkuranBarang()) + "::" + bon.getId();
                    if (countedBonKeys.add(countedKey)) {
                        summary.setJumlahBonKeluar(safe(summary.getJumlahBonKeluar()) + 1);
                    }
                }
            }
        }

        return summaryMap.values().stream()
            .sorted(Comparator
                .comparing(TrackingKategoriSummary::getJenisNama, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(TrackingKategoriSummary::getUkuranNama, String.CASE_INSENSITIVE_ORDER))
            .toList();
    }

    public List<TrackingKategoriEvent> buildTimeline(String jenisBarang,
                                                     String ukuranBarang,
                                                     LocalDate tanggalDari,
                                                     LocalDate tanggalSampai) {
        if (jenisBarang == null || jenisBarang.isBlank() || ukuranBarang == null || ukuranBarang.isBlank()) {
            return List.of();
        }

        List<TrackingKategoriEvent> allEvents = new ArrayList<>();

        for (StokMasuk stok : findVerifiedStocks()) {
            if (stok.getItems() == null) continue;
            for (ItemStokMasuk item : stok.getItems()) {
                if (!jenisBarang.equals(item.getJenisBarang()) || !ukuranBarang.equals(item.getUkuranBarang())) {
                    continue;
                }
                int jumlahBagus = safe(item.getJumlahBagus());
                if (jumlahBagus <= 0) continue;

                LocalDateTime waktu = LocalDateTime.of(
                    stok.getTanggalMasuk() != null ? stok.getTanggalMasuk() : LocalDate.now(),
                    stok.getJamMasuk() != null ? stok.getJamMasuk() : LocalTime.MIDNIGHT
                );
                TrackingKategoriEvent event = new TrackingKategoriEvent();
                event.setWaktu(waktu);
                event.setTanggalLabel(formatDate(waktu.toLocalDate()));
                event.setWaktuLabel(formatTime(waktu.toLocalTime()));
                event.setTipe("MASUK");
                event.setReferensiUtama(stok.getNoBatch());
                event.setReferensiSekunder("Stok Masuk");
                event.setPihak(stok.getNamaPenerima());
                event.setJumlahMasuk(jumlahBagus);
                event.setJumlahKeluar(0);
                event.setStatus(stok.getStatus());
                event.setCatatan(item.getKeterangan() != null && !item.getKeterangan().isBlank() ? item.getKeterangan() : stok.getCatatan());
                event.setDetailUrl("/gudang/verifikasi/" + stok.getId());
                event.setDetailLabel("Detail Stok Masuk");
                allEvents.add(event);
            }
        }

        for (Bon bon : findActiveBons()) {
            if (bon.getItems() == null) continue;
            for (ItemPerjalanan item : bon.getItems()) {
                if (!jenisBarang.equals(item.getJenisBarang()) || !ukuranBarang.equals(item.getUkuranBarang())) {
                    continue;
                }
                int jumlahKirim = safe(item.getJumlahKirim());
                if (jumlahKirim <= 0) continue;

                LocalDateTime waktu = resolveBonWaktu(bon);
                TrackingKategoriEvent event = new TrackingKategoriEvent();
                event.setWaktu(waktu);
                event.setTanggalLabel(formatDate(waktu.toLocalDate()));
                event.setWaktuLabel(formatTime(waktu.toLocalTime()));
                event.setTipe("KELUAR");
                event.setReferensiUtama(bon.getNoBon());
                event.setReferensiSekunder(bon.getNoPerjalanan());
                event.setPihak(buildBonPihakLabel(bon));
                event.setJumlahMasuk(0);
                event.setJumlahKeluar(jumlahKirim);
                event.setStatus(resolveBonStatusLabel(bon));
                event.setCatatan(item.getKeterangan() != null && !item.getKeterangan().isBlank() ? item.getKeterangan() : bon.getKeterangan());
                event.setDetailUrl("/tagihan-bon/detail/" + bon.getId());
                event.setDetailLabel("Detail Bon");
                if (bon.getPerjalananId() != null && !bon.getPerjalananId().isBlank()) {
                    event.setSecondaryUrl("/perjalanan/detail/" + bon.getPerjalananId());
                    event.setSecondaryLabel("Detail Perjalanan");
                }
                allEvents.add(event);
            }
        }

        for (StokMasuk stok : stokMasukRepository.findAll(Sort.by(Sort.Direction.ASC, "createdAt"))) {
            if (stok.getRiwayatVerifikasi() == null) continue;
            for (StokMasukVerifikasiLog log : stok.getRiwayatVerifikasi()) {
                if (!isRevisionAction(log.getAksi())) continue;
                int jumlahSebelum = sumItemStokByKategori(log.getItemsSebelum(), jenisBarang, ukuranBarang);
                int jumlahSesudah = sumItemStokByKategori(log.getItemsSesudah(), jenisBarang, ukuranBarang);
                if (jumlahSebelum == 0 && jumlahSesudah == 0) continue;

                TrackingKategoriEvent event = new TrackingKategoriEvent();
                LocalDateTime waktu = log.getDiprosesAt() != null ? log.getDiprosesAt() : stok.getUpdatedAt();
                if (waktu == null) waktu = LocalDateTime.now();
                event.setWaktu(waktu);
                event.setTanggalLabel(formatDate(waktu.toLocalDate()));
                event.setWaktuLabel(formatTime(waktu.toLocalTime()));
                event.setTipe("REVISI MASUK");
                event.setReferensiUtama(stok.getNoBatch());
                event.setReferensiSekunder(humanizeStockRevisionAction(log.getAksi()));
                event.setPihak(log.getDiprosesOleh());
                event.setJumlahMasuk(0);
                event.setJumlahKeluar(0);
                event.setTotalSetelah(resolveRevisionAfterValue(log.getAksi(), jumlahSebelum, jumlahSesudah));
                event.setStatus(log.getStatus());
                event.setDetailPerubahan(buildPerubahanLabel(jumlahSebelum, jumlahSesudah, log.getAksi(), false));
                event.setCatatan(log.getPesan());
                event.setDetailUrl("/gudang/verifikasi/" + stok.getId());
                event.setDetailLabel("Detail Stok Masuk");
                allEvents.add(event);
            }
        }

        for (Bon bon : bonRepository.findAll(Sort.by(Sort.Direction.ASC, "createdAt"))) {
            if (bon.getRiwayatRevisi() == null) continue;
            for (var log : bon.getRiwayatRevisi()) {
                int jumlahSebelum = sumItemPerjalananByKategori(log.getItemsSebelum(), jenisBarang, ukuranBarang);
                int jumlahSesudah = sumItemPerjalananByKategori(log.getItemsSesudah(), jenisBarang, ukuranBarang);
                if (jumlahSebelum == 0 && jumlahSesudah == 0) continue;

                TrackingKategoriEvent event = new TrackingKategoriEvent();
                LocalDateTime waktu = log.getDiprosesAt() != null ? log.getDiprosesAt() : bon.getUpdatedAt();
                if (waktu == null) waktu = LocalDateTime.now();
                event.setWaktu(waktu);
                event.setTanggalLabel(formatDate(waktu.toLocalDate()));
                event.setWaktuLabel(formatTime(waktu.toLocalTime()));
                event.setTipe("REVISI KELUAR");
                event.setReferensiUtama(bon.getNoBon());
                event.setReferensiSekunder(humanizeBonRevisionAction(log.getAksi()));
                event.setPihak(log.getDiprosesOleh());
                event.setJumlahMasuk(0);
                event.setJumlahKeluar(0);
                event.setTotalSetelah(resolveRevisionAfterValue(log.getAksi(), jumlahSebelum, jumlahSesudah));
                event.setStatus(log.getStatus());
                event.setDetailPerubahan(buildPerubahanLabel(jumlahSebelum, jumlahSesudah, log.getAksi(), true));
                event.setCatatan(log.getCatatan() != null && !log.getCatatan().isBlank() ? log.getCatatan() : log.getAlasanPenolakan());
                event.setDetailUrl("/tagihan-bon/detail/" + bon.getId());
                event.setDetailLabel("Detail Bon");
                if (bon.getPerjalananId() != null && !bon.getPerjalananId().isBlank()) {
                    event.setSecondaryUrl("/perjalanan/detail/" + bon.getPerjalananId());
                    event.setSecondaryLabel("Detail Perjalanan");
                }
                allEvents.add(event);
            }
        }

        allEvents.sort(Comparator
            .comparing(TrackingKategoriEvent::getWaktu)
            .thenComparing(event -> "KELUAR".equals(event.getTipe()) ? 1 : 0));

        int saldo = 0;
        for (TrackingKategoriEvent event : allEvents) {
            if ("MASUK".equals(event.getTipe()) || "KELUAR".equals(event.getTipe())) {
                saldo += safe(event.getJumlahMasuk());
                saldo -= safe(event.getJumlahKeluar());
                event.setTotalSetelah(saldo);
            }
        }

        return allEvents.stream()
            .filter(event -> isWithinRange(event.getWaktu().toLocalDate(), tanggalDari, tanggalSampai))
            .sorted(Comparator.comparing(TrackingKategoriEvent::getWaktu).reversed())
            .toList();
    }

    private Map<String, TrackingKategoriSummary> initializeSummaryMap(String jenisBarangFilter, String ukuranBarangFilter) {
        Map<String, TrackingKategoriSummary> map = new LinkedHashMap<>();
        for (JenisBarang jenis : JenisBarang.getAll()) {
            if (jenisBarangFilter != null && !jenisBarangFilter.isBlank() && !jenis.getId().equals(jenisBarangFilter)) {
                continue;
            }
            for (UkuranBarang ukuran : UkuranBarang.getByJenis(jenis.getId())) {
                if (ukuranBarangFilter != null && !ukuranBarangFilter.isBlank() && !ukuran.getId().equals(ukuranBarangFilter)) {
                    continue;
                }
                TrackingKategoriSummary summary = new TrackingKategoriSummary();
                summary.setJenisId(jenis.getId());
                summary.setJenisNama(jenis.getNama());
                summary.setUkuranId(ukuran.getId());
                summary.setUkuranNama(ukuran.getNama());
                summary.setStokDasarSaatIni(0);
                summary.setStokTersediaSaatIni(0);
                summary.setTotalMasukPeriode(0);
                summary.setTotalKeluarPeriode(0);
                summary.setJumlahBatchMasuk(0);
                summary.setJumlahBonKeluar(0);
                map.put(buildKategoriKey(jenis.getId(), ukuran.getId()), summary);
            }
        }
        return map;
    }

    private int hitungSaldoSebelumPeriode(String jenisBarang, String ukuranBarang, LocalDate tanggalDari) {
        if (tanggalDari == null) {
            return 0;
        }
        int saldo = 0;

        for (StokMasuk stok : findVerifiedStocks()) {
            if (stok.getTanggalMasuk() == null || !stok.getTanggalMasuk().isBefore(tanggalDari) || stok.getItems() == null) continue;
            for (ItemStokMasuk item : stok.getItems()) {
                if (jenisBarang.equals(item.getJenisBarang()) && ukuranBarang.equals(item.getUkuranBarang())) {
                    saldo += safe(item.getJumlahBagus());
                }
            }
        }

        for (Bon bon : findActiveBons()) {
            LocalDate tanggalKeluar = resolveBonTanggal(bon);
            if (tanggalKeluar == null || !tanggalKeluar.isBefore(tanggalDari) || bon.getItems() == null) continue;
            for (ItemPerjalanan item : bon.getItems()) {
                if (jenisBarang.equals(item.getJenisBarang()) && ukuranBarang.equals(item.getUkuranBarang())) {
                    saldo -= safe(item.getJumlahKirim());
                }
            }
        }
        return saldo;
    }

    private List<StokMasuk> findVerifiedStocks() {
        return stokMasukRepository.findAll(Sort.by(Sort.Direction.ASC, "tanggalMasuk", "jamMasuk", "createdAt")).stream()
            .filter(stok -> "DIVERIFIKASI".equalsIgnoreCase(stok.getStatus()))
            .toList();
    }

    private List<Bon> findActiveBons() {
        return bonRepository.findAll(Sort.by(Sort.Direction.ASC, "tanggalBerangkat", "createdAt")).stream()
            .filter(this::isBonAktif)
            .toList();
    }

    private boolean isBonAktif(Bon bon) {
        if (bon == null) return false;
        String perjalananStatus = bon.getPerjalananStatus();
        return !"DITOLAK".equalsIgnoreCase(perjalananStatus) && !"DIBATALKAN".equalsIgnoreCase(perjalananStatus);
    }

    private boolean isRevisionAction(String aksi) {
        return "AJUKAN_REVISI".equalsIgnoreCase(aksi)
            || "EDIT_DRAFT_REVISI".equalsIgnoreCase(aksi)
            || "TERIMA".equalsIgnoreCase(aksi)
            || "TOLAK".equalsIgnoreCase(aksi)
            || "TERIMA_REVISI".equalsIgnoreCase(aksi)
            || "TOLAK_REVISI".equalsIgnoreCase(aksi);
    }

    private boolean matchesKategoriFilter(String jenisBarang,
                                          String ukuranBarang,
                                          String jenisBarangFilter,
                                          String ukuranBarangFilter) {
        if (jenisBarangFilter != null && !jenisBarangFilter.isBlank() && !jenisBarangFilter.equals(jenisBarang)) {
            return false;
        }
        return ukuranBarangFilter == null || ukuranBarangFilter.isBlank() || ukuranBarangFilter.equals(ukuranBarang);
    }

    private LocalDate resolveBonTanggal(Bon bon) {
        if (bon.getTanggalBerangkat() != null) return bon.getTanggalBerangkat();
        if (bon.getCreatedAt() != null) return bon.getCreatedAt().toLocalDate();
        if (bon.getDiverifikasiAt() != null) return bon.getDiverifikasiAt().toLocalDate();
        return null;
    }

    private LocalDateTime resolveBonWaktu(Bon bon) {
        if (bon.getCreatedAt() != null) return bon.getCreatedAt();
        if (bon.getDiverifikasiAt() != null) return bon.getDiverifikasiAt();
        if (bon.getTanggalBerangkat() != null) return LocalDateTime.of(bon.getTanggalBerangkat(), LocalTime.NOON);
        return LocalDateTime.now();
    }

    private String buildBonPihakLabel(Bon bon) {
        return bon.getMitraNama() != null ? bon.getMitraNama() : "-";
    }

    private String humanizeStockRevisionAction(String aksi) {
        if ("AJUKAN_REVISI".equalsIgnoreCase(aksi)) return "Ajukan Revisi";
        if ("EDIT_DRAFT_REVISI".equalsIgnoreCase(aksi)) return "Edit Draft Revisi";
        if ("TERIMA".equalsIgnoreCase(aksi)) return "Terima Revisi";
        if ("TOLAK".equalsIgnoreCase(aksi)) return "Tolak Revisi";
        return aksi != null ? aksi : "Revisi";
    }

    private String humanizeBonRevisionAction(String aksi) {
        if ("AJUKAN_REVISI".equalsIgnoreCase(aksi)) return "Ajukan Revisi";
        if ("EDIT_DRAFT_REVISI".equalsIgnoreCase(aksi)) return "Edit Draft Revisi";
        if ("TERIMA_REVISI".equalsIgnoreCase(aksi)) return "Terima Revisi";
        if ("TOLAK_REVISI".equalsIgnoreCase(aksi)) return "Tolak Revisi";
        return aksi != null ? aksi : "Revisi";
    }

    private String resolveBonStatusLabel(Bon bon) {
        Pembayaran pembayaran = bon.getPembayaran();
        if (pembayaran != null && "Lunas".equalsIgnoreCase(pembayaran.getStatusPembayaran())
            && "TERVERIFIKASI".equalsIgnoreCase(pembayaran.getStatusVerifikasiPelunasan())) {
            return "LUNAS";
        }
        if (pembayaran != null && "MENUNGGU_VERIFIKASI".equalsIgnoreCase(pembayaran.getStatusVerifikasiPelunasan())) {
            return "MENUNGGU VERIFIKASI PELUNASAN";
        }
        return bon.getPerjalananStatus() != null ? bon.getPerjalananStatus() : "AKTIF";
    }

    private int resolveRevisionAfterValue(String aksi, int jumlahSebelum, int jumlahSesudah) {
        if ("TOLAK".equalsIgnoreCase(aksi) || "TOLAK_REVISI".equalsIgnoreCase(aksi)) {
            return jumlahSebelum;
        }
        return jumlahSesudah;
    }

    private String buildPerubahanLabel(int jumlahSebelum, int jumlahSesudah, String aksi, boolean keluar) {
        String prefix = keluar ? "Keluar" : "Masuk";
        if ("TOLAK".equalsIgnoreCase(aksi) || "TOLAK_REVISI".equalsIgnoreCase(aksi)) {
            return prefix + " draft " + jumlahSesudah + " ditolak, tetap " + jumlahSebelum;
        }
        return prefix + " " + jumlahSebelum + " -> " + jumlahSesudah;
    }

    private int sumItemStokByKategori(List<ItemStokMasuk> items, String jenisBarang, String ukuranBarang) {
        if (items == null) return 0;
        int total = 0;
        for (ItemStokMasuk item : items) {
            if (item != null && jenisBarang.equals(item.getJenisBarang()) && ukuranBarang.equals(item.getUkuranBarang())) {
                total += safe(item.getJumlahBagus());
            }
        }
        return total;
    }

    private int sumItemPerjalananByKategori(List<ItemPerjalanan> items, String jenisBarang, String ukuranBarang) {
        if (items == null) return 0;
        int total = 0;
        for (ItemPerjalanan item : items) {
            if (item != null && jenisBarang.equals(item.getJenisBarang()) && ukuranBarang.equals(item.getUkuranBarang())) {
                total += safe(item.getJumlahKirim());
            }
        }
        return total;
    }

    private String resolveJenisNama(String jenisBarang) {
        return JenisBarang.getAll().stream()
            .filter(item -> item.getId().equals(jenisBarang))
            .map(JenisBarang::getNama)
            .findFirst()
            .orElse(jenisBarang);
    }

    private String resolveUkuranNama(String ukuranBarang) {
        return UkuranBarang.getAll().stream()
            .filter(item -> item.getId().equals(ukuranBarang))
            .map(UkuranBarang::getNama)
            .findFirst()
            .orElse(ukuranBarang);
    }

    private String buildPeriodeLabel(LocalDate tanggalDari, LocalDate tanggalSampai) {
        if (tanggalDari == null && tanggalSampai == null) {
            return "Semua periode";
        }
        if (tanggalDari != null && tanggalSampai != null) {
            return formatDate(tanggalDari) + " - " + formatDate(tanggalSampai);
        }
        LocalDate single = tanggalDari != null ? tanggalDari : tanggalSampai;
        return "Mulai " + formatDate(single);
    }

    private boolean isWithinRange(LocalDate target, LocalDate from, LocalDate to) {
        if (target == null) return false;
        if (from != null && target.isBefore(from)) return false;
        if (to != null && target.isAfter(to)) return false;
        return true;
    }

    private String buildKategoriKey(String jenisId, String ukuranId) {
        return (jenisId != null ? jenisId : "-") + "::" + (ukuranId != null ? ukuranId : "-");
    }

    private String formatDate(LocalDate date) {
        return date != null ? date.format(DATE_LABEL) : "-";
    }

    private String formatTime(LocalTime time) {
        return time != null ? time.format(TIME_LABEL) : "-";
    }

    private int safe(Integer value) {
        return value != null ? value : 0;
    }
}
