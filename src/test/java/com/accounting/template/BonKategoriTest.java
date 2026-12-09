package com.accounting.template;

import com.accounting.template.model.Bon;
import com.accounting.template.model.Pembayaran;
import com.accounting.template.service.BonService;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Kategori pembayaran harus sama antara card dashboard dan filter Tagihan Bon. */
class BonKategoriTest {

    private final BonService service = new BonService();

    @Test
    void kategoriMengikutiStatusDanNominal() {
        assertEquals("BELUM", service.kategoriPembayaran(bon(null, 100_000L, "Belum Lunas", null, 0L)));
        assertEquals("SEBAGIAN", service.kategoriPembayaran(bon(null, 100_000L, "Belum Lunas", null, 40_000L)));
        assertEquals("MENUNGGU", service.kategoriPembayaran(bon(null, 100_000L, "Lunas", "MENUNGGU_VERIFIKASI", 100_000L)));
        assertEquals("LUNAS", service.kategoriPembayaran(bon(null, 100_000L, "Lunas", "TERVERIFIKASI", 100_000L)));
        assertEquals("DIBATALKAN", service.kategoriPembayaran(bon("DIBATALKAN", 100_000L, "Lunas", "TERVERIFIKASI", 100_000L)));
    }

    private Bon bon(String perjalananStatus, long totalHarga, String statusBayar,
                    String statusVerifikasi, long nominal) {
        Bon bon = new Bon();
        bon.setPerjalananStatus(perjalananStatus);
        bon.setTotalHarga(totalHarga);
        Pembayaran pembayaran = new Pembayaran();
        pembayaran.setStatusPembayaran(statusBayar);
        pembayaran.setStatusVerifikasiPelunasan(statusVerifikasi);
        pembayaran.setNominalDibayar(nominal);
        bon.setPembayaran(pembayaran);
        return bon;
    }
}
