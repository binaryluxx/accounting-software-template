package com.accounting.template.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class StokMasukRequest {

    @NotEmpty(message = "Minimal 1 item barang harus ditambahkan")
    @Valid
    private List<ItemStokMasukRequest> items = new ArrayList<>();

    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate tanggalMasuk;

    private String catatan;

    // fotoPath diset di service setelah upload
    private String fotoPath;

    public StokMasukRequest() {}

    public List<ItemStokMasukRequest> getItems() { return items; }
    public void setItems(List<ItemStokMasukRequest> items) { this.items = items; }

    public LocalDate getTanggalMasuk() { return tanggalMasuk; }
    public void setTanggalMasuk(LocalDate tanggalMasuk) { this.tanggalMasuk = tanggalMasuk; }

    public String getCatatan() { return catatan; }
    public void setCatatan(String catatan) { this.catatan = catatan; }

    public String getFotoPath() { return fotoPath; }
    public void setFotoPath(String fotoPath) { this.fotoPath = fotoPath; }

    @Override
    public String toString() {
        return "StokMasukRequest{items=" + (items != null ? items.size() : 0) + "}";
    }
}
