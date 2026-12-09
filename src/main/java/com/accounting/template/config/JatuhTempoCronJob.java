package com.accounting.template.config;

import com.accounting.template.model.Bon;
import com.accounting.template.model.Notifikasi;
import com.accounting.template.model.Pembayaran;
import com.accounting.template.repository.BonRepository;
import com.accounting.template.service.CronJobLogService;
import com.accounting.template.service.NotifikasiService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Cronjob harian: cek bon dengan jatuh tempo dekat dan bersihkan notif bon lunas.
 * Jika ditemukan, buat notifikasi di topbar.
 */
@Component
@EnableScheduling
public class JatuhTempoCronJob {

    private static final String JOB_NAME = "Cek Jatuh Tempo Bon";
    private static final String CRON_EXPRESSION = "0 0 5 * * *";

    @Autowired private BonRepository bonRepo;
    @Autowired private NotifikasiService notifikasiService;
    @Autowired private CronJobLogService cronJobLogService;

    @Scheduled(cron = CRON_EXPRESSION)
    public void cekJatuhTempo() {
        LocalDateTime startedAt = LocalDateTime.now();
        String logId = cronJobLogService.startLog(JOB_NAME, CRON_EXPRESSION, startedAt, "Cron job cek jatuh tempo bon sedang diproses");
        try {
            LocalDate today = LocalDate.now();
            List<Bon> semuaBon = bonRepo.findByPerjalananStatus("SELESAI");
            int notifCreated = 0;
            int notifDeleted = 0;

            for (Bon bon : semuaBon) {
                Pembayaran bayar = bon.getPembayaran();
                if (bayar == null) continue;
                if (!"Pending".equals(bayar.getMetodePembayaran())) continue;
                notifikasiService.deleteByReferensiIdAndTipe(bon.getId(), "JATUH_TEMPO_HARI_INI");
                notifikasiService.deleteByReferensiIdAndTipe(bon.getId(), "JATUH_TEMPO_BESOK");
                if ("Lunas".equalsIgnoreCase(bayar.getStatusPembayaran())
                    || "Menunggu Verifikasi Pelunasan".equalsIgnoreCase(bayar.getStatusPembayaran())
                    || "MENUNGGU_VERIFIKASI".equalsIgnoreCase(bayar.getStatusVerifikasiPelunasan())
                    || "TERVERIFIKASI".equalsIgnoreCase(bayar.getStatusVerifikasiPelunasan())) {
                    notifikasiService.deleteByReferensiId(bon.getId());
                    notifDeleted++;
                    continue;
                }
                if (bayar.getTanggalJatuhTempo() == null) continue;

                LocalDate jatuhTempo = bayar.getTanggalJatuhTempo();
                long hariLagi = ChronoUnit.DAYS.between(today, jatuhTempo);
                if (hariLagi > 1) {
                    continue;
                }

                String tipe = "JATUH_TEMPO";
                if (notifikasiService.existsForReferensi(bon.getId(), tipe)) continue;

                String judul = "Bon Telah Jatuh Tempo";
                String pesan = "Pembayaran " + bon.getNoBon()
                    + " jatuh tempo pada " + formatTanggalIndonesia(jatuhTempo) + ".";

                Notifikasi notif = new Notifikasi();
                notif.setTipe(tipe);
                notif.setJudul(judul);
                notif.setPesan(pesan);
                notif.setReferensiId(bon.getId());
                notif.setReferensiNo(bon.getNoBon());
                notif.setTanggalJatuhTempo(jatuhTempo);
                notif.setHariLagi((int) hariLagi);
                notif.setSudahDibaca(false);
                notifikasiService.save(notif);
                notifCreated++;
            }

            cronJobLogService.logSuccess(logId, "Cek jatuh tempo selesai diproses. Notifikasi baru: " + notifCreated + ", notifikasi dibersihkan: " + notifDeleted);
        } catch (Exception e) {
            cronJobLogService.logFailure(logId, e);
        }
    }

    private String formatTanggalIndonesia(LocalDate tanggal) {
        if (tanggal == null) return "-";
        return tanggal.format(java.time.format.DateTimeFormatter.ofPattern("dd MMMM yyyy", new java.util.Locale("id", "ID")));
    }
}
