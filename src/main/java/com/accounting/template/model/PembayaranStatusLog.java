package com.accounting.template.model;

import org.springframework.data.mongodb.core.mapping.Field;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class PembayaranStatusLog {

    @Field("metode_pembayaran")
    private String metodePembayaran;

    @Field("status_pembayaran")
    private String statusPembayaran;

    @Field("tanggal_jatuh_tempo")
    private LocalDate tanggalJatuhTempo;

    @Field("catatan")
    private String catatan;

    @Field("diupdate_oleh")
    private String diupdateOleh;

    @Field("diupdate_at")
    private LocalDateTime diupdateAt;

    public String getMetodePembayaran() { return metodePembayaran; }
    public void setMetodePembayaran(String metodePembayaran) { this.metodePembayaran = metodePembayaran; }

    public String getStatusPembayaran() { return statusPembayaran; }
    public void setStatusPembayaran(String statusPembayaran) { this.statusPembayaran = statusPembayaran; }

    public LocalDate getTanggalJatuhTempo() { return tanggalJatuhTempo; }
    public void setTanggalJatuhTempo(LocalDate tanggalJatuhTempo) { this.tanggalJatuhTempo = tanggalJatuhTempo; }

    public String getCatatan() { return catatan; }
    public void setCatatan(String catatan) { this.catatan = catatan; }

    public String getDiupdateOleh() { return diupdateOleh; }
    public void setDiupdateOleh(String diupdateOleh) { this.diupdateOleh = diupdateOleh; }

    public LocalDateTime getDiupdateAt() { return diupdateAt; }
    public void setDiupdateAt(LocalDateTime diupdateAt) { this.diupdateAt = diupdateAt; }
}
