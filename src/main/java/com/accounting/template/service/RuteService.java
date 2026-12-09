package com.accounting.template.service;

import com.accounting.template.constant.RatingCustomerCare;
import com.accounting.template.model.Bon;
import com.accounting.template.model.CustomerCare;
import com.accounting.template.model.Perjalanan;
import com.accounting.template.repository.BonRepository;
import com.accounting.template.repository.CustomerCareRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Menyusun baris laporan Rute: 1 baris = 1 perjalanan, lengkap dengan
 * BBM/jarak dan rating customer care toko yang dikunjungi.
 */
@Service
public class RuteService {

    private static final Locale LOCALE_ID = Locale.forLanguageTag("id-ID");
    private static final DateTimeFormatter TANGGAL = DateTimeFormatter.ofPattern("dd/MM/yyyy", LOCALE_ID);

    @Autowired private BonRepository bonRepo;
    @Autowired private CustomerCareRepository customerCareRepo;

    public List<Map<String, Object>> buildRows(List<Perjalanan> data) {
        Map<String, CustomerCare> careTerakhirPerMitra = new LinkedHashMap<>();
        for (CustomerCare care : customerCareRepo.findAllByOrderByTanggalDescCreatedAtDesc()) {
            if (care.getMitraId() != null) {
                careTerakhirPerMitra.putIfAbsent(care.getMitraId(), care);
            }
        }

        List<Map<String, Object>> rows = new ArrayList<>();

        // Satu query untuk semua perjalanan di halaman (hindari N+1).
        List<String> perjalananIds = data.stream().map(Perjalanan::getId).toList();
        Map<String, List<Bon>> bonsPerPerjalanan = new LinkedHashMap<>();
        if (!perjalananIds.isEmpty()) {
            for (Bon bon : bonRepo.findByPerjalananIdInRingkas(perjalananIds)) {
                if (bon.getPerjalananId() != null) {
                    bonsPerPerjalanan.computeIfAbsent(bon.getPerjalananId(), k -> new ArrayList<>()).add(bon);
                }
            }
        }

        for (Perjalanan pj : data) {
            Map<String, Object> row = new LinkedHashMap<>();
            List<Bon> bons = bonsPerPerjalanan.getOrDefault(pj.getId(), List.of());
            Set<String> mitraIds = new LinkedHashSet<>();
            for (Bon bon : bons) {
                if (bon.getMitraId() != null && !bon.getMitraId().isBlank()) {
                    mitraIds.add(bon.getMitraId());
                }
            }

            int baik = 0, sedang = 0, buruk = 0, tidakAda = 0;
            for (String mitraId : mitraIds) {
                CustomerCare care = careTerakhirPerMitra.get(mitraId);
                if (care == null) {
                    tidakAda++;
                    continue;
                }
                switch (care.getRating() != null ? care.getRating() : "") {
                    case "BAIK" -> baik++;
                    case "SEDANG" -> sedang++;
                    case "BURUK" -> buruk++;
                    default -> tidakAda++;
                }
            }

            row.put("id", pj.getId());
            row.put("noPerjalanan", pj.getNoPerjalanan());
            row.put("tanggal", pj.getTanggalBerangkat() != null ? pj.getTanggalBerangkat().format(TANGGAL) : "-");
            row.put("hari", pj.getHariBerangkat());
            row.put("moda", pj.getModaTransportasi());
            row.put("status", pj.getStatus());
            row.put("jumlahToko", mitraIds.size());
            // Dari bon asli, bukan field total_* tersimpan yang bisa basi.
            row.put("jumlahBon", bons.size());
            row.put("totalNilai", bons.stream().mapToLong(bon -> bon.getTotalHarga() != null ? bon.getTotalHarga() : 0L).sum());
            row.put("bbmLiter", pj.getBbmLiter());
            row.put("biayaBbm", pj.getBbmBiaya());
            row.put("jarakAktualKm", pj.getJarakAktualKm());
            row.put("estimasiJarakKm", pj.getEstimasiJarakKm());
            row.put("konsumsiKmPerLiter", pj.getKonsumsiKmPerLiter());
            row.put("ratingBaik", baik);
            row.put("ratingSedang", sedang);
            row.put("ratingBuruk", buruk);
            row.put("ratingTidakAda", tidakAda);
            row.put("ratingRingkas", ringkasRating(baik, sedang, buruk, tidakAda));

            rows.add(row);
        }
        return rows;
    }

    public Map<String, Object> buildSummary(List<Map<String, Object>> rows) {
        Map<String, Object> summary = new LinkedHashMap<>();
        double totalKm = 0.0;
        double totalEstimasi = 0.0;
        double totalLiter = 0.0;
        long totalBiaya = 0L;
        long totalNilai = 0L;
        int totalToko = 0;
        int totalBon = 0;
        for (Map<String, Object> row : rows) {
            totalKm += angka(row.get("jarakAktualKm"));
            totalEstimasi += angka(row.get("estimasiJarakKm"));
            totalLiter += angka(row.get("bbmLiter"));
            totalBiaya += (long) angka(row.get("biayaBbm"));
            totalNilai += (long) angka(row.get("totalNilai"));
            totalToko += (int) angka(row.get("jumlahToko"));
            totalBon += (int) angka(row.get("jumlahBon"));
        }
        summary.put("totalPerjalanan", rows.size());
        summary.put("totalToko", totalToko);
        summary.put("totalBon", totalBon);
        summary.put("totalNilai", totalNilai);
        summary.put("totalKmAktual", bulat(totalKm));
        summary.put("totalEstimasiKm", bulat(totalEstimasi));
        summary.put("totalBbmLiter", bulat(totalLiter));
        summary.put("totalBiayaBbm", totalBiaya);
        summary.put("rataKonsumsi", totalLiter > 0 ? bulat(totalKm / totalLiter) : 0.0);
        return summary;
    }

    private String ringkasRating(int baik, int sedang, int buruk, int tidakAda) {
        List<String> bagian = new ArrayList<>();
        if (baik > 0) bagian.add(baik + " " + RatingCustomerCare.BAIK.getNama());
        if (sedang > 0) bagian.add(sedang + " " + RatingCustomerCare.SEDANG.getNama());
        if (buruk > 0) bagian.add(buruk + " " + RatingCustomerCare.BURUK.getNama());
        if (tidakAda > 0) bagian.add(tidakAda + " " + RatingCustomerCare.TIDAK_ADA.getNama());
        return bagian.isEmpty() ? "Belum ada masukan" : String.join(" · ", bagian);
    }

    private double angka(Object value) {
        if (value instanceof Number number) {
            return number.doubleValue();
        }
        return 0.0;
    }

    private double bulat(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
