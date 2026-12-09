package com.accounting.template.model;

import org.springframework.data.annotation.*;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Notifikasi sistem - khususnya untuk jatuh tempo pembayaran.
 * Dibuat otomatis oleh CronJob setiap hari.
 */
@Document(collection = "notifikasi")
public class Notifikasi {

    private static final ZoneId JAKARTA_ZONE = ZoneId.of("Asia/Jakarta");
    private static final Locale ID_LOCALE = new Locale("id", "ID");
    private static final DateTimeFormatter TANGGAL_FORMAT =
        DateTimeFormatter.ofPattern("EEEE, dd MMMM yyyy", ID_LOCALE);

    @Id private String id;

    /** JATUH_TEMPO | INFO | WARNING */
    private String tipe;

    private String judul;
    private String pesan;

    /** ID referensi (noPerjalanan) */
    @Field("referensi_id")
    private String referensiId;
    @Field("referensi_no")
    private String referensiNo;

    /** Tanggal jatuh tempo yang dimaksud */
    @Field("tanggal_jatuh_tempo")
    private LocalDate tanggalJatuhTempo;

    /** Berapa hari lagi jatuh tempo */
    @Field("hari_lagi")
    private Integer hariLagi;

    /** false = belum dibaca, true = sudah dibaca */
    @Field("sudah_dibaca")
    private boolean sudahDibaca;

    @CreatedDate
    @Field("created_at")
    private LocalDateTime createdAt;

    public Notifikasi() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTipe() { return tipe; }
    public void setTipe(String tipe) { this.tipe = tipe; }
    public String getJudul() { return judul; }
    public void setJudul(String judul) { this.judul = judul; }
    public String getPesan() { return pesan; }
    public void setPesan(String pesan) { this.pesan = pesan; }
    public String getReferensiId() { return referensiId; }
    public void setReferensiId(String referensiId) { this.referensiId = referensiId; }
    public String getReferensiNo() { return referensiNo; }
    public void setReferensiNo(String referensiNo) { this.referensiNo = referensiNo; }
    public LocalDate getTanggalJatuhTempo() { return tanggalJatuhTempo; }
    public void setTanggalJatuhTempo(LocalDate tanggalJatuhTempo) { this.tanggalJatuhTempo = tanggalJatuhTempo; }
    public Integer getHariLagi() { return hariLagi; }
    public void setHariLagi(Integer hariLagi) { this.hariLagi = hariLagi; }
    public boolean isSudahDibaca() { return sudahDibaca; }
    public void setSudahDibaca(boolean sudahDibaca) { this.sudahDibaca = sudahDibaca; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public String getDisplayJudul() {
        if ("JATUH_TEMPO".equalsIgnoreCase(tipe)
            || "JATUH_TEMPO_HARI_INI".equalsIgnoreCase(tipe)
            || "JATUH_TEMPO_BESOK".equalsIgnoreCase(tipe)) {
            return "Bon Telah Jatuh Tempo";
        }
        return judul == null || judul.isBlank() ? "-" : judul;
    }

    public String getDisplayPesan() {
        if (tanggalJatuhTempo == null || referensiNo == null || referensiNo.isBlank()) {
            return pesan == null || pesan.isBlank() ? "-" : pesan;
        }

        if ("JATUH_TEMPO".equalsIgnoreCase(tipe)
            || "JATUH_TEMPO_HARI_INI".equalsIgnoreCase(tipe)
            || "JATUH_TEMPO_BESOK".equalsIgnoreCase(tipe)) {
            LocalDate today = LocalDate.now(JAKARTA_ZONE);
            long selisihHari = java.time.temporal.ChronoUnit.DAYS.between(today, tanggalJatuhTempo);

            String keteranganHari;
            if (selisihHari == 1) {
                keteranganHari = "besok";
            } else if (selisihHari == 0) {
                keteranganHari = "hari ini";
            } else if (selisihHari <= -1) {
                keteranganHari = "kemarin";
            } else {
                keteranganHari = "pada " + tanggalJatuhTempo.format(TANGGAL_FORMAT);
            }

            return "Bon telah jatuh tempo " + keteranganHari
                + " " + tanggalJatuhTempo.format(TANGGAL_FORMAT)
                + " (" + referensiNo + ").";
        }

        return pesan == null || pesan.isBlank() ? "-" : pesan;
    }

    public boolean isUrgentDue() {
        if (tanggalJatuhTempo == null) {
            return false;
        }
        LocalDate today = LocalDate.now(JAKARTA_ZONE);
        long selisihHari = java.time.temporal.ChronoUnit.DAYS.between(today, tanggalJatuhTempo);
        return selisihHari <= 0;
    }

    @Override
    public String toString() {
        return "Notifikasi{tipe='" + tipe + "', referensiNo='" + referensiNo + "', hariLagi=" + hariLagi + "}";
    }
}
