package com.accounting.template.dto.request;

import jakarta.validation.constraints.*;

public class ItemStokMasukRequest {

    @NotBlank(message = "Jenis barang wajib dipilih")
    private String jenisBarang;

    @NotBlank(message = "Ukuran barang wajib dipilih")
    private String ukuranBarang;

    @NotNull(message = "Jumlah masuk wajib diisi")
    @Min(value = 0, message = "Jumlah masuk tidak boleh negatif")
    private Integer jumlahMasuk;

    @Min(value = 0, message = "Tidak boleh negatif")
    private Integer jumlahPecah = 0;

    @Min(value = 0, message = "Tidak boleh negatif")
    private Integer jumlahBusuk = 0;

    @Min(value = 0, message = "Tidak boleh negatif")
    private Integer jumlahRetak = 0;

    private String keterangan;

    public ItemStokMasukRequest() {}

    public String getJenisBarang() { return jenisBarang; }
    public void setJenisBarang(String jenisBarang) { this.jenisBarang = jenisBarang; }

    public String getUkuranBarang() { return ukuranBarang; }
    public void setUkuranBarang(String ukuranBarang) { this.ukuranBarang = ukuranBarang; }

    public Integer getJumlahMasuk() { return jumlahMasuk; }
    public void setJumlahMasuk(Integer jumlahMasuk) { this.jumlahMasuk = jumlahMasuk; }

    public Integer getJumlahPecah() { return jumlahPecah != null ? jumlahPecah : 0; }
    public void setJumlahPecah(Integer jumlahPecah) { this.jumlahPecah = jumlahPecah; }

    public Integer getJumlahBusuk() { return jumlahBusuk != null ? jumlahBusuk : 0; }
    public void setJumlahBusuk(Integer jumlahBusuk) { this.jumlahBusuk = jumlahBusuk; }

    public Integer getJumlahRetak() { return jumlahRetak != null ? jumlahRetak : 0; }
    public void setJumlahRetak(Integer jumlahRetak) { this.jumlahRetak = jumlahRetak; }

    public String getKeterangan() { return keterangan; }
    public void setKeterangan(String keterangan) { this.keterangan = keterangan; }

    @Override
    public String toString() {
        return "ItemStokMasukRequest{jenisBarang='" + jenisBarang + "', ukuranBarang='" + ukuranBarang + "', jumlahMasuk=" + jumlahMasuk + "}";
    }
}
