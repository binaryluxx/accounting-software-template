package com.accounting.template.model;

import org.springframework.data.mongodb.core.mapping.Field;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class PembayaranNominalLog {

    @Field("nominal_bayar")
    private Long nominalBayar;

    @Field("total_terbayar")
    private Long totalTerbayar;

    @Field("sisa_tagihan")
    private Long sisaTagihan;

    @Field("tanggal_pembayaran")
    private LocalDate tanggalPembayaran;

    @Field("catatan")
    private String catatan;

    @Field("diupdate_oleh")
    private String diupdateOleh;

    @Field("diupdate_at")
    private LocalDateTime diupdateAt;

    public Long getNominalBayar() { return nominalBayar; }
    public void setNominalBayar(Long nominalBayar) { this.nominalBayar = nominalBayar; }

    public Long getTotalTerbayar() { return totalTerbayar; }
    public void setTotalTerbayar(Long totalTerbayar) { this.totalTerbayar = totalTerbayar; }

    public Long getSisaTagihan() { return sisaTagihan; }
    public void setSisaTagihan(Long sisaTagihan) { this.sisaTagihan = sisaTagihan; }

    public LocalDate getTanggalPembayaran() { return tanggalPembayaran; }
    public void setTanggalPembayaran(LocalDate tanggalPembayaran) { this.tanggalPembayaran = tanggalPembayaran; }

    public String getCatatan() { return catatan; }
    public void setCatatan(String catatan) { this.catatan = catatan; }

    public String getDiupdateOleh() { return diupdateOleh; }
    public void setDiupdateOleh(String diupdateOleh) { this.diupdateOleh = diupdateOleh; }

    public LocalDateTime getDiupdateAt() { return diupdateAt; }
    public void setDiupdateAt(LocalDateTime diupdateAt) { this.diupdateAt = diupdateAt; }
}
