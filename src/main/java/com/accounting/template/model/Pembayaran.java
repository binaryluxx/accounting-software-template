package com.accounting.template.model;

import org.springframework.data.mongodb.core.mapping.Field;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Informasi pembayaran untuk sebuah transaksi perjalanan.
 * Embedded dalam dokumen Perjalanan.
 */
public class Pembayaran {

    /** Cash | Transfer | Pending | Cancel */
    @Field("metode_pembayaran")
    private String metodePembayaran;

    /** Lunas | Belum Lunas */
    @Field("status_pembayaran")
    private String statusPembayaran;

    /** Tanggal jatuh tempo (wajib jika metode = Pending) */
    @Field("tanggal_jatuh_tempo")
    private LocalDate tanggalJatuhTempo;

    /** Tanggal pembayaran dilakukan */
    @Field("tanggal_pembayaran")
    private LocalDate tanggalPembayaran;

    /** Nominal yang sudah dibayarkan */
    @Field("nominal_dibayar")
    private Long nominalDibayar;

    /** Path bukti transfer/foto pembayaran */
    @Field("bukti_bayar_path")
    private String buktiBayarPath;

    /** Path bukti bon fisik */
    @Field("bukti_bon_fisik_path")
    private String buktiBonFisikPath;

    /** MENUNGGU_VERIFIKASI | TERVERIFIKASI | DITOLAK */
    @Field("status_verifikasi_pelunasan")
    private String statusVerifikasiPelunasan;

    @Field("verifikasi_pelunasan_oleh")
    private String verifikasiPelunasanOleh;

    @Field("verifikasi_pelunasan_at")
    private LocalDateTime verifikasiPelunasanAt;

    @Field("alasan_tolak_verifikasi")
    private String alasanTolakVerifikasi;

    /** Catatan pembayaran */
    @Field("catatan")
    private String catatan;

    @Field("riwayat_nominal")
    private List<PembayaranNominalLog> riwayatNominal = new ArrayList<>();

    @Field("riwayat_status")
    private List<PembayaranStatusLog> riwayatStatus = new ArrayList<>();

    /** Username yang melakukan update pembayaran */
    @Field("diupdate_oleh")
    private String diupdateOleh;
    @Field("diupdate_at")
    private LocalDateTime diupdateAt;

    public Pembayaran() {}

    public String getMetodePembayaran() { return metodePembayaran; }
    public void setMetodePembayaran(String metodePembayaran) { this.metodePembayaran = metodePembayaran; }

    public String getStatusPembayaran() { return statusPembayaran; }
    public void setStatusPembayaran(String statusPembayaran) { this.statusPembayaran = statusPembayaran; }

    public LocalDate getTanggalJatuhTempo() { return tanggalJatuhTempo; }
    public void setTanggalJatuhTempo(LocalDate tanggalJatuhTempo) { this.tanggalJatuhTempo = tanggalJatuhTempo; }

    public LocalDate getTanggalPembayaran() { return tanggalPembayaran; }
    public void setTanggalPembayaran(LocalDate tanggalPembayaran) { this.tanggalPembayaran = tanggalPembayaran; }

    public Long getNominalDibayar() { return nominalDibayar; }
    public void setNominalDibayar(Long nominalDibayar) { this.nominalDibayar = nominalDibayar; }

    public String getBuktiBayarPath() { return buktiBayarPath; }
    public void setBuktiBayarPath(String buktiBayarPath) { this.buktiBayarPath = buktiBayarPath; }

    public String getBuktiBonFisikPath() { return buktiBonFisikPath; }
    public void setBuktiBonFisikPath(String buktiBonFisikPath) { this.buktiBonFisikPath = buktiBonFisikPath; }

    public String getStatusVerifikasiPelunasan() { return statusVerifikasiPelunasan; }
    public void setStatusVerifikasiPelunasan(String statusVerifikasiPelunasan) { this.statusVerifikasiPelunasan = statusVerifikasiPelunasan; }

    public String getVerifikasiPelunasanOleh() { return verifikasiPelunasanOleh; }
    public void setVerifikasiPelunasanOleh(String verifikasiPelunasanOleh) { this.verifikasiPelunasanOleh = verifikasiPelunasanOleh; }

    public LocalDateTime getVerifikasiPelunasanAt() { return verifikasiPelunasanAt; }
    public void setVerifikasiPelunasanAt(LocalDateTime verifikasiPelunasanAt) { this.verifikasiPelunasanAt = verifikasiPelunasanAt; }

    public String getAlasanTolakVerifikasi() { return alasanTolakVerifikasi; }
    public void setAlasanTolakVerifikasi(String alasanTolakVerifikasi) { this.alasanTolakVerifikasi = alasanTolakVerifikasi; }

    public String getCatatan() { return catatan; }
    public void setCatatan(String catatan) { this.catatan = catatan; }

    public List<PembayaranNominalLog> getRiwayatNominal() { return riwayatNominal; }
    public void setRiwayatNominal(List<PembayaranNominalLog> riwayatNominal) { this.riwayatNominal = riwayatNominal; }

    public List<PembayaranStatusLog> getRiwayatStatus() { return riwayatStatus; }
    public void setRiwayatStatus(List<PembayaranStatusLog> riwayatStatus) { this.riwayatStatus = riwayatStatus; }

    public String getDiupdateOleh() { return diupdateOleh; }
    public void setDiupdateOleh(String diupdateOleh) { this.diupdateOleh = diupdateOleh; }

    public LocalDateTime getDiupdateAt() { return diupdateAt; }
    public void setDiupdateAt(LocalDateTime diupdateAt) { this.diupdateAt = diupdateAt; }

    @Override
    public String toString() {
        return "Pembayaran{metode='" + metodePembayaran + "', status='" + statusPembayaran + "', jatuhTempo=" + tanggalJatuhTempo + "}";
    }
}
