package com.accounting.template.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class DetailBonRequest {

    @NotBlank(message = "Jenis barang wajib dipilih")
    private String jenisBarang;

    @NotBlank(message = "Ukuran barang wajib dipilih")
    private String ukuranBarang;

    @NotBlank(message = "Jenis harga wajib dipilih")
    private String jenisHargaId;

    @NotNull(message = "Jumlah kirim wajib diisi")
    @Min(value = 1, message = "Jumlah kirim minimal 1")
    private Integer jumlahKirim;

    @NotNull(message = "Harga satuan wajib diisi")
    @Min(value = 0, message = "Harga tidak boleh negatif")
    private Long hargaSatuan;

    public String getJenisBarang() { return jenisBarang; }
    public void setJenisBarang(String jenisBarang) { this.jenisBarang = jenisBarang; }

    public String getUkuranBarang() { return ukuranBarang; }
    public void setUkuranBarang(String ukuranBarang) { this.ukuranBarang = ukuranBarang; }

    public String getJenisHargaId() { return jenisHargaId; }
    public void setJenisHargaId(String jenisHargaId) { this.jenisHargaId = jenisHargaId; }

    public Integer getJumlahKirim() { return jumlahKirim; }
    public void setJumlahKirim(Integer jumlahKirim) { this.jumlahKirim = jumlahKirim; }

    public Long getHargaSatuan() { return hargaSatuan; }
    public void setHargaSatuan(Long hargaSatuan) { this.hargaSatuan = hargaSatuan; }
}
