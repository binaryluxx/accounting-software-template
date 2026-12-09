package com.accounting.template.service;

import com.accounting.template.model.Bon;
import com.accounting.template.model.Mitra;
import com.accounting.template.repository.BonRepository;
import com.accounting.template.repository.MitraRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Customer Care otomatis: klasifikasi kebiasaan belanja tiap mitra dari Tagihan Bon.
 * 1 pembelian = 1/24 bulan = 4,17%.
 */
@Service
public class CustomerCareService {

    public static final String TIDAK_ADA = "Tidak Ada";
    public static final String BURUK = "Buruk";
    public static final String RENTAN = "Rentan";
    public static final String BAGUS = "Bagus";
    public static final String LOYAL = "Loyal";
    public static final List<String> SEMUA_KLASIFIKASI = List.of(TIDAK_ADA, BURUK, RENTAN, BAGUS, LOYAL);

    /** Acuan 24 hari kirim per bulan (1 pembelian = 4,17%). */
    private static final int HARI_KIRIM_PER_BULAN = 24;
    private static final DateTimeFormatter TANGGAL = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final Locale LOCALE_ID = Locale.forLanguageTag("id-ID");

    @Autowired private BonRepository bonRepo;
    @Autowired private MitraRepository mitraRepo;
    @Autowired private RequestDataCache dataCache;

    public Page<Map<String, Object>> findAll(String keyword, String klasifikasi, YearMonth bulan, int page, int size) {
        List<Map<String, Object>> filtered = findAllForExport(keyword, klasifikasi, bulan);

        int total = filtered.size();
        int from = Math.min(page * size, total);
        int to = Math.min(from + size, total);
        return new PageImpl<>(filtered.subList(from, to), PageRequest.of(page, size), total);
    }

    /** Semua baris (tanpa paginasi) sesuai filter — dipakai export Excel. */
    public List<Map<String, Object>> findAllForExport(String keyword, String klasifikasi, YearMonth bulan) {
        String kw = keyword == null ? "" : keyword.toLowerCase(LOCALE_ID).trim();
        return buildRows(bulan).stream()
            .filter(row -> klasifikasi == null || klasifikasi.isBlank() || klasifikasi.equals(row.get("klasifikasi")))
            .filter(row -> kw.isBlank()
                || String.valueOf(row.get("mitraNama")).toLowerCase(LOCALE_ID).contains(kw)
                || String.valueOf(row.get("mitraKode")).toLowerCase(LOCALE_ID).contains(kw))
            .toList();
    }

    public Map<String, Long> getSummary(YearMonth bulan) {
        Map<String, Long> summary = new LinkedHashMap<>();
        for (String klasifikasi : SEMUA_KLASIFIKASI) {
            summary.put(klasifikasi, 0L);
        }
        for (Map<String, Object> row : buildRows(bulan)) {
            summary.merge(String.valueOf(row.get("klasifikasi")), 1L, Long::sum);
        }
        long total = summary.values().stream().mapToLong(Long::longValue).sum();
        summary.put("TOTAL", total);
        return summary;
    }

    /** Semua mitra (termasuk 0 pembelian) + jumlah bon pada bulan terpilih. */
    private List<Map<String, Object>> buildRows(YearMonth bulan) {
        YearMonth periode = bulan != null ? bulan : YearMonth.now();
        LocalDate from = periode.atDay(1);
        LocalDate to = periode.atEndOfMonth();

        Map<String, Integer> jumlah = new HashMap<>();
        Map<String, Long> nilai = new HashMap<>();
        Map<String, LocalDate> terakhir = new HashMap<>();
        Map<String, String> namaBon = new HashMap<>();
        Map<String, String> kodeBon = new HashMap<>();

        // ponytail: scan semua bon di memori; ganti query agregasi Mongo kalau data sudah puluhan ribu.
        for (Bon bon : dataCache.get("bon.findAllRingkas", () -> bonRepo.findAllRingkas())) {
            if ("DIBATALKAN".equalsIgnoreCase(bon.getPerjalananStatus())) continue;
            LocalDate tanggal = bon.getTanggalBerangkat() != null
                ? bon.getTanggalBerangkat()
                : (bon.getCreatedAt() != null ? bon.getCreatedAt().toLocalDate() : null);
            if (tanggal == null || tanggal.isBefore(from) || tanggal.isAfter(to)) continue;

            String key = bon.getMitraId() != null ? bon.getMitraId() : "-";
            jumlah.merge(key, 1, Integer::sum);
            nilai.merge(key, bon.getTotalHarga() != null ? bon.getTotalHarga() : 0L, Long::sum);
            terakhir.merge(key, tanggal, (a, b) -> b.isAfter(a) ? b : a);
            namaBon.putIfAbsent(key, bon.getMitraNama());
            kodeBon.putIfAbsent(key, bon.getMitraKode());
        }

        List<Map<String, Object>> rows = new ArrayList<>();
        Set<String> idTerdaftar = new HashSet<>();
        for (Mitra mitra : dataCache.get("mitra.findAll", mitraRepo::findAll)) {
            idTerdaftar.add(mitra.getId());
            rows.add(buildRow(mitra.getId(), mitra.getKodeToko(), mitra.getNamaToko(), mitra.getTelepon(), mitra.getLinkMaps(),
                jumlah.getOrDefault(mitra.getId(), 0), nilai.getOrDefault(mitra.getId(), 0L), terakhir.get(mitra.getId())));
        }
        for (String key : jumlah.keySet()) {
            if (!idTerdaftar.contains(key)) {
                rows.add(buildRow(key, kodeBon.get(key), namaBon.get(key), null, null,
                    jumlah.get(key), nilai.getOrDefault(key, 0L), terakhir.get(key)));
            }
        }

        rows.sort(Comparator
            .comparingInt((Map<String, Object> row) -> -(Integer) row.get("jumlahPembelian"))
            .thenComparing(row -> String.valueOf(row.get("mitraNama")).toLowerCase(LOCALE_ID)));
        return rows;
    }

    private Map<String, Object> buildRow(String mitraId, String kode, String nama, String telepon, String linkMaps,
                                         int jumlah, long nilai, LocalDate terakhir) {
        Map<String, Object> row = new LinkedHashMap<>();
        double persen = jumlah * 100.0 / HARI_KIRIM_PER_BULAN;
        row.put("mitraId", mitraId);
        row.put("mitraKode", kode != null ? kode : "-");
        row.put("mitraNama", nama != null ? nama : "-");
        row.put("telepon", telepon);
        row.put("linkMaps", linkMaps);
        row.put("jumlahPembelian", jumlah);
        row.put("persenLabel", String.format(LOCALE_ID, "%.2f", persen));
        row.put("klasifikasi", klasifikasi(jumlah));
        row.put("totalNilai", nilai);
        row.put("terakhirBeliLabel", terakhir != null ? terakhir.format(TANGGAL) : "-");
        return row;
    }

    private String klasifikasi(int jumlah) {
        if (jumlah <= 0) return TIDAK_ADA;
        if (jumlah <= 7) return BURUK;
        if (jumlah <= 14) return RENTAN;
        if (jumlah <= 19) return BAGUS;
        return LOYAL;
    }
}
