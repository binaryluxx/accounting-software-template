package com.accounting.template;

import com.accounting.template.service.CustomerCareService;
import com.accounting.template.service.ExcelExportService;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Export customer care: tersegmentasi per klasifikasi + telepon & link Gmaps bisa diklik. */
class CustomerCareExportTest {

    @Test
    void tersegmentasiPerKlasifikasi() throws Exception {
        List<Map<String, Object>> rows = new ArrayList<>();
        rows.add(baris("GSR-0001", "Toko Loyal", "0812-3456-7890", "https://maps.app.goo.gl/abc123", 25, CustomerCareService.LOYAL, 5_000_000L));
        rows.add(baris("GSR-0002", "Toko Bagus A", "081234567891", "maps.app.goo.gl/xyz789", 16, CustomerCareService.BAGUS, 3_000_000L));
        rows.add(baris("GSR-0003", "Toko Bagus B", null, null, 15, CustomerCareService.BAGUS, 2_500_000L));
        rows.add(baris("GSR-0004", "Toko Rentan", "081234567894", null, 10, CustomerCareService.RENTAN, 1_000_000L));
        rows.add(baris("GSR-0005", "Toko Sepi", null, null, 0, CustomerCareService.TIDAK_ADA, 0L));

        byte[] file = new ExcelExportService().exportCustomerCare(rows, "Oktober 2026");

        try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(file))) {
            XSSFSheet sheet = workbook.getSheet("Customer Care");
            assertNotNull(sheet, "sheet Customer Care harus ada");

            Row header = sheet.getRow(2);
            assertEquals("No. Telepon", header.getCell(2).getStringCellValue());
            assertEquals("Link Gmaps", header.getCell(3).getStringCellValue());

            List<String> kolomPertama = new ArrayList<>();
            for (Row row : sheet) {
                Cell cell = row.getCell(0);
                if (cell != null && cell.getCellType() == org.apache.poi.ss.usermodel.CellType.STRING) {
                    kolomPertama.add(cell.getStringCellValue());
                }
            }
            assertTrue(kolomPertama.get(0).contains("CUSTOMER CARE — Oktober 2026"), "judul periode");
            assertEquals(1, kolomPertama.stream().filter(t -> t.startsWith("LOYAL — 1 toko")).count());
            assertEquals(1, kolomPertama.stream().filter(t -> t.startsWith("BAGUS — 2 toko")).count());
            assertEquals(1, kolomPertama.stream().filter(t -> t.startsWith("RENTAN — 1 toko")).count());
            assertEquals(1, kolomPertama.stream().filter(t -> t.startsWith("TIDAK ADA — 1 toko")).count());
            assertEquals(1, kolomPertama.stream().filter(t -> t.startsWith("TOTAL — 5 toko · 66 pembelian")).count());

            Row loyal = barisDenganNama(sheet, "Toko Loyal");
            assertEquals("0812-3456-7890", loyal.getCell(2).getStringCellValue());
            assertEquals("tel:081234567890", loyal.getCell(2).getHyperlink().getAddress());
            assertEquals("Buka Maps", loyal.getCell(3).getStringCellValue());
            assertEquals("https://maps.app.goo.gl/abc123", loyal.getCell(3).getHyperlink().getAddress());

            Row bagusA = barisDenganNama(sheet, "Toko Bagus A");
            assertEquals("https://maps.app.goo.gl/xyz789", bagusA.getCell(3).getHyperlink().getAddress(), "link tanpa skema ditambah https://");

            Row tanpaKontak = barisDenganNama(sheet, "Toko Bagus B");
            assertEquals("-", tanpaKontak.getCell(2).getStringCellValue());
            assertNull(tanpaKontak.getCell(2).getHyperlink());
            assertNull(tanpaKontak.getCell(3).getHyperlink());

            assertEquals(6, sheet.getMergedRegions().size());
            assertTrue(kolomPertama.stream().noneMatch(t -> t.startsWith("BURUK —")), "seksi Buruk kosong tak perlu");
        }
    }

    private Row barisDenganNama(XSSFSheet sheet, String nama) {
        for (Row row : sheet) {
            Cell cell = row.getCell(1);
            if (cell != null && cell.getCellType() == org.apache.poi.ss.usermodel.CellType.STRING
                && nama.equals(cell.getStringCellValue())) {
                return row;
            }
        }
        throw new IllegalStateException("baris tidak ditemukan: " + nama);
    }

    private Map<String, Object> baris(String kode, String nama, String telepon, String linkMaps,
                                      int jumlah, String klasifikasi, long nilai) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("mitraKode", kode);
        row.put("mitraNama", nama);
        row.put("telepon", telepon);
        row.put("linkMaps", linkMaps);
        row.put("jumlahPembelian", jumlah);
        row.put("persenLabel", String.format(java.util.Locale.forLanguageTag("id-ID"), "%.2f", jumlah * 100.0 / 24));
        row.put("klasifikasi", klasifikasi);
        row.put("totalNilai", nilai);
        row.put("terakhirBeliLabel", "05/10/2026");
        return row;
    }
}
