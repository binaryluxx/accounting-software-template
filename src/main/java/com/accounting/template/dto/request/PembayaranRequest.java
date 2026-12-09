package com.accounting.template.dto.request;

import jakarta.validation.constraints.NotBlank;
import org.springframework.format.annotation.DateTimeFormat;
import java.time.LocalDate;

public class PembayaranRequest {

    @NotBlank(message = "Metode pembayaran wajib dipilih")
    private String metodePembayaran; // Cash | Transfer | Pending | Cancel

    @NotBlank(message = "Status pembayaran wajib dipilih")
    private String statusPembayaran; // Lunas | Belum Lunas

    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate tanggalJatuhTempo;

    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate tanggalPembayaran;

    private Long nominalDibayar;
    private String alasanTolakVerifikasi;
    private String catatan;

    public PembayaranRequest() {}

    public String getMetodePembayaran() { return metodePembayaran; }
    public void setMetodePembayaran(String metodePembayaran) { this.metodePembayaran = metodePembayaran; }
    public String getStatusPembayaran() { return statusPembayaran; }
    public void setStatusPembayaran(String statusPembayaran) { this.statusPembayaran = statusPembayaran; }
    public LocalDate getTanggalJatuhTempo() { return tanggalJatuhTempo; }
    public void setTanggalJatuhTempo(LocalDate tanggalJatuhTempo) { this.tanggalJatuhTempo = tanggalJatuhTempo; }
    public LocalDate getTanggalPembayaran() { return tanggalPembayaran; }
    public void setTanggalPembayaran(LocalDate tanggalPembayaran) { this.tanggalPembayaran = tanggalPembayaran; }
    public Long getNominalDibayar() { return nominalDibayar; }
    public void setNominalDibayar(Long nominalDibayar) { this.nominalDibayar = nominalDibayar; }
    public String getAlasanTolakVerifikasi() { return alasanTolakVerifikasi; }
    public void setAlasanTolakVerifikasi(String alasanTolakVerifikasi) { this.alasanTolakVerifikasi = alasanTolakVerifikasi; }
    public String getCatatan() { return catatan; }
    public void setCatatan(String catatan) { this.catatan = catatan; }

    @Override
    public String toString() {
        return "PembayaranRequest{metode='" + metodePembayaran + "', status='" + statusPembayaran + "'}";
    }
}
