package com.accounting.template.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class ItemPerjalananRequest {

    @NotBlank(message = "Mitra wajib dipilih")
    private String mitraId;

    @NotNull(message = "Tanggal pemesanan wajib diisi")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate tanggalPemesanan;

    private Long diskon;

    private String keterangan;

    @Valid
    @NotEmpty(message = "Minimal 1 rincian barang harus ditambahkan")
    private List<DetailBonRequest> details = new ArrayList<>();

    public ItemPerjalananRequest() {}

    public String getMitraId() { return mitraId; }
    public void setMitraId(String mitraId) { this.mitraId = mitraId; }

    public LocalDate getTanggalPemesanan() { return tanggalPemesanan; }
    public void setTanggalPemesanan(LocalDate tanggalPemesanan) { this.tanggalPemesanan = tanggalPemesanan; }

    public Long getDiskon() { return diskon; }
    public void setDiskon(Long diskon) { this.diskon = diskon; }

    public String getKeterangan() { return keterangan; }
    public void setKeterangan(String keterangan) { this.keterangan = keterangan; }

    public List<DetailBonRequest> getDetails() { return details; }
    public void setDetails(List<DetailBonRequest> details) { this.details = details; }

    @Override
    public String toString() {
        return "ItemPerjalananRequest{mitraId='" + mitraId + "', details=" + (details != null ? details.size() : 0) + "}";
    }
}
