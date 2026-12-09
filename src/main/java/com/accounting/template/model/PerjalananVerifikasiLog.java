package com.accounting.template.model;

import org.springframework.data.mongodb.core.mapping.Field;

import java.time.LocalDateTime;

public class PerjalananVerifikasiLog {

    private String status;
    private String aksi;
    private String alasan;
    private String oleh;
    @Field("waktu")
    private LocalDateTime waktu;

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getAksi() { return aksi; }
    public void setAksi(String aksi) { this.aksi = aksi; }
    public String getAlasan() { return alasan; }
    public void setAlasan(String alasan) { this.alasan = alasan; }
    public String getOleh() { return oleh; }
    public void setOleh(String oleh) { this.oleh = oleh; }
    public LocalDateTime getWaktu() { return waktu; }
    public void setWaktu(LocalDateTime waktu) { this.waktu = waktu; }
}
