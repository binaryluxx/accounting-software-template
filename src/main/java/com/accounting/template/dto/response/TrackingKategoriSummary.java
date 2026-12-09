package com.accounting.template.dto.response;

public class TrackingKategoriSummary {

    private String jenisId;
    private String ukuranId;
    private String jenisNama;
    private String ukuranNama;
    private Integer stokDasarSaatIni;
    private Integer stokTersediaSaatIni;
    private Integer totalMasukPeriode;
    private Integer totalKeluarPeriode;
    private Integer jumlahBatchMasuk;
    private Integer jumlahBonKeluar;

    public String getJenisId() { return jenisId; }
    public void setJenisId(String jenisId) { this.jenisId = jenisId; }

    public String getUkuranId() { return ukuranId; }
    public void setUkuranId(String ukuranId) { this.ukuranId = ukuranId; }

    public String getJenisNama() { return jenisNama; }
    public void setJenisNama(String jenisNama) { this.jenisNama = jenisNama; }

    public String getUkuranNama() { return ukuranNama; }
    public void setUkuranNama(String ukuranNama) { this.ukuranNama = ukuranNama; }

    public Integer getStokDasarSaatIni() { return stokDasarSaatIni; }
    public void setStokDasarSaatIni(Integer stokDasarSaatIni) { this.stokDasarSaatIni = stokDasarSaatIni; }

    public Integer getStokTersediaSaatIni() { return stokTersediaSaatIni; }
    public void setStokTersediaSaatIni(Integer stokTersediaSaatIni) { this.stokTersediaSaatIni = stokTersediaSaatIni; }

    public Integer getTotalMasukPeriode() { return totalMasukPeriode; }
    public void setTotalMasukPeriode(Integer totalMasukPeriode) { this.totalMasukPeriode = totalMasukPeriode; }

    public Integer getTotalKeluarPeriode() { return totalKeluarPeriode; }
    public void setTotalKeluarPeriode(Integer totalKeluarPeriode) { this.totalKeluarPeriode = totalKeluarPeriode; }

    public Integer getJumlahBatchMasuk() { return jumlahBatchMasuk; }
    public void setJumlahBatchMasuk(Integer jumlahBatchMasuk) { this.jumlahBatchMasuk = jumlahBatchMasuk; }

    public Integer getJumlahBonKeluar() { return jumlahBonKeluar; }
    public void setJumlahBonKeluar(Integer jumlahBonKeluar) { this.jumlahBonKeluar = jumlahBonKeluar; }
}
