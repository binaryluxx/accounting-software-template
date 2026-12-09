package com.accounting.template.dto.response;

import java.time.LocalDateTime;

public class TrackingKategoriEvent {

    private LocalDateTime waktu;
    private String tanggalLabel;
    private String waktuLabel;
    private String tipe;
    private String referensiUtama;
    private String referensiSekunder;
    private String pihak;
    private Integer jumlahMasuk;
    private Integer jumlahKeluar;
    private Integer totalSetelah;
    private String status;
    private String catatan;
    private String detailPerubahan;
    private String detailUrl;
    private String detailLabel;
    private String secondaryUrl;
    private String secondaryLabel;

    public LocalDateTime getWaktu() { return waktu; }
    public void setWaktu(LocalDateTime waktu) { this.waktu = waktu; }

    public String getTanggalLabel() { return tanggalLabel; }
    public void setTanggalLabel(String tanggalLabel) { this.tanggalLabel = tanggalLabel; }

    public String getWaktuLabel() { return waktuLabel; }
    public void setWaktuLabel(String waktuLabel) { this.waktuLabel = waktuLabel; }

    public String getTipe() { return tipe; }
    public void setTipe(String tipe) { this.tipe = tipe; }

    public String getReferensiUtama() { return referensiUtama; }
    public void setReferensiUtama(String referensiUtama) { this.referensiUtama = referensiUtama; }

    public String getReferensiSekunder() { return referensiSekunder; }
    public void setReferensiSekunder(String referensiSekunder) { this.referensiSekunder = referensiSekunder; }

    public String getPihak() { return pihak; }
    public void setPihak(String pihak) { this.pihak = pihak; }

    public Integer getJumlahMasuk() { return jumlahMasuk; }
    public void setJumlahMasuk(Integer jumlahMasuk) { this.jumlahMasuk = jumlahMasuk; }

    public Integer getJumlahKeluar() { return jumlahKeluar; }
    public void setJumlahKeluar(Integer jumlahKeluar) { this.jumlahKeluar = jumlahKeluar; }

    public Integer getTotalSetelah() { return totalSetelah; }
    public void setTotalSetelah(Integer totalSetelah) { this.totalSetelah = totalSetelah; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getCatatan() { return catatan; }
    public void setCatatan(String catatan) { this.catatan = catatan; }

    public String getDetailPerubahan() { return detailPerubahan; }
    public void setDetailPerubahan(String detailPerubahan) { this.detailPerubahan = detailPerubahan; }

    public String getDetailUrl() { return detailUrl; }
    public void setDetailUrl(String detailUrl) { this.detailUrl = detailUrl; }

    public String getDetailLabel() { return detailLabel; }
    public void setDetailLabel(String detailLabel) { this.detailLabel = detailLabel; }

    public String getSecondaryUrl() { return secondaryUrl; }
    public void setSecondaryUrl(String secondaryUrl) { this.secondaryUrl = secondaryUrl; }

    public String getSecondaryLabel() { return secondaryLabel; }
    public void setSecondaryLabel(String secondaryLabel) { this.secondaryLabel = secondaryLabel; }
}
