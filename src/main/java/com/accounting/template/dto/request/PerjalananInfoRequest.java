package com.accounting.template.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

public class PerjalananInfoRequest {

    @NotNull(message = "Tanggal pengantaran wajib diisi")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate tanggalBerangkat;

    @NotBlank(message = "Pengantaran via wajib dipilih")
    private String modaTransportasi;

    private String keterangan;
    private String dokumentasiPath;

    public LocalDate getTanggalBerangkat() {
        return tanggalBerangkat;
    }

    public void setTanggalBerangkat(LocalDate tanggalBerangkat) {
        this.tanggalBerangkat = tanggalBerangkat;
    }

    public String getModaTransportasi() {
        return modaTransportasi;
    }

    public void setModaTransportasi(String modaTransportasi) {
        this.modaTransportasi = modaTransportasi;
    }

    public String getKeterangan() {
        return keterangan;
    }

    public void setKeterangan(String keterangan) {
        this.keterangan = keterangan;
    }

    public String getDokumentasiPath() {
        return dokumentasiPath;
    }

    public void setDokumentasiPath(String dokumentasiPath) {
        this.dokumentasiPath = dokumentasiPath;
    }
}
