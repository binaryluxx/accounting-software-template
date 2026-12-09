package com.accounting.template.model;

import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Document(collection = "bon")
@CompoundIndex(name = "pembayaran_status_idx", def = "{'pembayaran.status_pembayaran': 1, 'pembayaran.status_verifikasi_pelunasan': 1}")
public class Bon {

    @Id
    private String id;

    @Indexed
    @Field("perjalanan_id")
    private String perjalananId;
    @Indexed(unique = true)
    @Field("no_bon")
    private String noBon;
    @Field("no_perjalanan")
    private String noPerjalanan;
    @Field("tanggal_berangkat")
    private LocalDate tanggalBerangkat;
    @Field("moda_transportasi")
    private String modaTransportasi;
    @Field("dokumentasi_path")
    private String dokumentasiPath;
    @Field("perjalanan_status")
    private String perjalananStatus;
    @Field("diverifikasi_oleh")
    private String diverifikasiOleh;
    @Field("diverifikasi_at")
    private LocalDateTime diverifikasiAt;

    @Indexed
    @Field("mitra_id")
    private String mitraId;
    @Field("mitra_nama")
    private String mitraNama;
    @Field("mitra_kode")
    private String mitraKode;
    @Field("tanggal_pemesanan")
    private LocalDate tanggalPemesanan;
    @Field("hari_pemesanan")
    private String hariPemesanan;
    @Field("editable_dari_perjalanan")
    private Boolean editableDariPerjalanan;
    private List<ItemPerjalanan> items = new ArrayList<>();
    @Field("total_unit")
    private Integer totalUnit;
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
    @Field("diskon")
    private Long diskon;
    @Field("total_harga")
    private Long totalHarga;
    private String keterangan;
    @Field("revisi_status")
    private String revisiStatus;
    @Field("draft_items")
    private List<ItemPerjalanan> draftItems = new ArrayList<>();
    @Field("draft_total_unit")
    private Integer draftTotalUnit;
    @Field("draft_total_harga")
    private Long draftTotalHarga;
    @Field("draft_diskon")
    private Long draftDiskon;
    @Field("draft_keterangan")
    private String draftKeterangan;
    @Field("revisi_diajukan_oleh")
    private String revisiDiajukanOleh;
    @Field("revisi_diajukan_at")
    private LocalDateTime revisiDiajukanAt;
    @Field("revisi_diverifikasi_oleh")
    private String revisiDiverifikasiOleh;
    @Field("revisi_diverifikasi_at")
    private LocalDateTime revisiDiverifikasiAt;
    @Field("alasan_penolakan_revisi")
    private String alasanPenolakanRevisi;
    @Field("riwayat_revisi")
    private List<BonRevisionLog> riwayatRevisi = new ArrayList<>();

    private Pembayaran pembayaran;

    @CreatedDate
    @Field("created_at")
    private LocalDateTime createdAt;
    @LastModifiedDate
    @Field("updated_at")
    private LocalDateTime updatedAt;
    @CreatedBy
    @Field("created_by")
    private String createdBy;
    @LastModifiedBy
    @Field("last_modified_by")
    private String lastModifiedBy;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getPerjalananId() { return perjalananId; }
    public void setPerjalananId(String perjalananId) { this.perjalananId = perjalananId; }
    public String getNoBon() { return noBon; }
    public void setNoBon(String noBon) { this.noBon = noBon; }
    public String getNoPerjalanan() { return noPerjalanan; }
    public void setNoPerjalanan(String noPerjalanan) { this.noPerjalanan = noPerjalanan; }
    public LocalDate getTanggalBerangkat() { return tanggalBerangkat; }
    public void setTanggalBerangkat(LocalDate tanggalBerangkat) { this.tanggalBerangkat = tanggalBerangkat; }
    public String getModaTransportasi() { return modaTransportasi; }
    public void setModaTransportasi(String modaTransportasi) { this.modaTransportasi = modaTransportasi; }
    public String getDokumentasiPath() { return dokumentasiPath; }
    public void setDokumentasiPath(String dokumentasiPath) { this.dokumentasiPath = dokumentasiPath; }
    public String getPerjalananStatus() { return perjalananStatus; }
    public void setPerjalananStatus(String perjalananStatus) { this.perjalananStatus = perjalananStatus; }
    public String getDiverifikasiOleh() { return diverifikasiOleh; }
    public void setDiverifikasiOleh(String diverifikasiOleh) { this.diverifikasiOleh = diverifikasiOleh; }
    public LocalDateTime getDiverifikasiAt() { return diverifikasiAt; }
    public void setDiverifikasiAt(LocalDateTime diverifikasiAt) { this.diverifikasiAt = diverifikasiAt; }
    public String getMitraId() { return mitraId; }
    public void setMitraId(String mitraId) { this.mitraId = mitraId; }
    public String getMitraNama() { return mitraNama; }
    public void setMitraNama(String mitraNama) { this.mitraNama = mitraNama; }
    public String getMitraKode() { return mitraKode; }
    public void setMitraKode(String mitraKode) { this.mitraKode = mitraKode; }
    public LocalDate getTanggalPemesanan() { return tanggalPemesanan; }
    public void setTanggalPemesanan(LocalDate tanggalPemesanan) { this.tanggalPemesanan = tanggalPemesanan; }
    public String getHariPemesanan() { return hariPemesanan; }
    public void setHariPemesanan(String hariPemesanan) { this.hariPemesanan = hariPemesanan; }
    public Boolean getEditableDariPerjalanan() { return editableDariPerjalanan; }
    public void setEditableDariPerjalanan(Boolean editableDariPerjalanan) { this.editableDariPerjalanan = editableDariPerjalanan; }
    public List<ItemPerjalanan> getItems() { return items; }
    public void setItems(List<ItemPerjalanan> items) { this.items = items; }
    public Integer getTotalUnit() { return totalUnit; }
    public void setTotalUnit(Integer totalUnit) { this.totalUnit = totalUnit; }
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
    public Long getDiskon() { return diskon; }
    public void setDiskon(Long diskon) { this.diskon = diskon; }
    public Long getTotalHarga() { return totalHarga; }
    public void setTotalHarga(Long totalHarga) { this.totalHarga = totalHarga; }
    public String getKeterangan() { return keterangan; }
    public void setKeterangan(String keterangan) { this.keterangan = keterangan; }
    public String getRevisiStatus() { return revisiStatus; }
    public void setRevisiStatus(String revisiStatus) { this.revisiStatus = revisiStatus; }
    public List<ItemPerjalanan> getDraftItems() { return draftItems; }
    public void setDraftItems(List<ItemPerjalanan> draftItems) { this.draftItems = draftItems; }
    public Integer getDraftTotalUnit() { return draftTotalUnit; }
    public void setDraftTotalUnit(Integer draftTotalUnit) { this.draftTotalUnit = draftTotalUnit; }
    public Long getDraftTotalHarga() { return draftTotalHarga; }
    public void setDraftTotalHarga(Long draftTotalHarga) { this.draftTotalHarga = draftTotalHarga; }
    public Long getDraftDiskon() { return draftDiskon; }
    public void setDraftDiskon(Long draftDiskon) { this.draftDiskon = draftDiskon; }
    public String getDraftKeterangan() { return draftKeterangan; }
    public void setDraftKeterangan(String draftKeterangan) { this.draftKeterangan = draftKeterangan; }
    public String getRevisiDiajukanOleh() { return revisiDiajukanOleh; }
    public void setRevisiDiajukanOleh(String revisiDiajukanOleh) { this.revisiDiajukanOleh = revisiDiajukanOleh; }
    public LocalDateTime getRevisiDiajukanAt() { return revisiDiajukanAt; }
    public void setRevisiDiajukanAt(LocalDateTime revisiDiajukanAt) { this.revisiDiajukanAt = revisiDiajukanAt; }
    public String getRevisiDiverifikasiOleh() { return revisiDiverifikasiOleh; }
    public void setRevisiDiverifikasiOleh(String revisiDiverifikasiOleh) { this.revisiDiverifikasiOleh = revisiDiverifikasiOleh; }
    public LocalDateTime getRevisiDiverifikasiAt() { return revisiDiverifikasiAt; }
    public void setRevisiDiverifikasiAt(LocalDateTime revisiDiverifikasiAt) { this.revisiDiverifikasiAt = revisiDiverifikasiAt; }
    public String getAlasanPenolakanRevisi() { return alasanPenolakanRevisi; }
    public void setAlasanPenolakanRevisi(String alasanPenolakanRevisi) { this.alasanPenolakanRevisi = alasanPenolakanRevisi; }
    public List<BonRevisionLog> getRiwayatRevisi() { return riwayatRevisi; }
    public void setRiwayatRevisi(List<BonRevisionLog> riwayatRevisi) { this.riwayatRevisi = riwayatRevisi; }
    public Pembayaran getPembayaran() { return pembayaran; }
    public void setPembayaran(Pembayaran pembayaran) { this.pembayaran = pembayaran; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }
    public String getLastModifiedBy() { return lastModifiedBy; }
    public void setLastModifiedBy(String lastModifiedBy) { this.lastModifiedBy = lastModifiedBy; }
}
