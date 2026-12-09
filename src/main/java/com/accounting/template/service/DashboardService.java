package com.accounting.template.service;

import org.springframework.beans.factory.annotation.Autowired;
import com.accounting.template.model.Bon;
import com.accounting.template.model.LogAktivitas;
import com.accounting.template.model.StokMasuk;
import com.accounting.template.model.Perjalanan;
import com.accounting.template.repository.BonRepository;
import com.accounting.template.repository.StokMasukRepository;
import com.accounting.template.repository.PerjalananRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class DashboardService {

    @Autowired
    private StokMasukRepository stokMasukRepo;
    @Autowired
    private PerjalananRepository perjalananRepo;
    @Autowired
    private BonRepository bonRepo;
    @Autowired
    private LogAktivitasService logService;
    @Autowired
    private ReminderService reminderService;
    @Autowired
    private BonService bonService;
    @Autowired
    private RequestDataCache dataCache;

    /** Summary cards */
    public Map<String, Object> getSummary(LocalDate from, LocalDate to) {
        List<StokMasuk> verified = stokMasukRepo.findVerifikasiByTanggalRange(from, to);

        int totalMasuk = verified.stream().mapToInt(s -> s.getTotalMasuk() != null ? s.getTotalMasuk() : 0).sum();
        int totalRusak = verified.stream().mapToInt(s -> s.getTotalRusak()  != null ? s.getTotalRusak()  : 0).sum();

        int totalKeluar = perjalananRepo.findSelesaiByTanggalRange(from, to).stream()
            .mapToInt(p -> p.getTotalUnit() != null ? p.getTotalUnit() : 0).sum();

        int stokAktif = Math.max(0, totalMasuk - totalRusak - totalKeluar);

        Map<String, Object> map = new LinkedHashMap<>();
        map.put("totalMasuk",  totalMasuk);
        map.put("totalKeluar", totalKeluar);
        map.put("totalRusak",  totalRusak);
        map.put("stokAktif",   stokAktif);
        return map;
    }

    public Map<String, Object> resolveSummaryFilter(String bulan, LocalDate tanggalDari, LocalDate tanggalSampai) {
        Map<String, Object> filter = new LinkedHashMap<>();
        DateTimeFormatter fullFmt = DateTimeFormatter.ofPattern("dd MMM yyyy", new Locale("id", "ID"));
        DateTimeFormatter monthFmt = DateTimeFormatter.ofPattern("MMMM yyyy", new Locale("id", "ID"));
        boolean hasRequestedBulan = bulan != null && !bulan.isBlank();
        boolean hasCustomRange = tanggalDari != null || tanggalSampai != null;

        LocalDate from;
        LocalDate to;
        String periodeLabel;

        if (hasCustomRange) {
            from = tanggalDari != null ? tanggalDari : tanggalSampai;
            to = tanggalSampai != null ? tanggalSampai : tanggalDari;
            if (from != null && to != null && from.isAfter(to)) {
                LocalDate tmp = from;
                from = to;
                to = tmp;
            }
            periodeLabel = from.equals(to)
                ? from.format(fullFmt)
                : from.format(fullFmt) + " - " + to.format(fullFmt);
        } else {
            YearMonth selectedMonth = (bulan != null && !bulan.isBlank())
                ? YearMonth.parse(bulan)
                : YearMonth.now();
            from = selectedMonth.atDay(1);
            to = selectedMonth.atEndOfMonth();
            bulan = selectedMonth.toString();
            periodeLabel = selectedMonth.format(monthFmt);
        }

        filter.put("from", from);
        filter.put("to", to);
        filter.put("bulan", bulan != null ? bulan : "");
        filter.put("tanggalDari", tanggalDari != null ? tanggalDari.toString() : "");
        filter.put("tanggalSampai", tanggalSampai != null ? tanggalSampai.toString() : "");
        filter.put("periodeLabel", periodeLabel);
        filter.put("isCustomRange", hasCustomRange);
        filter.put("isFilterActive", hasRequestedBulan || hasCustomRange);
        return filter;
    }

    /**
     * Data chart 7 hari terakhir.
     * Returns list of {tanggal, label, masuk, keluar}
     */
    public List<Map<String, Object>> getChart7Hari(LocalDate filterFrom, LocalDate filterTo) {
        LocalDate endDate = filterTo != null ? filterTo : LocalDate.now();
        LocalDate startDate = endDate.minusDays(6);

        if (filterFrom != null && startDate.isBefore(filterFrom)) {
            startDate = filterFrom;
        }

        List<StokMasuk> stokList = stokMasukRepo.findVerifikasiByTanggalRange(startDate, endDate);
        List<Perjalanan> pjList  = perjalananRepo.findSelesaiByTanggalRange(startDate, endDate);

        // Group by date
        Map<LocalDate, Integer> masukByDate = stokList.stream().collect(
            Collectors.groupingBy(StokMasuk::getTanggalMasuk,
                Collectors.summingInt(s -> s.getTotalMasuk() != null ? s.getTotalMasuk() : 0)));

        Map<LocalDate, Integer> keluarByDate = pjList.stream().collect(
            Collectors.groupingBy(Perjalanan::getTanggalBerangkat,
                Collectors.summingInt(p -> p.getTotalUnit() != null ? p.getTotalUnit() : 0)));

        DateTimeFormatter labelFmt = DateTimeFormatter.ofPattern("dd/MM");
        DateTimeFormatter dayFmt = DateTimeFormatter.ofPattern("EEE", new Locale("id", "ID"));
        List<Map<String, Object>> result = new ArrayList<>();
        LocalDate cursor = startDate;
        while (!cursor.isAfter(endDate)) {
            LocalDate date = cursor;
            Map<String, Object> day = new LinkedHashMap<>();
            day.put("tanggal", date.toString());
            day.put("label",   date.format(labelFmt));
            day.put("hari",    date.format(dayFmt));
            day.put("masuk",   masukByDate.getOrDefault(date, 0));
            day.put("keluar",  keluarByDate.getOrDefault(date, 0));
            result.add(day);
            cursor = cursor.plusDays(1);
        }
        return result;
    }

    /** 10 log terbaru untuk widget aktivitas */
    public List<LogAktivitas> getRecentLog() {
        return logService.findRecent10();
    }

    public Map<String, Object> getTodayReminderWidget() {
        return reminderService.getTodayReminderWidget();
    }

    public Map<String, Object> getPaymentSummary(LocalDate from, LocalDate to) {
        long countLunas = 0L;
        long countSebagian = 0L;
        long countBelumLunas = 0L;
        long countMenunggu = 0L;
        long nominalLunas = 0L;
        long nominalSebagian = 0L;
        long nominalBelumLunas = 0L;
        long totalNilaiBon = 0L;
        long totalSudahDibayar = 0L;
        long totalSisaTagihan = 0L;

        for (Bon bon : dataCache.get("bon.findAllRingkas", () -> bonRepo.findAllRingkas())) {
            if (!isBonInRange(bon, from, to)) {
                continue;
            }

            String kategori = bonService.kategoriPembayaran(bon);
            if ("DIBATALKAN".equals(kategori)) {
                continue;
            }

            long totalBon = safeLong(bon.getTotalHarga());
            long totalTerbayar = bonService.getTotalTerbayar(bon);
            long sisaTagihan = Math.max(0L, totalBon - totalTerbayar);

            totalNilaiBon += totalBon;
            totalSudahDibayar += totalTerbayar;
            totalSisaTagihan += sisaTagihan;

            if ("LUNAS".equals(kategori)) {
                countLunas++;
                nominalLunas += totalBon;
            } else if ("SEBAGIAN".equals(kategori)) {
                countSebagian++;
                nominalSebagian += totalBon;
            } else {
                // "Belum Lunas" sengaja mencakup MENUNGGU VERIFIKASI, sama seperti filter Tagihan Bon.
                countBelumLunas++;
                nominalBelumLunas += totalBon;
                if ("MENUNGGU".equals(kategori)) {
                    countMenunggu++;
                }
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("countLunas", countLunas);
        result.put("countSebagian", countSebagian);
        result.put("countBelumLunas", countBelumLunas);
        result.put("countMenunggu", countMenunggu);
        result.put("nominalLunas", nominalLunas);
        result.put("nominalSebagian", nominalSebagian);
        result.put("nominalBelumLunas", nominalBelumLunas);
        result.put("totalNilaiBon", totalNilaiBon);
        result.put("totalSudahDibayar", totalSudahDibayar);
        result.put("totalSisaTagihan", totalSisaTagihan);
        return result;
    }

    public Map<String, Object> getJatuhTempoTerdekatWidget() {
        LocalDate today = LocalDate.now();
        LocalDate startDate = today.minusDays(3);
        LocalDate endDate = today.plusDays(3);
        DateTimeFormatter dateFmt = DateTimeFormatter.ofPattern("dd MMM yyyy", new Locale("id", "ID"));

        List<Map<String, Object>> allItems = dataCache.get("bon.findAllRingkas", () -> bonRepo.findAllRingkas()).stream()
            .filter(bon -> {
                String kategori = bonService.kategoriPembayaran(bon);
                return "BELUM".equals(kategori) || "SEBAGIAN".equals(kategori);
            })
            .filter(bon -> bon.getPembayaran() != null && bon.getPembayaran().getTanggalJatuhTempo() != null)
            .sorted(Comparator
                .comparing((Bon bon) -> Math.abs(ChronoUnit.DAYS.between(today, bon.getPembayaran().getTanggalJatuhTempo())))
                .thenComparing((Bon bon) -> bon.getPembayaran().getTanggalJatuhTempo())
                .thenComparing(bon -> bon.getMitraNama() != null ? bon.getMitraNama() : ""))
            .map(bon -> {
                LocalDate jatuhTempo = bon.getPembayaran().getTanggalJatuhTempo();
                long daysLeft = ChronoUnit.DAYS.between(today, jatuhTempo);
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("id", bon.getId());
                item.put("noBon", bon.getNoBon());
                item.put("mitraNama", bon.getMitraNama());
                item.put("tanggalJatuhTempo", jatuhTempo);
                item.put("tanggalJatuhTempoLabel", jatuhTempo.format(dateFmt));
                item.put("countdownLabel", buildDueCountdownLabel(daysLeft));
                item.put("countdownClass", buildDueCountdownClass(daysLeft));
                item.put("countdownGroup", buildDueCountdownGroup(daysLeft));
                item.put("sisaTagihan", Math.max(0L, safeLong(bon.getTotalHarga()) - bonService.getTotalTerbayar(bon)));
                return item;
            })
            .limit(300)
            .collect(Collectors.toList());

        List<Map<String, Object>> withinRange = allItems.stream()
            .filter(item -> {
                LocalDate jatuhTempo = (LocalDate) item.get("tanggalJatuhTempo");
                return jatuhTempo != null && !jatuhTempo.isBefore(startDate) && !jatuhTempo.isAfter(endDate);
            })
            .collect(Collectors.toList());
        List<Map<String, Object>> items = withinRange.stream().limit(8).collect(Collectors.toList());

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("items", items);
        // Badge menghitung semua tagihan H-3..H+3, bukan cuma 8 yang tampil di card.
        result.put("totalItems", withinRange.size());
        result.put("modalItems", allItems);
        return result;
    }

    public Map<String, Object> getPerjalananPerluTindakan(LocalDate from, LocalDate to) {
        List<Perjalanan> source = dataCache.get("perjalanan.findAll", perjalananRepo::findAll).stream()
            .filter(item -> isPerjalananInRange(item, from, to))
            .collect(Collectors.toList());

        long pendingCount = source.stream().filter(item -> "PENDING".equalsIgnoreCase(item.getStatus())).count();
        long revisiCount = source.stream().filter(item -> "DIREVISI".equalsIgnoreCase(item.getStatus())).count();
        long prosesCount = source.stream().filter(item -> "DIVERIFIKASI".equalsIgnoreCase(item.getStatus())).count();

        List<Perjalanan> actionItems = source.stream()
            .filter(item -> "PENDING".equalsIgnoreCase(item.getStatus())
                || "DIREVISI".equalsIgnoreCase(item.getStatus())
                || "DIVERIFIKASI".equalsIgnoreCase(item.getStatus()))
            .sorted(Comparator
                .comparingInt((Perjalanan item) -> getPerjalananPriority(item.getStatus()))
                .thenComparing(Perjalanan::getTanggalBerangkat, Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(item -> item.getUpdatedAt() != null ? item.getUpdatedAt() : item.getCreatedAt(), Comparator.nullsLast(Comparator.reverseOrder())))
            .limit(8)
            .collect(Collectors.toList());
        enrichPerjalananTotals(actionItems);

        List<Map<String, Object>> items = actionItems.stream()
            .map(item -> {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("id", item.getId());
                row.put("noPerjalanan", item.getNoPerjalanan());
                row.put("moda", item.getModaTransportasi());
                row.put("tanggalBerangkat", item.getTanggalBerangkat());
                row.put("tanggalBerangkatLabel", item.getTanggalBerangkat() != null
                    ? item.getTanggalBerangkat().format(DateTimeFormatter.ofPattern("dd MMM yyyy", new Locale("id", "ID")))
                    : "-");
                row.put("status", item.getStatus());
                row.put("statusLabel", formatPerjalananActionLabel(item.getStatus()));
                row.put("statusClass", formatPerjalananActionClass(item.getStatus()));
                row.put("totalBon", item.getTotalBon() != null ? item.getTotalBon() : 0);
                row.put("totalNilai", safeLong(item.getTotalNilai()));
                return row;
            })
            .collect(Collectors.toList());

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("pendingCount", pendingCount);
        result.put("revisiCount", revisiCount);
        result.put("prosesCount", prosesCount);
        result.put("totalCount", pendingCount + revisiCount + prosesCount);
        result.put("items", items);
        return result;
    }

    private boolean isBonInRange(Bon bon, LocalDate from, LocalDate to) {
        LocalDate referenceDate = bon.getTanggalBerangkat() != null
            ? bon.getTanggalBerangkat()
            : (bon.getCreatedAt() != null ? bon.getCreatedAt().toLocalDate() : null);
        if (referenceDate == null) {
            return false;
        }
        return !(referenceDate.isBefore(from) || referenceDate.isAfter(to));
    }

    private boolean isPerjalananInRange(Perjalanan perjalanan, LocalDate from, LocalDate to) {
        LocalDate referenceDate = perjalanan.getTanggalBerangkat() != null
            ? perjalanan.getTanggalBerangkat()
            : (perjalanan.getCreatedAt() != null ? perjalanan.getCreatedAt().toLocalDate() : null);
        if (referenceDate == null) {
            return false;
        }
        return !(referenceDate.isBefore(from) || referenceDate.isAfter(to));
    }

    /** Hitung ulang total dari bon asli, jangan percaya field total_bon yang bisa basi. */
    private void enrichPerjalananTotals(List<Perjalanan> items) {
        List<String> ids = items.stream().map(Perjalanan::getId).filter(Objects::nonNull).toList();
        if (ids.isEmpty()) {
            return;
        }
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

    private long safeLong(Long value) {
        return value != null ? value : 0L;
    }

    private int getPerjalananPriority(String status) {
        if ("PENDING".equalsIgnoreCase(status)) return 1;
        if ("DIREVISI".equalsIgnoreCase(status)) return 2;
        if ("DIVERIFIKASI".equalsIgnoreCase(status)) return 3;
        return 99;
    }

    private String formatPerjalananActionLabel(String status) {
        if ("PENDING".equalsIgnoreCase(status)) return "Butuh Verifikasi";
        if ("DIREVISI".equalsIgnoreCase(status)) return "Butuh Review Revisi";
        if ("DIVERIFIKASI".equalsIgnoreCase(status)) return "Menunggu Selesai";
        return status != null ? status : "-";
    }

    private String formatPerjalananActionClass(String status) {
        if ("PENDING".equalsIgnoreCase(status)) return "bg-amber-50 text-amber-700";
        if ("DIREVISI".equalsIgnoreCase(status)) return "bg-orange-50 text-orange-700";
        if ("DIVERIFIKASI".equalsIgnoreCase(status)) return "bg-blue-50 text-blue-700";
        return "bg-slate-100 text-slate-600";
    }

    private String buildDueCountdownLabel(long daysLeft) {
        if (daysLeft == 0) return "Hari Ini";
        if (daysLeft > 0) return "H-" + daysLeft;
        return "H+" + Math.abs(daysLeft);
    }

    private String buildDueCountdownClass(long daysLeft) {
        if (daysLeft == 0) return "bg-red-50 text-red-700";
        if (daysLeft > 0) return "bg-amber-50 text-amber-700";
        return "bg-slate-100 text-slate-700";
    }

    private String buildDueCountdownGroup(long daysLeft) {
        if (daysLeft > 3) return "SEBELUM_H-3";
        if (daysLeft == 3) return "H-3";
        if (daysLeft == 2) return "H-2";
        if (daysLeft == 1) return "H-1";
        if (daysLeft == 0) return "Hari Ini";
        if (daysLeft == -1) return "H+1";
        if (daysLeft == -2) return "H+2";
        if (daysLeft == -3) return "H+3";
        return "LEWAT_H+3";
    }
}
