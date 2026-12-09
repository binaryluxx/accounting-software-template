package com.accounting.template.model;

import org.springframework.data.mongodb.core.mapping.Field;

public class ItemPerjalanan {

    @Field("mitra_id")
    private String mitraId;
    @Field("mitra_nama")
    private String mitraNama;
    @Field("mitra_kode")
    private String mitraKode;
    @Field("jenis_barang")
    private String jenisBarang;
    @Field("jenis_barang_nama")
    private String jenisBarangNama;
    @Field("ukuran_barang")
    private String ukuranBarang;
    @Field("ukuran_barang_nama")
    private String ukuranBarangNama;
    @Field("jenis_harga_id")
    private String jenisHargaId;
    @Field("jenis_harga_nama")
    private String jenisHargaNama;
    @Field("jumlah_kirim")
    private Integer jumlahKirim;
    @Field("harga_satuan")
    private Long hargaSatuan;
    @Field("total_harga")
    private Long totalHarga;
    private String keterangan;

    public ItemPerjalanan() {}

    public String getMitraId() { return mitraId; }
    public void setMitraId(String mitraId) { this.mitraId = mitraId; }

    public String getMitraNama() { return mitraNama; }
    public void setMitraNama(String mitraNama) { this.mitraNama = mitraNama; }

    public String getMitraKode() { return mitraKode; }
    public void setMitraKode(String mitraKode) { this.mitraKode = mitraKode; }

    public String getJenisBarang() { return jenisBarang; }
    public void setJenisBarang(String jenisBarang) { this.jenisBarang = jenisBarang; }

    public String getJenisBarangNama() { return jenisBarangNama; }
    public void setJenisBarangNama(String jenisBarangNama) { this.jenisBarangNama = jenisBarangNama; }

    public String getUkuranBarang() { return ukuranBarang; }
    public void setUkuranBarang(String ukuranBarang) { this.ukuranBarang = ukuranBarang; }

    public String getUkuranBarangNama() { return ukuranBarangNama; }
    public void setUkuranBarangNama(String ukuranBarangNama) { this.ukuranBarangNama = ukuranBarangNama; }

    public String getJenisHargaId() { return jenisHargaId; }
    public void setJenisHargaId(String jenisHargaId) { this.jenisHargaId = jenisHargaId; }

    public String getJenisHargaNama() { return jenisHargaNama; }
    public void setJenisHargaNama(String jenisHargaNama) { this.jenisHargaNama = jenisHargaNama; }

    public Integer getJumlahKirim() { return jumlahKirim; }
    public void setJumlahKirim(Integer jumlahKirim) { this.jumlahKirim = jumlahKirim; }

    public Long getHargaSatuan() { return hargaSatuan; }
    public void setHargaSatuan(Long hargaSatuan) { this.hargaSatuan = hargaSatuan; }

    public Long getTotalHarga() { return totalHarga; }
    public void setTotalHarga(Long totalHarga) { this.totalHarga = totalHarga; }

    public String getKeterangan() { return keterangan; }
    public void setKeterangan(String keterangan) { this.keterangan = keterangan; }

    @Override
    public String toString() {
        return "ItemPerjalanan{mitraNama='" + mitraNama + "', jenisBarang='" + jenisBarang + "', jumlahKirim=" + jumlahKirim + "}";
    }
}
