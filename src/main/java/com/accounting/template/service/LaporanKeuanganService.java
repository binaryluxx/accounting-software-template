package com.accounting.template.service;

import com.accounting.template.model.Bon;
import com.accounting.template.model.Pengguna;
import com.accounting.template.model.TransaksiKas;
import com.accounting.template.repository.BonRepository;
import com.accounting.template.repository.LogAktivitasRepository;
import com.accounting.template.repository.LoginLogRepository;
import com.accounting.template.repository.PenggunaRepository;
import com.accounting.template.repository.TransaksiKasRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Laporan keuangan: rekap per toko (Cash & Transfer) + monitoring semua akun
 * (Online/Last Online, log online terakhir, log input terakhir).
 */
@Service
public class LaporanKeuanganService {

    private static final Locale LOCALE_ID = Locale.forLanguageTag("id-ID");
    private static final DateTimeFormatter WAKTU = DateTimeFormatter.ofPattern("dd/MM/yy HH:mm", LOCALE_ID);
    private static final DateTimeFormatter TANGGAL = DateTimeFormatter.ofPattern("dd/MM/yyyy", LOCALE_ID);

    public static final String TIPE_MODAL = "MODAL";
    public static final String TIPE_KAS_MASUK = "KAS_MASUK";
    public static final String TIPE_KAS_KELUAR = "KAS_KELUAR";
    public static final String TIPE_PENDAPATAN = "PENDAPATAN";
    /** Pengurang pendapatan (pemutihan) — bukan beban; mengurangi total pendapatan periode. */
    public static final String TIPE_PEMUTIHAN = "PEMUTIHAN";
    public static final List<String> TIPE_OPTIONS = List.of(TIPE_PENDAPATAN, TIPE_KAS_MASUK, TIPE_KAS_KELUAR, TIPE_MODAL, TIPE_PEMUTIHAN);

    @Autowired private BonRepository bonRepo;
    @Autowired private BonService bonService;
    @Autowired private PenggunaRepository penggunaRepo;
    @Autowired private LoginLogRepository loginLogRepo;
    @Autowired private LogAktivitasRepository logAktivitasRepo;
    @Autowired private TransaksiKasRepository kasRepo;
    @Autowired private LogAktivitasService logService;
    @Autowired private RequestDataCache dataCache;

    public List<Map<String, Object>> buildTokoRows(LocalDate from, LocalDate to, String mitraIdFilter) {
        Map<String, Map<String, Object>> perMitra = new LinkedHashMap<>();

        for (Bon bon : dataCache.get("bon.findAllRingkas", () -> bonRepo.findAllRingkas())) {
            if ("DIBATALKAN".equalsIgnoreCase(bon.getPerjalananStatus())) {
                continue;
            }
            LocalDate basis = basisTanggal(bon);
            if (basis == null) {
                continue;
            }
            if (from != null && basis.isBefore(from)) continue;
            if (to != null && basis.isAfter(to)) continue;
            if (mitraIdFilter != null && !mitraIdFilter.isBlank() && !mitraIdFilter.equals(bon.getMitraId())) continue;

            String key = bon.getMitraId() != null ? bon.getMitraId() : "-";
            Map<String, Object> row = perMitra.computeIfAbsent(key, k -> {
                Map<String, Object> r = new LinkedHashMap<>();
                r.put("mitraId", bon.getMitraId());
                r.put("mitraKode", bon.getMitraKode() != null ? bon.getMitraKode() : "-");
                r.put("mitraNama", bon.getMitraNama() != null ? bon.getMitraNama() : "-");
                r.put("jumlahBon", 0);
                r.put("totalNilai", 0L);
                r.put("cash", 0L);
                r.put("transfer", 0L);
                r.put("lainnya", 0L);
                r.put("dibayar", 0L);
                return r;
            });

            long total = bon.getTotalHarga() != null ? bon.getTotalHarga() : 0L;
            long dibayar = bonService.getTotalTerbayar(bon);
            row.put("jumlahBon", ((Integer) row.get("jumlahBon")) + 1);
            row.put("totalNilai", ((Long) row.get("totalNilai")) + total);
            row.put("dibayar", ((Long) row.get("dibayar")) + dibayar);

            String metode = bon.getPembayaran() != null && bon.getPembayaran().getMetodePembayaran() != null
                ? bon.getPembayaran().getMetodePembayaran()
                : "";
            switch (metode) {
                case "Cash" -> row.put("cash", ((Long) row.get("cash")) + total);
                case "Transfer" -> row.put("transfer", ((Long) row.get("transfer")) + total);
                default -> row.put("lainnya", ((Long) row.get("lainnya")) + total);
            }
        }

        List<Map<String, Object>> rows = new ArrayList<>(perMitra.values());
        for (Map<String, Object> row : rows) {
            long total = (Long) row.get("totalNilai");
            long dibayar = (Long) row.get("dibayar");
            row.put("sisa", Math.max(0L, total - dibayar));
        }
        rows.sort(Comparator.comparing(row -> String.valueOf(row.get("mitraNama")).toLowerCase(LOCALE_ID)));
        return rows;
    }

    public Map<String, Object> buildSummary(List<Map<String, Object>> rows) {
        Map<String, Object> summary = new LinkedHashMap<>();
        long totalNilai = 0L, cash = 0L, transfer = 0L, lainnya = 0L, dibayar = 0L, sisa = 0L;
        long totalBon = 0L;
        for (Map<String, Object> row : rows) {
            totalNilai += (Long) row.get("totalNilai");
            cash += (Long) row.get("cash");
            transfer += (Long) row.get("transfer");
            lainnya += (Long) row.get("lainnya");
            dibayar += (Long) row.get("dibayar");
            sisa += (Long) row.get("sisa");
            totalBon += ((Integer) row.get("jumlahBon"));
        }
        summary.put("jumlahToko", rows.size());
        summary.put("jumlahBon", totalBon);
        summary.put("totalNilai", totalNilai);
        summary.put("cash", cash);
        summary.put("transfer", transfer);
        summary.put("lainnya", lainnya);
        summary.put("dibayar", dibayar);
        summary.put("sisa", sisa);
        return summary;
    }

    /** Monitoring akun: status online + log online & log input terakhir. */
    public List<Map<String, Object>> buildAkunRows() {
        List<Map<String, Object>> rows = new ArrayList<>();
        LocalDateTime batasOnline = LocalDateTime.now().minusMinutes(5);

        for (Pengguna pengguna : penggunaRepo.findAll()) {
            Map<String, Object> row = new LinkedHashMap<>();
            boolean online = pengguna.getLastSeenAt() != null && pengguna.getLastSeenAt().isAfter(batasOnline);
            row.put("id", pengguna.getId());
            row.put("nama", pengguna.getNamaLengkap() != null && !pengguna.getNamaLengkap().isBlank()
                ? pengguna.getNamaLengkap() : pengguna.getUsername());
            row.put("username", pengguna.getUsername());
            row.put("role", pengguna.getRole());
            row.put("status", pengguna.getStatus());
            row.put("online", online);
            row.put("onlineTerakhir", pengguna.getLastSeenAt() != null ? pengguna.getLastSeenAt().format(WAKTU) : "-");
            row.put("loginTerakhir", pengguna.getLastLoginAt() != null ? pengguna.getLastLoginAt().format(WAKTU) : "-");
            row.put("inputTerakhir", pengguna.getLastInputAt() != null ? pengguna.getLastInputAt().format(WAKTU) : "-");

            String loginLog = loginLogRepo.findTopByUsernameLoginOrderByCreatedAtDesc(pengguna.getUsername())
                .or(() -> loginLogRepo.findTopByUsernameOrderByCreatedAtDesc(pengguna.getNamaLengkap()))
                .map(log -> (log.getCreatedAt() != null ? log.getCreatedAt().format(WAKTU) : "-")
                    + " · " + (log.getEventType() != null ? log.getEventType() : "-")
                    + (log.getIpAddress() != null ? " · " + log.getIpAddress() : ""))
                .orElse("Belum ada log");
            row.put("logOnline", loginLog);

            String inputLog = logAktivitasRepo.findTopByUsernameLoginOrderByCreatedAtDesc(pengguna.getUsername())
                .or(() -> logAktivitasRepo.findTopByUsernameOrderByCreatedAtDesc(pengguna.getNamaLengkap()))
                .map(log -> (log.getCreatedAt() != null ? log.getCreatedAt().format(WAKTU) : "-")
                    + " · " + (log.getModul() != null ? log.getModul() : "-")
                    + " · " + (log.getAksi() != null ? log.getAksi() : "-"))
                .orElse("Belum ada input");
            row.put("logInput", inputLog);
            rows.add(row);
        }
        rows.sort(Comparator.comparing(row -> String.valueOf(row.get("nama")).toLowerCase(LOCALE_ID)));
        return rows;
    }

    // ================= Buku Kas (posting manual) =================

    public List<TransaksiKas> listKas(LocalDate from, LocalDate to, boolean includeModal) {
        List<TransaksiKas> rows = new ArrayList<>();
        for (TransaksiKas trx : dataCache.get("kas.findAllDesc", kasRepo::findAllByOrderByTanggalDescCreatedAtDesc)) {
            if (!includeModal && TIPE_MODAL.equalsIgnoreCase(trx.getTipe())) continue;
            if (trx.getTanggal() == null) continue;
            if (from != null && trx.getTanggal().isBefore(from)) continue;
            if (to != null && trx.getTanggal().isAfter(to)) continue;
            rows.add(trx);
        }
        return rows;
    }

    public Map<String, Object> buildKasSummary(LocalDate from, LocalDate to, boolean includeModal) {
        long modal = 0L, kasMasuk = 0L, kasKeluar = 0L, pendapatanManual = 0L, pemutihan = 0L;
        for (TransaksiKas trx : listKas(from, to, includeModal)) {
            long nominal = trx.getNominal() != null ? trx.getNominal() : 0L;
            String tipe = trx.getTipe() != null ? trx.getTipe().toUpperCase(Locale.ROOT) : "";
            switch (tipe) {
                case TIPE_MODAL -> modal += nominal;
                case TIPE_KAS_MASUK -> kasMasuk += nominal;
                case TIPE_KAS_KELUAR -> kasKeluar += nominal;
                case TIPE_PENDAPATAN -> pendapatanManual += nominal;
                case TIPE_PEMUTIHAN -> pemutihan += nominal;
                default -> { }
            }
        }
        long pendapatanBon = hitungPendapatanBon(from, to);
        long totalPendapatan = pendapatanBon + pendapatanManual + kasMasuk - pemutihan;
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("modal", modal);
        result.put("kasMasuk", kasMasuk);
        result.put("kasKeluar", kasKeluar);
        result.put("pendapatanManual", pendapatanManual);
        result.put("pendapatanBon", pendapatanBon);
        result.put("pemutihan", pemutihan);
        result.put("totalPendapatan", totalPendapatan);
        result.put("saldo", modal + totalPendapatan - kasKeluar);
        return result;
    }

    /** Pendapatan penjualan otomatis dari bon yang sudah lunas terverifikasi (basis kas). */
    public long hitungPendapatanBon(LocalDate from, LocalDate to) {
        long total = 0L;
        for (Bon bon : dataCache.get("bon.findAllRingkas", () -> bonRepo.findAllRingkas())) {
            if (!bonService.isLunasVerified(bon)) continue;
            LocalDate tanggal = tanggalPelunasan(bon);
            if (tanggal == null) continue;
            if (from != null && tanggal.isBefore(from)) continue;
            if (to != null && tanggal.isAfter(to)) continue;
            total += bon.getTotalHarga() != null ? bon.getTotalHarga() : 0L;
        }
        return total;
    }

    public Map<String, Object> buildLabaRugi(LocalDate from, LocalDate to, boolean includeModal) {
        Map<String, Long> bebanPerKategori = new LinkedHashMap<>();
        long totalBeban = 0L;
        long pendapatanManual = 0L;
        long kasMasuk = 0L;
        long pemutihan = 0L;
        for (TransaksiKas trx : listKas(from, to, includeModal)) {
            long nominal = trx.getNominal() != null ? trx.getNominal() : 0L;
            if (TIPE_KAS_KELUAR.equalsIgnoreCase(trx.getTipe())) {
                String kategori = trx.getKategori() != null && !trx.getKategori().isBlank()
                    ? trx.getKategori().trim() : "Lain-lain";
                bebanPerKategori.merge(kategori, nominal, Long::sum);
                totalBeban += nominal;
            } else if (TIPE_PENDAPATAN.equalsIgnoreCase(trx.getTipe())) {
                pendapatanManual += nominal;
            } else if (TIPE_KAS_MASUK.equalsIgnoreCase(trx.getTipe())) {
                kasMasuk += nominal;
            } else if (TIPE_PEMUTIHAN.equalsIgnoreCase(trx.getTipe())) {
                pemutihan += nominal;
            }
        }

        long pendapatanBon = hitungPendapatanBon(from, to);
        long totalPendapatan = pendapatanBon + pendapatanManual + kasMasuk - pemutihan;
        long labaBersih = totalPendapatan - totalBeban;

        List<Map<String, Object>> bebanRows = new ArrayList<>();
        bebanPerKategori.forEach((kategori, nominal) -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("kategori", kategori);
            row.put("nominal", nominal);
            bebanRows.add(row);
        });
        bebanRows.sort(Comparator.comparingLong((Map<String, Object> row) -> (Long) row.get("nominal")).reversed());

        double margin = totalPendapatan > 0 ? labaBersih * 100.0 / totalPendapatan : 0.0;
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("pendapatanBon", pendapatanBon);
        result.put("pendapatanManual", pendapatanManual);
        result.put("kasMasuk", kasMasuk);
        result.put("pemutihan", pemutihan);
        result.put("totalPendapatan", totalPendapatan);
        result.put("bebanRows", bebanRows);
        result.put("totalBeban", totalBeban);
        result.put("labaBersih", labaBersih);
        result.put("marginLabel", String.format(LOCALE_ID, "%.1f", margin));
        return result;
    }

    /** Grafik 12 bulan: uang masuk (modal + kas masuk + pendapatan) vs kas keluar + saldo kumulatif. */
    public List<Map<String, Object>> buildKasChart(int bulanCount) {
        YearMonth mulai = YearMonth.now().minusMonths(bulanCount - 1L);
        LocalDate batasAwal = mulai.atDay(1);

        Map<YearMonth, Long> pendapatanBonPerBulan = new HashMap<>();
        for (Bon bon : dataCache.get("bon.findAllRingkas", () -> bonRepo.findAllRingkas())) {
            if (!bonService.isLunasVerified(bon)) continue;
            LocalDate tanggal = tanggalPelunasan(bon);
            if (tanggal == null || tanggal.isBefore(batasAwal)) continue;
            pendapatanBonPerBulan.merge(YearMonth.from(tanggal), bon.getTotalHarga() != null ? bon.getTotalHarga() : 0L, Long::sum);
        }

        List<TransaksiKas> semuaKas = dataCache.get("kas.findAllDesc", kasRepo::findAllByOrderByTanggalDescCreatedAtDesc);
        List<Map<String, Object>> result = new ArrayList<>();
        long saldo = 0L;
        for (int i = 0; i < bulanCount; i++) {
            YearMonth periode = mulai.plusMonths(i);
            long masuk = pendapatanBonPerBulan.getOrDefault(periode, 0L);
            long keluar = 0L;
            for (TransaksiKas trx : semuaKas) {
                if (trx.getTanggal() == null || trx.getNominal() == null) continue;
                if (!periode.equals(YearMonth.from(trx.getTanggal()))) continue;
                if (TIPE_KAS_KELUAR.equalsIgnoreCase(trx.getTipe())
                    || TIPE_PEMUTIHAN.equalsIgnoreCase(trx.getTipe())) {
                    keluar += trx.getNominal();
                } else {
                    masuk += trx.getNominal();
                }
            }
            saldo += masuk - keluar;
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("label", periode.format(DateTimeFormatter.ofPattern("MMM yy", LOCALE_ID)));
            row.put("masuk", masuk);
            row.put("keluar", keluar);
            row.put("saldo", saldo);
            result.add(row);
        }
        return result;
    }

    public void saveKas(TransaksiKas trx, String username) {
        if (trx.getTanggal() == null) {
            throw new IllegalArgumentException("Tanggal transaksi wajib diisi.");
        }
        if (trx.getNominal() == null || trx.getNominal() <= 0) {
            throw new IllegalArgumentException("Nominal harus lebih dari 0.");
        }
        String tipe = trx.getTipe() != null ? trx.getTipe().toUpperCase(Locale.ROOT) : "";
        if (!TIPE_OPTIONS.contains(tipe)) {
            throw new IllegalArgumentException("Tipe transaksi tidak valid.");
        }
        trx.setTipe(tipe);
        if (trx.getKategori() != null) {
            trx.setKategori(trx.getKategori().trim());
        }
        if (trx.getKategori() == null || trx.getKategori().isBlank()) {
            trx.setKategori("Lain-lain");
        }
        trx.setDicatatOleh(username);
        kasRepo.save(trx);
        logService.catat("KEUANGAN", "TAMBAH",
            "Posting " + labelTipe(tipe) + " · " + trx.getKategori() + " · Rp "
                + String.format(LOCALE_ID, "%,d", trx.getNominal())
                + (trx.getKeterangan() != null && !trx.getKeterangan().isBlank() ? " — " + trx.getKeterangan() : ""),
            trx.getId());
    }

    public TransaksiKas findKas(String id) {
        return kasRepo.findById(id).orElseThrow(() -> new RuntimeException("Transaksi kas tidak ditemukan"));
    }

    public void deleteKas(String id) {
        TransaksiKas trx = findKas(id);
        kasRepo.deleteById(id);
        long nominal = trx.getNominal() != null ? trx.getNominal() : 0L;
        logService.catat("KEUANGAN", "HAPUS",
            "Hapus " + labelTipe(trx.getTipe()) + " · " + (trx.getKategori() != null ? trx.getKategori() : "-")
                + " · Rp " + String.format(LOCALE_ID, "%,d", nominal),
            id);
    }

    /** Pilihan akun (kategori) per tipe: default + semua kategori yang pernah dipakai. */
    public Map<String, List<String>> buildAkunOptions() {
        Map<String, List<String>> map = new LinkedHashMap<>();
        map.put(TIPE_KAS_MASUK, new ArrayList<>(List.of("Kas Masuk Lain", "Pinjaman", "Setoran Owner")));
        map.put(TIPE_KAS_KELUAR, new ArrayList<>(List.of("Operasional", "Gaji", "BBM", "Sewa", "Listrik & Air", "Perawatan", "Lain-lain")));
        map.put(TIPE_PENDAPATAN, new ArrayList<>(List.of("Penjualan Barang", "Pendapatan Lain")));
        map.put(TIPE_MODAL, new ArrayList<>(List.of("Modal Awal", "Tambah Modal")));
        map.put(TIPE_PEMUTIHAN, new ArrayList<>(List.of("Pemutihan")));
        for (TransaksiKas trx : dataCache.get("kas.findAll", kasRepo::findAll)) {
            if (trx.getKategori() == null || trx.getKategori().isBlank() || trx.getTipe() == null) continue;
            String tipe = trx.getTipe().toUpperCase(Locale.ROOT);
            List<String> daftar = map.get(tipe);
            if (daftar == null) continue;
            String nama = trx.getKategori().trim();
            if (!daftar.contains(nama)) {
                daftar.add(nama);
            }
        }
        return map;
    }

    private String labelTipe(String tipe) {
        return tipe == null ? "-" : tipe.replace('_', ' ');
    }

    private LocalDate tanggalPelunasan(Bon bon) {
        if (bon.getPembayaran() != null && bon.getPembayaran().getVerifikasiPelunasanAt() != null) {
            return bon.getPembayaran().getVerifikasiPelunasanAt().toLocalDate();
        }
        return bon.getTanggalBerangkat();
    }

    public String periodeLabel(LocalDate from, LocalDate to) {
        if (from == null || to == null) {
            return "-";
        }
        return from.format(TANGGAL) + " - " + to.format(TANGGAL);
    }

    private LocalDate basisTanggal(Bon bon) {
        if (bon.getTanggalBerangkat() != null) {
            return bon.getTanggalBerangkat();
        }
        return bon.getCreatedAt() != null ? bon.getCreatedAt().toLocalDate() : null;
    }
}
