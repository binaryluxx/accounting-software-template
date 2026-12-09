package com.accounting.template.dto.request;

import jakarta.validation.constraints.*;

public class JenisHargaRequest {

    @NotBlank(message = "Kode tidak boleh kosong")
    @Size(max = 10, message = "Kode maksimal 10 karakter")
    private String kodeJenisHarga;

    @NotBlank(message = "Nama tidak boleh kosong")
    @Size(max = 100, message = "Nama maksimal 100 karakter")
    private String namaJenisHarga;

    public JenisHargaRequest() {}

    public String getKodeJenisHarga() { return kodeJenisHarga; }
    public void setKodeJenisHarga(String kodeJenisHarga) { this.kodeJenisHarga = kodeJenisHarga; }

    public String getNamaJenisHarga() { return namaJenisHarga; }
    public void setNamaJenisHarga(String namaJenisHarga) { this.namaJenisHarga = namaJenisHarga; }

    @Override
    public String toString() {
        return "JenisHargaRequest{kode='" + kodeJenisHarga + "', nama='" + namaJenisHarga + "'}";
    }
}
