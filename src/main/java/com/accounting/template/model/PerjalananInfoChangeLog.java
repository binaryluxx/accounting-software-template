package com.accounting.template.model;

import org.springframework.data.mongodb.core.mapping.Field;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class PerjalananInfoChangeLog {

    private String aksi;
    private String status;
    private String catatan;
    @Field("alasan_penolakan")
    private String alasanPenolakan;
    private String oleh;
    private LocalDateTime waktu;

    @Field("moda_transportasi_sebelum")
    private String modaTransportasiSebelum;
    @Field("moda_transportasi_sesudah")
    private String modaTransportasiSesudah;
    @Field("tanggal_berangkat_sebelum")
    private LocalDate tanggalBerangkatSebelum;
    @Field("tanggal_berangkat_sesudah")
    private LocalDate tanggalBerangkatSesudah;
    @Field("hari_berangkat_sebelum")
    private String hariBerangkatSebelum;
    @Field("hari_berangkat_sesudah")
    private String hariBerangkatSesudah;
    @Field("keterangan_sebelum")
    private String keteranganSebelum;
    @Field("keterangan_sesudah")
    private String keteranganSesudah;
    @Field("dokumentasi_path_sebelum")
    private String dokumentasiPathSebelum;
    @Field("dokumentasi_path_sesudah")
    private String dokumentasiPathSesudah;

    public String getAksi() { return aksi; }
    public void setAksi(String aksi) { this.aksi = aksi; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getCatatan() { return catatan; }
    public void setCatatan(String catatan) { this.catatan = catatan; }
    public String getAlasanPenolakan() { return alasanPenolakan; }
    public void setAlasanPenolakan(String alasanPenolakan) { this.alasanPenolakan = alasanPenolakan; }
    public String getOleh() { return oleh; }
    public void setOleh(String oleh) { this.oleh = oleh; }
    public LocalDateTime getWaktu() { return waktu; }
    public void setWaktu(LocalDateTime waktu) { this.waktu = waktu; }
    public String getModaTransportasiSebelum() { return modaTransportasiSebelum; }
    public void setModaTransportasiSebelum(String modaTransportasiSebelum) { this.modaTransportasiSebelum = modaTransportasiSebelum; }
    public String getModaTransportasiSesudah() { return modaTransportasiSesudah; }
    public void setModaTransportasiSesudah(String modaTransportasiSesudah) { this.modaTransportasiSesudah = modaTransportasiSesudah; }
    public LocalDate getTanggalBerangkatSebelum() { return tanggalBerangkatSebelum; }
    public void setTanggalBerangkatSebelum(LocalDate tanggalBerangkatSebelum) { this.tanggalBerangkatSebelum = tanggalBerangkatSebelum; }
    public LocalDate getTanggalBerangkatSesudah() { return tanggalBerangkatSesudah; }
    public void setTanggalBerangkatSesudah(LocalDate tanggalBerangkatSesudah) { this.tanggalBerangkatSesudah = tanggalBerangkatSesudah; }
    public String getHariBerangkatSebelum() { return hariBerangkatSebelum; }
    public void setHariBerangkatSebelum(String hariBerangkatSebelum) { this.hariBerangkatSebelum = hariBerangkatSebelum; }
    public String getHariBerangkatSesudah() { return hariBerangkatSesudah; }
    public void setHariBerangkatSesudah(String hariBerangkatSesudah) { this.hariBerangkatSesudah = hariBerangkatSesudah; }
    public String getKeteranganSebelum() { return keteranganSebelum; }
    public void setKeteranganSebelum(String keteranganSebelum) { this.keteranganSebelum = keteranganSebelum; }
    public String getKeteranganSesudah() { return keteranganSesudah; }
    public void setKeteranganSesudah(String keteranganSesudah) { this.keteranganSesudah = keteranganSesudah; }
    public String getDokumentasiPathSebelum() { return dokumentasiPathSebelum; }
    public void setDokumentasiPathSebelum(String dokumentasiPathSebelum) { this.dokumentasiPathSebelum = dokumentasiPathSebelum; }
    public String getDokumentasiPathSesudah() { return dokumentasiPathSesudah; }
    public void setDokumentasiPathSesudah(String dokumentasiPathSesudah) { this.dokumentasiPathSesudah = dokumentasiPathSesudah; }
}
