package com.accounting.template.model;

import org.springframework.data.mongodb.core.mapping.Field;

public class ItemStokMasuk {

    @Field("jenis_barang")
    private String jenisBarang;
    @Field("jenis_barang_nama")
    private String jenisBarangNama;
    @Field("ukuran_barang")
    private String ukuranBarang;
    @Field("ukuran_barang_nama")
    private String ukuranBarangNama;
    @Field("jumlah_masuk")
    private Integer jumlahMasuk;
    @Field("jumlah_pecah")
    private Integer jumlahPecah;
    @Field("jumlah_busuk")
    private Integer jumlahBusuk;
    @Field("jumlah_retak")
    private Integer jumlahRetak;
    @Field("jumlah_bagus")
    private Integer jumlahBagus;  // auto: masuk - pecah - busuk - retak
    private String keterangan;

    public ItemStokMasuk() {}

    public String getJenisBarang() { return jenisBarang; }
    public void setJenisBarang(String jenisBarang) { this.jenisBarang = jenisBarang; }

    public String getJenisBarangNama() { return jenisBarangNama; }
    public void setJenisBarangNama(String jenisBarangNama) { this.jenisBarangNama = jenisBarangNama; }

    public String getUkuranBarang() { return ukuranBarang; }
    public void setUkuranBarang(String ukuranBarang) { this.ukuranBarang = ukuranBarang; }

    public String getUkuranBarangNama() { return ukuranBarangNama; }
    public void setUkuranBarangNama(String ukuranBarangNama) { this.ukuranBarangNama = ukuranBarangNama; }

    public Integer getJumlahMasuk() { return jumlahMasuk; }
    public void setJumlahMasuk(Integer jumlahMasuk) { this.jumlahMasuk = jumlahMasuk; }

    public Integer getJumlahPecah() { return jumlahPecah; }
    public void setJumlahPecah(Integer jumlahPecah) { this.jumlahPecah = jumlahPecah; }

    public Integer getJumlahBusuk() { return jumlahBusuk; }
    public void setJumlahBusuk(Integer jumlahBusuk) { this.jumlahBusuk = jumlahBusuk; }

    public Integer getJumlahRetak() { return jumlahRetak; }
    public void setJumlahRetak(Integer jumlahRetak) { this.jumlahRetak = jumlahRetak; }

    public Integer getJumlahBagus() { return jumlahBagus; }
    public void setJumlahBagus(Integer jumlahBagus) { this.jumlahBagus = jumlahBagus; }

    public String getKeterangan() { return keterangan; }
    public void setKeterangan(String keterangan) { this.keterangan = keterangan; }

    @Override
    public String toString() {
        return "ItemStokMasuk{jenisBarang='" + jenisBarang + "', ukuranBarang='" + ukuranBarang +
               "', jumlahMasuk=" + jumlahMasuk + ", jumlahBagus=" + jumlahBagus + "}";
    }
}
