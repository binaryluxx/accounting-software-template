package com.accounting.template.model;

import org.springframework.data.mongodb.core.mapping.Field;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class BonRevisionLog {

    private String aksi;
    private String status;
    private String catatan;
    @Field("alasan_penolakan")
    private String alasanPenolakan;
    @Field("total_unit_sebelum")
    private Integer totalUnitSebelum;
    @Field("total_unit_sesudah")
    private Integer totalUnitSesudah;
    @Field("total_harga_sebelum")
    private Long totalHargaSebelum;
    @Field("total_harga_sesudah")
    private Long totalHargaSesudah;
    @Field("diskon_sebelum")
    private Long diskonSebelum;
    @Field("diskon_sesudah")
    private Long diskonSesudah;
    @Field("keterangan_sebelum")
    private String keteranganSebelum;
    @Field("keterangan_sesudah")
    private String keteranganSesudah;
    @Field("items_sebelum")
    private List<ItemPerjalanan> itemsSebelum = new ArrayList<>();
    @Field("items_sesudah")
    private List<ItemPerjalanan> itemsSesudah = new ArrayList<>();
    @Field("diproses_oleh")
    private String diprosesOleh;
    @Field("diproses_at")
    private LocalDateTime diprosesAt;

    public String getAksi() { return aksi; }
    public void setAksi(String aksi) { this.aksi = aksi; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getCatatan() { return catatan; }
    public void setCatatan(String catatan) { this.catatan = catatan; }
    public String getAlasanPenolakan() { return alasanPenolakan; }
    public void setAlasanPenolakan(String alasanPenolakan) { this.alasanPenolakan = alasanPenolakan; }
    public Integer getTotalUnitSebelum() { return totalUnitSebelum; }
    public void setTotalUnitSebelum(Integer totalUnitSebelum) { this.totalUnitSebelum = totalUnitSebelum; }
    public Integer getTotalUnitSesudah() { return totalUnitSesudah; }
    public void setTotalUnitSesudah(Integer totalUnitSesudah) { this.totalUnitSesudah = totalUnitSesudah; }
    public Long getTotalHargaSebelum() { return totalHargaSebelum; }
    public void setTotalHargaSebelum(Long totalHargaSebelum) { this.totalHargaSebelum = totalHargaSebelum; }
    public Long getTotalHargaSesudah() { return totalHargaSesudah; }
    public void setTotalHargaSesudah(Long totalHargaSesudah) { this.totalHargaSesudah = totalHargaSesudah; }
    public Long getDiskonSebelum() { return diskonSebelum; }
    public void setDiskonSebelum(Long diskonSebelum) { this.diskonSebelum = diskonSebelum; }
    public Long getDiskonSesudah() { return diskonSesudah; }
    public void setDiskonSesudah(Long diskonSesudah) { this.diskonSesudah = diskonSesudah; }
    public String getKeteranganSebelum() { return keteranganSebelum; }
    public void setKeteranganSebelum(String keteranganSebelum) { this.keteranganSebelum = keteranganSebelum; }
    public String getKeteranganSesudah() { return keteranganSesudah; }
    public void setKeteranganSesudah(String keteranganSesudah) { this.keteranganSesudah = keteranganSesudah; }
    public List<ItemPerjalanan> getItemsSebelum() { return itemsSebelum; }
    public void setItemsSebelum(List<ItemPerjalanan> itemsSebelum) { this.itemsSebelum = itemsSebelum; }
    public List<ItemPerjalanan> getItemsSesudah() { return itemsSesudah; }
    public void setItemsSesudah(List<ItemPerjalanan> itemsSesudah) { this.itemsSesudah = itemsSesudah; }
    public String getDiprosesOleh() { return diprosesOleh; }
    public void setDiprosesOleh(String diprosesOleh) { this.diprosesOleh = diprosesOleh; }
    public LocalDateTime getDiprosesAt() { return diprosesAt; }
    public void setDiprosesAt(LocalDateTime diprosesAt) { this.diprosesAt = diprosesAt; }
}
