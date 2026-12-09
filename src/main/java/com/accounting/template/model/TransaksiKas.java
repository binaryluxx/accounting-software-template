package com.accounting.template.model;

import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Buku kas manual: modal, kas masuk, kas keluar, pendapatan lain.
 * Pendapatan penjualan dari bon lunas dihitung otomatis, tidak disimpan di sini.
 */
@Document(collection = "transaksi_kas")
public class TransaksiKas {

    @Id
    private String id;

    @Indexed
    private LocalDate tanggal;
    private String tipe;       // MODAL | KAS_MASUK | KAS_KELUAR | PENDAPATAN
    private String kategori;
    private Long nominal;
    private String metode;     // Cash | Transfer | Bank
    private String keterangan;

    @Field("dicatat_oleh")
    private String dicatatOleh;

    @CreatedDate
    @Field("created_at")
    private LocalDateTime createdAt;
    @LastModifiedDate
    @Field("updated_at")
    private LocalDateTime updatedAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public LocalDate getTanggal() { return tanggal; }
    public void setTanggal(LocalDate tanggal) { this.tanggal = tanggal; }

    public String getTipe() { return tipe; }
    public void setTipe(String tipe) { this.tipe = tipe; }

    public String getKategori() { return kategori; }
    public void setKategori(String kategori) { this.kategori = kategori; }

    public Long getNominal() { return nominal; }
    public void setNominal(Long nominal) { this.nominal = nominal; }

    public String getMetode() { return metode; }
    public void setMetode(String metode) { this.metode = metode; }

    public String getKeterangan() { return keterangan; }
    public void setKeterangan(String keterangan) { this.keterangan = keterangan; }

    public String getDicatatOleh() { return dicatatOleh; }
    public void setDicatatOleh(String dicatatOleh) { this.dicatatOleh = dicatatOleh; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
