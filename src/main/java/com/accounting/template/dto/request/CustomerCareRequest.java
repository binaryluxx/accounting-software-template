package com.accounting.template.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

public class CustomerCareRequest {

    @NotBlank(message = "Toko wajib dipilih")
    private String mitraId;

    @NotNull(message = "Tanggal wajib diisi")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate tanggal;

    @NotBlank(message = "Rating wajib dipilih")
    private String rating;

    @Size(max = 1000, message = "Catatan maksimal 1000 karakter")
    private String catatan;

    public CustomerCareRequest() {}

    public String getMitraId() { return mitraId; }
    public void setMitraId(String mitraId) { this.mitraId = mitraId; }

    public LocalDate getTanggal() { return tanggal; }
    public void setTanggal(LocalDate tanggal) { this.tanggal = tanggal; }

    public String getRating() { return rating; }
    public void setRating(String rating) { this.rating = rating; }

    public String getCatatan() { return catatan; }
    public void setCatatan(String catatan) { this.catatan = catatan; }
}
