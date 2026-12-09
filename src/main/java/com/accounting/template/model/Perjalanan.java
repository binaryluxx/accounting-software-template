package com.accounting.template.model;

import org.springframework.data.annotation.*;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Document(collection = "perjalanan")
public class Perjalanan {

    @Id private String id;
    @Indexed(unique = true)
    @Field("no_perjalanan")
    private String noPerjalanan;
    @Field("tanggal_berangkat")
    private LocalDate tanggalBerangkat;
    @Field("hari_berangkat")
    private String hariBerangkat;
    private String keterangan;
    @Indexed
    private String status;               // PENDING | DIVERIFIKASI | DIREVISI | SELESAI | DITOLAK
    @Field("alasan_penolakan")
    private String alasanPenolakan;
    @Field("alasan_revisi")
    private String alasanRevisi;
    @Field("diverifikasi_oleh")
    private String diverifikasiOleh;
    @Field("diverifikasi_at")
    private LocalDateTime diverifikasiAt;
    @Field("verifikasi_logs")
    private List<PerjalananVerifikasiLog> verifikasiLogs = new ArrayList<>();
    @Field("total_bon")
    private Integer totalBon;
    @Field("total_unit")
    private Integer totalUnit;
    @Field("total_nilai")
    private Long totalNilai;
    @Field("moda_transportasi")
    private String modaTransportasi;
    @Field("dokumentasi_path")
    private String dokumentasiPath;
    @Field("bbm_liter")
    private Double bbmLiter;
    @Field("bbm_harga_per_liter")
    private Long bbmHargaPerLiter;
    @Field("bbm_biaya")
    private Long bbmBiaya;
    @Field("odometer_awal")
    private Integer odometerAwal;
    @Field("odometer_akhir")
    private Integer odometerAkhir;
    @Field("jarak_aktual_km")
    private Double jarakAktualKm;
    @Field("estimasi_jarak_km")
    private Double estimasiJarakKm;
    @Field("konsumsi_km_per_liter")
    private Double konsumsiKmPerLiter;
    @Field("draft_status_sebelum")
    private String draftStatusSebelum;
    @Field("draft_tanggal_berangkat")
    private LocalDate draftTanggalBerangkat;
    @Field("draft_hari_berangkat")
    private String draftHariBerangkat;
    @Field("draft_keterangan")
    private String draftKeterangan;
    @Field("draft_moda_transportasi")
    private String draftModaTransportasi;
    @Field("draft_dokumentasi_path")
    private String draftDokumentasiPath;
    @Field("info_change_logs")
    private List<PerjalananInfoChangeLog> infoChangeLogs = new ArrayList<>();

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

    public Perjalanan() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getNoPerjalanan() { return noPerjalanan; }
    public void setNoPerjalanan(String noPerjalanan) { this.noPerjalanan = noPerjalanan; }
    public LocalDate getTanggalBerangkat() { return tanggalBerangkat; }
    public void setTanggalBerangkat(LocalDate tanggalBerangkat) { this.tanggalBerangkat = tanggalBerangkat; }
    public String getHariBerangkat() { return hariBerangkat; }
    public void setHariBerangkat(String hariBerangkat) { this.hariBerangkat = hariBerangkat; }
    public String getKeterangan() { return keterangan; }
    public void setKeterangan(String keterangan) { this.keterangan = keterangan; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getAlasanPenolakan() { return alasanPenolakan; }
    public void setAlasanPenolakan(String alasanPenolakan) { this.alasanPenolakan = alasanPenolakan; }
    public String getAlasanRevisi() { return alasanRevisi; }
    public void setAlasanRevisi(String alasanRevisi) { this.alasanRevisi = alasanRevisi; }
    public String getDiverifikasiOleh() { return diverifikasiOleh; }
    public void setDiverifikasiOleh(String diverifikasiOleh) { this.diverifikasiOleh = diverifikasiOleh; }
    public LocalDateTime getDiverifikasiAt() { return diverifikasiAt; }
    public void setDiverifikasiAt(LocalDateTime diverifikasiAt) { this.diverifikasiAt = diverifikasiAt; }
    public List<PerjalananVerifikasiLog> getVerifikasiLogs() { return verifikasiLogs; }
    public void setVerifikasiLogs(List<PerjalananVerifikasiLog> verifikasiLogs) { this.verifikasiLogs = verifikasiLogs; }
    public Integer getTotalBon() { return totalBon; }
    public void setTotalBon(Integer totalBon) { this.totalBon = totalBon; }
    public Integer getTotalUnit() { return totalUnit; }
    public void setTotalUnit(Integer totalUnit) { this.totalUnit = totalUnit; }
    public Long getTotalNilai() { return totalNilai; }
    public void setTotalNilai(Long totalNilai) { this.totalNilai = totalNilai; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }
    public String getLastModifiedBy() { return lastModifiedBy; }
    public void setLastModifiedBy(String lastModifiedBy) { this.lastModifiedBy = lastModifiedBy; }

    public String getModaTransportasi() {
        return modaTransportasi;
    }

    public void setModaTransportasi(String modaTransportasi) {
        this.modaTransportasi = modaTransportasi;
    }

    public String getDokumentasiPath() {
        return dokumentasiPath;
    }

    public void setDokumentasiPath(String dokumentasiPath) {
        this.dokumentasiPath = dokumentasiPath;
    }

    public Double getBbmLiter() { return bbmLiter; }
    public void setBbmLiter(Double bbmLiter) { this.bbmLiter = bbmLiter; }
    public Long getBbmHargaPerLiter() { return bbmHargaPerLiter; }
    public void setBbmHargaPerLiter(Long bbmHargaPerLiter) { this.bbmHargaPerLiter = bbmHargaPerLiter; }
    public Long getBbmBiaya() { return bbmBiaya; }
    public void setBbmBiaya(Long bbmBiaya) { this.bbmBiaya = bbmBiaya; }
    public Integer getOdometerAwal() { return odometerAwal; }
    public void setOdometerAwal(Integer odometerAwal) { this.odometerAwal = odometerAwal; }
    public Integer getOdometerAkhir() { return odometerAkhir; }
    public void setOdometerAkhir(Integer odometerAkhir) { this.odometerAkhir = odometerAkhir; }
    public Double getJarakAktualKm() { return jarakAktualKm; }
    public void setJarakAktualKm(Double jarakAktualKm) { this.jarakAktualKm = jarakAktualKm; }
    public Double getEstimasiJarakKm() { return estimasiJarakKm; }
    public void setEstimasiJarakKm(Double estimasiJarakKm) { this.estimasiJarakKm = estimasiJarakKm; }
    public Double getKonsumsiKmPerLiter() { return konsumsiKmPerLiter; }
    public void setKonsumsiKmPerLiter(Double konsumsiKmPerLiter) { this.konsumsiKmPerLiter = konsumsiKmPerLiter; }

    public String getDraftStatusSebelum() { return draftStatusSebelum; }
    public void setDraftStatusSebelum(String draftStatusSebelum) { this.draftStatusSebelum = draftStatusSebelum; }
    public LocalDate getDraftTanggalBerangkat() { return draftTanggalBerangkat; }
    public void setDraftTanggalBerangkat(LocalDate draftTanggalBerangkat) { this.draftTanggalBerangkat = draftTanggalBerangkat; }
    public String getDraftHariBerangkat() { return draftHariBerangkat; }
    public void setDraftHariBerangkat(String draftHariBerangkat) { this.draftHariBerangkat = draftHariBerangkat; }
    public String getDraftKeterangan() { return draftKeterangan; }
    public void setDraftKeterangan(String draftKeterangan) { this.draftKeterangan = draftKeterangan; }
    public String getDraftModaTransportasi() { return draftModaTransportasi; }
    public void setDraftModaTransportasi(String draftModaTransportasi) { this.draftModaTransportasi = draftModaTransportasi; }
    public String getDraftDokumentasiPath() { return draftDokumentasiPath; }
    public void setDraftDokumentasiPath(String draftDokumentasiPath) { this.draftDokumentasiPath = draftDokumentasiPath; }
    public List<PerjalananInfoChangeLog> getInfoChangeLogs() { return infoChangeLogs; }
    public void setInfoChangeLogs(List<PerjalananInfoChangeLog> infoChangeLogs) { this.infoChangeLogs = infoChangeLogs; }

    @Override
    public String toString() {
        return "Perjalanan{id='" + id + "', noPerjalanan='" + noPerjalanan + "', status='" + status + "'}";
    }
}
