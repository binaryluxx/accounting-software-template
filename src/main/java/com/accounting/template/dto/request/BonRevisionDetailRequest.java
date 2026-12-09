package com.accounting.template.dto.request;

public class BonRevisionDetailRequest {

    private String jenisBarang;
    private String ukuranBarang;
    private String jenisHargaId;
    private Integer jumlahKirim;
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
