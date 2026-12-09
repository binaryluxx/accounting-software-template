package com.accounting.template.model;

import org.springframework.data.annotation.*;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Document(collection = "stok_masuk")
public class StokMasuk {

    @Id
    private String id;

    @Indexed(unique = true)
    @Field("no_batch")
    private String noBatch;              // SM-20240101-001
    @Field("tanggal_masuk")
    private LocalDate tanggalMasuk;      // tanggal hari ini, auto-set di service
    @Field("jam_masuk")
    private LocalTime jamMasuk;          // jam input, auto-set di backend
    @Field("nama_penerima")
    private String namaPenerima;         // nama user yang login

    private List<ItemStokMasuk> items;   // multiple baris per batch

    @Field("total_masuk")
    private Integer totalMasuk;          // sum jumlahMasuk semua item
    @Field("total_pecah")
    private Integer totalPecah;
    @Field("total_busuk")
    private Integer totalBusuk;
    @Field("total_retak")
    private Integer totalRetak;
    @Field("total_rusak")
    private Integer totalRusak;          // pecah + busuk + retak
    @Field("total_bagus")
    private Integer totalBagus;          // masuk - rusak

    @Field("foto_path")
    private String fotoPath;             // path file upload dokumentasi
    private String catatan;

    private String status;               // PENDING | DIVERIFIKASI | DITOLAK
    @Field("alasan_penolakan")
    private String alasanPenolakan;
    @Field("diverifikasi_oleh")
    private String diverifikasiOleh;
    @Field("diverifikasi_at")
    private LocalDateTime diverifikasiAt;
    @Field("draft_tanggal_masuk")
    private LocalDate draftTanggalMasuk;
    @Field("draft_items")
    private List<ItemStokMasuk> draftItems;
    @Field("draft_total_masuk")
    private Integer draftTotalMasuk;
    @Field("draft_total_pecah")
    private Integer draftTotalPecah;
    @Field("draft_total_busuk")
    private Integer draftTotalBusuk;
    @Field("draft_total_retak")
    private Integer draftTotalRetak;
    @Field("draft_total_rusak")
    private Integer draftTotalRusak;
    @Field("draft_total_bagus")
    private Integer draftTotalBagus;
    @Field("draft_foto_path")
    private String draftFotoPath;
    @Field("draft_catatan")
    private String draftCatatan;
    @Field("revisi_diajukan_oleh")
    private String revisiDiajukanOleh;
    @Field("revisi_diajukan_at")
    private LocalDateTime revisiDiajukanAt;
    @Field("riwayat_verifikasi")
    private List<StokMasukVerifikasiLog> riwayatVerifikasi;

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

    public StokMasuk() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getNoBatch() { return noBatch; }
    public void setNoBatch(String noBatch) { this.noBatch = noBatch; }

    public LocalDate getTanggalMasuk() { return tanggalMasuk; }
    public void setTanggalMasuk(LocalDate tanggalMasuk) { this.tanggalMasuk = tanggalMasuk; }
    public LocalTime getJamMasuk() { return jamMasuk; }
    public void setJamMasuk(LocalTime jamMasuk) { this.jamMasuk = jamMasuk; }

    public String getNamaPenerima() { return namaPenerima; }
    public void setNamaPenerima(String namaPenerima) { this.namaPenerima = namaPenerima; }

    public List<ItemStokMasuk> getItems() { return items; }
    public void setItems(List<ItemStokMasuk> items) { this.items = items; }

    public Integer getTotalMasuk() { return totalMasuk; }
    public void setTotalMasuk(Integer totalMasuk) { this.totalMasuk = totalMasuk; }

    public Integer getTotalPecah() { return totalPecah; }
    public void setTotalPecah(Integer totalPecah) { this.totalPecah = totalPecah; }

    public Integer getTotalBusuk() { return totalBusuk; }
    public void setTotalBusuk(Integer totalBusuk) { this.totalBusuk = totalBusuk; }

    public Integer getTotalRetak() { return totalRetak; }
    public void setTotalRetak(Integer totalRetak) { this.totalRetak = totalRetak; }

    public Integer getTotalRusak() { return totalRusak; }
    public void setTotalRusak(Integer totalRusak) { this.totalRusak = totalRusak; }

    public Integer getTotalBagus() { return totalBagus; }
    public void setTotalBagus(Integer totalBagus) { this.totalBagus = totalBagus; }

    public String getFotoPath() { return fotoPath; }
    public void setFotoPath(String fotoPath) { this.fotoPath = fotoPath; }

    public String getCatatan() { return catatan; }
    public void setCatatan(String catatan) { this.catatan = catatan; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getAlasanPenolakan() { return alasanPenolakan; }
    public void setAlasanPenolakan(String alasanPenolakan) { this.alasanPenolakan = alasanPenolakan; }

    public String getDiverifikasiOleh() { return diverifikasiOleh; }
    public void setDiverifikasiOleh(String diverifikasiOleh) { this.diverifikasiOleh = diverifikasiOleh; }

    public LocalDateTime getDiverifikasiAt() { return diverifikasiAt; }
    public void setDiverifikasiAt(LocalDateTime diverifikasiAt) { this.diverifikasiAt = diverifikasiAt; }

    public LocalDate getDraftTanggalMasuk() { return draftTanggalMasuk; }
    public void setDraftTanggalMasuk(LocalDate draftTanggalMasuk) { this.draftTanggalMasuk = draftTanggalMasuk; }

    public List<ItemStokMasuk> getDraftItems() { return draftItems; }
    public void setDraftItems(List<ItemStokMasuk> draftItems) { this.draftItems = draftItems; }

    public Integer getDraftTotalMasuk() { return draftTotalMasuk; }
    public void setDraftTotalMasuk(Integer draftTotalMasuk) { this.draftTotalMasuk = draftTotalMasuk; }

    public Integer getDraftTotalPecah() { return draftTotalPecah; }
    public void setDraftTotalPecah(Integer draftTotalPecah) { this.draftTotalPecah = draftTotalPecah; }

    public Integer getDraftTotalBusuk() { return draftTotalBusuk; }
    public void setDraftTotalBusuk(Integer draftTotalBusuk) { this.draftTotalBusuk = draftTotalBusuk; }

    public Integer getDraftTotalRetak() { return draftTotalRetak; }
    public void setDraftTotalRetak(Integer draftTotalRetak) { this.draftTotalRetak = draftTotalRetak; }

    public Integer getDraftTotalRusak() { return draftTotalRusak; }
    public void setDraftTotalRusak(Integer draftTotalRusak) { this.draftTotalRusak = draftTotalRusak; }

    public Integer getDraftTotalBagus() { return draftTotalBagus; }
    public void setDraftTotalBagus(Integer draftTotalBagus) { this.draftTotalBagus = draftTotalBagus; }

    public String getDraftFotoPath() { return draftFotoPath; }
    public void setDraftFotoPath(String draftFotoPath) { this.draftFotoPath = draftFotoPath; }

    public String getDraftCatatan() { return draftCatatan; }
    public void setDraftCatatan(String draftCatatan) { this.draftCatatan = draftCatatan; }

    public String getRevisiDiajukanOleh() { return revisiDiajukanOleh; }
    public void setRevisiDiajukanOleh(String revisiDiajukanOleh) { this.revisiDiajukanOleh = revisiDiajukanOleh; }

    public LocalDateTime getRevisiDiajukanAt() { return revisiDiajukanAt; }
    public void setRevisiDiajukanAt(LocalDateTime revisiDiajukanAt) { this.revisiDiajukanAt = revisiDiajukanAt; }

    public List<StokMasukVerifikasiLog> getRiwayatVerifikasi() { return riwayatVerifikasi; }
    public void setRiwayatVerifikasi(List<StokMasukVerifikasiLog> riwayatVerifikasi) { this.riwayatVerifikasi = riwayatVerifikasi; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }

    public String getLastModifiedBy() { return lastModifiedBy; }
    public void setLastModifiedBy(String lastModifiedBy) { this.lastModifiedBy = lastModifiedBy; }

    @Override
    public String toString() {
        return "StokMasuk{id='" + id + "', noBatch='" + noBatch + "', status='" + status + "', totalBagus=" + totalBagus + "}";
    }
}
