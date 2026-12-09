package com.accounting.template.service;

import com.accounting.template.model.Bon;
import com.accounting.template.model.ItemPerjalanan;
import com.accounting.template.model.ItemStokMasuk;
import com.accounting.template.model.StokMasuk;
import com.accounting.template.model.Perjalanan;
import com.accounting.template.dto.response.TrackingKategoriEvent;
import com.accounting.template.repository.BonRepository;
import org.apache.poi.common.usermodel.HyperlinkType;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFFont;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

@Service
public class ExcelExportService {

    private static final Locale LOCALE_ID = Locale.forLanguageTag("id-ID");
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy", LOCALE_ID);
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm", LOCALE_ID);
    private static final DateTimeFormatter DATETIME_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm", LOCALE_ID);

    @Autowired private BonRepository bonRepository;
    @Autowired private BonService bonService;

    public byte[] exportStokMasuk(List<StokMasuk> data) {
        try (XSSFWorkbook workbook = new XSSFWorkbook()) {
            XSSFSheet sheet = workbook.createSheet("Stok Masuk");
            CellStyle headerStyle = createHeaderStyle(workbook);
            CellStyle bodyStyle = createBodyStyle(workbook);

            String[] headers = {"Tanggal", "Jam", "No Batch", "Input Oleh", "Status", "Jenis / Kategori", "Jumlah Masuk", "Bagus", "Retak", "Pecah", "Busuk", "Catatan"};
            createHeaderRow(sheet, headerStyle, headers);

            int rowIndex = 1;
            for (StokMasuk item : data) {
                int startRow = rowIndex;
                if (item.getItems() == null || item.getItems().isEmpty()) {
                    Row row = sheet.createRow(rowIndex++);
                    int col = 0;
                    writeCell(row, col++, formatDate(item.getTanggalMasuk()), bodyStyle);
                    writeCell(row, col++, item.getJamMasuk() != null ? item.getJamMasuk().format(TIME_FORMAT) : (item.getCreatedAt() != null ? item.getCreatedAt().format(TIME_FORMAT) : "-"), bodyStyle);
                    writeCell(row, col++, item.getNoBatch(), bodyStyle);
                    writeCell(row, col++, item.getNamaPenerima(), bodyStyle);
                    writeCell(row, col++, item.getStatus(), bodyStyle);
                    writeCell(row, col++, "-", bodyStyle);
                    writeCell(row, col++, item.getTotalMasuk(), bodyStyle);
                    writeCell(row, col++, item.getTotalBagus(), bodyStyle);
                    writeCell(row, col++, item.getTotalRetak(), bodyStyle);
                    writeCell(row, col++, item.getTotalPecah(), bodyStyle);
                    writeCell(row, col++, item.getTotalBusuk(), bodyStyle);
                    writeCell(row, col, item.getCatatan(), bodyStyle);
                } else {
                    for (var detail : item.getItems()) {
                        Row row = sheet.createRow(rowIndex++);
                        int col = 0;
                        writeCell(row, col++, formatDate(item.getTanggalMasuk()), bodyStyle);
                        writeCell(row, col++, item.getJamMasuk() != null ? item.getJamMasuk().format(TIME_FORMAT) : (item.getCreatedAt() != null ? item.getCreatedAt().format(TIME_FORMAT) : "-"), bodyStyle);
                        writeCell(row, col++, item.getNoBatch(), bodyStyle);
                        writeCell(row, col++, item.getNamaPenerima(), bodyStyle);
                        writeCell(row, col++, item.getStatus(), bodyStyle);
                        writeCell(row, col++, buildStokMasukItemLabel(detail), bodyStyle);
                        writeCell(row, col++, detail.getJumlahMasuk(), bodyStyle);
                        writeCell(row, col++, detail.getJumlahBagus(), bodyStyle);
                        writeCell(row, col++, detail.getJumlahRetak(), bodyStyle);
                        writeCell(row, col++, detail.getJumlahPecah(), bodyStyle);
                        writeCell(row, col++, detail.getJumlahBusuk(), bodyStyle);
                        writeCell(row, col, item.getCatatan(), bodyStyle);
                    }
                }

                for (int col = 0; col <= 4; col++) {
                    mergeIfNeeded(sheet, startRow, rowIndex - 1, col);
                }
                mergeIfNeeded(sheet, startRow, rowIndex - 1, 11);
            }

            autosize(sheet, headers.length);
            return workbookToBytes(workbook);
        } catch (IOException e) {
            throw new RuntimeException("Gagal membuat file Excel stok masuk", e);
        }
    }

    public byte[] exportPerjalanan(List<Perjalanan> data) {
        try (XSSFWorkbook workbook = new XSSFWorkbook()) {
            XSSFSheet sheet = workbook.createSheet("Perjalanan");
            CellStyle headerStyle = createHeaderStyle(workbook);
            CellStyle bodyStyle = createBodyStyle(workbook);

            String[] headers = {"No Perjalanan", "Tanggal Berangkat", "Hari", "Pengantaran Via", "Status Perjalanan", "Kode Bon", "Tipe Bon", "Mitra", "Tgl Pesan", "Status Bayar", "Total Unit Bon", "Diskon Bon", "Total Bon", "Bawaan / Rincian", "Keterangan Perjalanan"};
            createHeaderRow(sheet, headerStyle, headers);

            int rowIndex = 1;
            for (Perjalanan item : data) {
                List<Bon> bons = bonRepository.findByPerjalananIdOrderByCreatedAtAsc(item.getId());
                int startRow = rowIndex;

                if (bons.isEmpty()) {
                    Row row = sheet.createRow(rowIndex++);
                    writePerjalananBaseColumns(row, item, bodyStyle);
                    int col = 5;
                    writeCell(row, col++, "-", bodyStyle);
                    writeCell(row, col++, "-", bodyStyle);
                    writeCell(row, col++, "-", bodyStyle);
                    writeCell(row, col++, "-", bodyStyle);
                    writeCell(row, col++, "-", bodyStyle);
                    writeCell(row, col++, 0, bodyStyle);
                    writeCell(row, col++, 0L, bodyStyle);
                    writeCell(row, col++, 0L, bodyStyle);
                    writeCell(row, col, "-", bodyStyle);
                } else {
                    for (Bon bon : bons) {
                        Row row = sheet.createRow(rowIndex++);
                        writePerjalananBaseColumns(row, item, bodyStyle);
                        int col = 5;
                        writeCell(row, col++, bon.getNoBon(), bodyStyle);
                        writeCell(row, col++, Boolean.FALSE.equals(bon.getEditableDariPerjalanan()) ? "Bon Hutang / Existing" : "Bon Baru", bodyStyle);
                        writeCell(row, col++, bon.getMitraNama(), bodyStyle);
                        writeCell(row, col++, formatDate(bon.getTanggalPemesanan()), bodyStyle);
                        writeCell(row, col++, bonServiceStatus(bon), bodyStyle);
                        writeCell(row, col++, bon.getTotalUnit(), bodyStyle);
                        writeCell(row, col++, bon.getDiskon(), bodyStyle);
                        writeCell(row, col++, bon.getTotalHarga(), bodyStyle);
                        writeCell(row, col, buildBonItemsSummary(bon.getItems()), bodyStyle);
                    }
                }

                mergeIfNeeded(sheet, startRow, rowIndex - 1, 0);
                mergeIfNeeded(sheet, startRow, rowIndex - 1, 1);
                mergeIfNeeded(sheet, startRow, rowIndex - 1, 2);
                mergeIfNeeded(sheet, startRow, rowIndex - 1, 3);
                mergeIfNeeded(sheet, startRow, rowIndex - 1, 4);
                mergeIfNeeded(sheet, startRow, rowIndex - 1, 14);
            }

            autosize(sheet, headers.length);
            return workbookToBytes(workbook);
        } catch (IOException e) {
            throw new RuntimeException("Gagal membuat file Excel perjalanan", e);
        }
    }

    public byte[] exportTagihanBon(List<Bon> data, BonService bonService) {
        try (XSSFWorkbook workbook = new XSSFWorkbook()) {
            XSSFSheet sheet = workbook.createSheet("Tagihan Bon");
            CellStyle headerStyle = createHeaderStyle(workbook);
            CellStyle bodyStyle = createBodyStyle(workbook);

            String[] headers = {"No Bon", "No Perjalanan", "Tanggal", "Mitra", "Metode Bayar", "Status Bayar", "Status Revisi", "Jenis Barang", "Kategori / Ukuran", "Jenis Harga", "Jumlah", "Harga / Unit", "Subtotal", "Diskon Bon", "Total Bon", "Total Terbayar", "Sisa Tagihan", "Jatuh Tempo"};
            createHeaderRow(sheet, headerStyle, headers);

            int rowIndex = 1;
            for (Bon item : data) {
                List<ItemPerjalanan> details = item.getItems() != null && !item.getItems().isEmpty()
                    ? item.getItems()
                    : List.of();
                int startRow = rowIndex;

                if (details.isEmpty()) {
                    Row row = sheet.createRow(rowIndex++);
                    writeTagihanBaseColumns(row, item, bonService, bodyStyle);
                    int col = 7;
                    writeCell(row, col++, "-", bodyStyle);
                    writeCell(row, col++, "-", bodyStyle);
                    writeCell(row, col++, "-", bodyStyle);
                    writeCell(row, col++, 0, bodyStyle);
                    writeCell(row, col++, 0L, bodyStyle);
                    writeCell(row, col++, 0L, bodyStyle);
                    writeCell(row, col++, item.getDiskon(), bodyStyle);
                    writeCell(row, col++, item.getTotalHarga(), bodyStyle);
                    writeCell(row, col++, bonService.getTotalTerbayar(item), bodyStyle);
                    writeCell(row, col++, bonService.getSisaPembayaran(item), bodyStyle);
                    writeCell(row, col, item.getPembayaran() != null ? formatDate(item.getPembayaran().getTanggalJatuhTempo()) : "-", bodyStyle);
                } else {
                    for (ItemPerjalanan detail : details) {
                        Row row = sheet.createRow(rowIndex++);
                        writeTagihanBaseColumns(row, item, bonService, bodyStyle);
                        int col = 7;
                        writeCell(row, col++, detail.getJenisBarangNama() != null ? detail.getJenisBarangNama() : detail.getJenisBarang(), bodyStyle);
                        writeCell(row, col++, detail.getUkuranBarangNama() != null ? detail.getUkuranBarangNama() : detail.getUkuranBarang(), bodyStyle);
                        writeCell(row, col++, detail.getJenisHargaNama(), bodyStyle);
                        writeCell(row, col++, detail.getJumlahKirim(), bodyStyle);
                        writeCell(row, col++, detail.getHargaSatuan(), bodyStyle);
                        writeCell(row, col++, detail.getTotalHarga(), bodyStyle);
                        writeCell(row, col++, item.getDiskon(), bodyStyle);
                        writeCell(row, col++, item.getTotalHarga(), bodyStyle);
                        writeCell(row, col++, bonService.getTotalTerbayar(item), bodyStyle);
                        writeCell(row, col++, bonService.getSisaPembayaran(item), bodyStyle);
                        writeCell(row, col, item.getPembayaran() != null ? formatDate(item.getPembayaran().getTanggalJatuhTempo()) : "-", bodyStyle);
                    }
                }

                for (int col = 0; col <= 6; col++) {
                    mergeIfNeeded(sheet, startRow, rowIndex - 1, col);
                }
                for (int col = 13; col <= 17; col++) {
                    mergeIfNeeded(sheet, startRow, rowIndex - 1, col);
                }
            }

            autosize(sheet, headers.length);
            return workbookToBytes(workbook);
        } catch (IOException e) {
            throw new RuntimeException("Gagal membuat file Excel tagihan bon", e);
        }
    }

    public byte[] exportTrackingBarang(List<TrackingKategoriEvent> data,
                                      String kategoriLabel,
                                      String periodeLabel,
                                      Integer stokDasarSaatIni,
                                      Integer stokTersediaSaatIni,
                                      Integer totalMasukPeriode,
                                      Integer totalKeluarPeriode) {
        try (XSSFWorkbook workbook = new XSSFWorkbook()) {
            XSSFSheet sheet = workbook.createSheet("Tracking Barang");
            CellStyle headerStyle = createHeaderStyle(workbook);
            CellStyle bodyStyle = createBodyStyle(workbook);
            CellStyle metaLabelStyle = createMetaLabelStyle(workbook);
            CellStyle metaValueStyle = createMetaValueStyle(workbook);

            int rowIndex = 0;

            Row titleRow = sheet.createRow(rowIndex++);
            writeCell(titleRow, 0, "Tracking Kategori Barang", metaLabelStyle);
            sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, 11));

            Row kategoriRow = sheet.createRow(rowIndex++);
            writeCell(kategoriRow, 0, "Kategori", metaLabelStyle);
            writeCell(kategoriRow, 1, kategoriLabel != null && !kategoriLabel.isBlank() ? kategoriLabel : "Semua Kategori", metaValueStyle);
            sheet.addMergedRegion(new CellRangeAddress(1, 1, 1, 5));
            writeCell(kategoriRow, 6, "Periode", metaLabelStyle);
            writeCell(kategoriRow, 7, periodeLabel != null && !periodeLabel.isBlank() ? periodeLabel : "Semua periode", metaValueStyle);
            sheet.addMergedRegion(new CellRangeAddress(1, 1, 7, 11));

            Row summaryRow = sheet.createRow(rowIndex++);
            writeCell(summaryRow, 0, "Stok Dasar Saat Ini", metaLabelStyle);
            writeCell(summaryRow, 1, stokDasarSaatIni != null ? stokDasarSaatIni + " unit" : "0 unit", metaValueStyle);
            sheet.addMergedRegion(new CellRangeAddress(2, 2, 1, 2));
            writeCell(summaryRow, 3, "Masuk Periode", metaLabelStyle);
            writeCell(summaryRow, 4, totalMasukPeriode != null ? totalMasukPeriode + " unit" : "0 unit", metaValueStyle);
            sheet.addMergedRegion(new CellRangeAddress(2, 2, 4, 5));
            writeCell(summaryRow, 6, "Keluar Periode", metaLabelStyle);
            writeCell(summaryRow, 7, totalKeluarPeriode != null ? totalKeluarPeriode + " unit" : "0 unit", metaValueStyle);
            sheet.addMergedRegion(new CellRangeAddress(2, 2, 7, 8));
            writeCell(summaryRow, 9, "Stok Tersedia Final", metaLabelStyle);
            writeCell(summaryRow, 10, stokTersediaSaatIni != null ? stokTersediaSaatIni + " unit" : "0 unit", metaValueStyle);
            sheet.addMergedRegion(new CellRangeAddress(2, 2, 10, 11));

            rowIndex++;

            String[] headers = {"Tanggal", "Jam", "Tipe", "Referensi Utama", "Referensi Sekunder", "Pihak", "Masuk", "Keluar", "Total", "Status", "Perubahan", "Catatan"};
            Row headerRow = sheet.createRow(rowIndex++);
            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
            }

            for (TrackingKategoriEvent item : data) {
                Row row = sheet.createRow(rowIndex++);
                int col = 0;
                writeCell(row, col++, item.getTanggalLabel(), bodyStyle);
                writeCell(row, col++, item.getWaktuLabel(), bodyStyle);
                writeCell(row, col++, item.getTipe(), bodyStyle);
                writeCell(row, col++, item.getReferensiUtama(), bodyStyle);
                writeCell(row, col++, item.getReferensiSekunder(), bodyStyle);
                writeCell(row, col++, item.getPihak(), bodyStyle);
                writeCell(row, col++, item.getJumlahMasuk(), bodyStyle);
                writeCell(row, col++, item.getJumlahKeluar(), bodyStyle);
                writeCell(row, col++, item.getTotalSetelah(), bodyStyle);
                writeCell(row, col++, item.getStatus(), bodyStyle);
                writeCell(row, col++, item.getDetailPerubahan(), bodyStyle);
                writeCell(row, col, item.getCatatan(), bodyStyle);
            }

            for (int i = 0; i < headers.length; i++) {
                sheet.autoSizeColumn(i);
                sheet.setColumnWidth(i, Math.min(sheet.getColumnWidth(i) + 1024, 18000));
            }

            return workbookToBytes(workbook);
        } catch (IOException e) {
            throw new RuntimeException("Gagal membuat file Excel tracking kategori barang", e);
        }
    }

    private void createHeaderRow(XSSFSheet sheet, CellStyle headerStyle, String[] headers) {
        Row headerRow = sheet.createRow(0);
        for (int i = 0; i < headers.length; i++) {
            Cell cell = headerRow.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(headerStyle);
        }
    }

    private CellStyle createHeaderStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        style.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        style.setAlignment(HorizontalAlignment.CENTER);
        style.setVerticalAlignment(VerticalAlignment.CENTER);

        XSSFFont font = ((XSSFWorkbook) workbook).createFont();
        font.setBold(true);
        style.setFont(font);
        return style;
    }

    public byte[] exportRute(List<java.util.Map<String, Object>> data) {
        try (XSSFWorkbook workbook = new XSSFWorkbook()) {
            XSSFSheet sheet = workbook.createSheet("Rute");
            CellStyle headerStyle = createHeaderStyle(workbook);
            CellStyle bodyStyle = createBodyStyle(workbook);

            String[] headers = {"No Perjalanan", "Tanggal", "Pengantaran Via", "Jumlah Toko", "Jumlah Bon",
                "Total Nilai (Rp)", "BBM (liter)", "Biaya BBM (Rp)", "Jarak Aktual (km)", "Estimasi Jarak (km)",
                "Konsumsi (km/liter)", "Rating Customer Care"};
            createHeaderRow(sheet, headerStyle, headers);

            int rowIndex = 1;
            for (java.util.Map<String, Object> item : data) {
                Row row = sheet.createRow(rowIndex++);
                int col = 0;
                writeCell(row, col++, item.get("noPerjalanan"), bodyStyle);
                writeCell(row, col++, item.get("tanggal"), bodyStyle);
                writeCell(row, col++, item.get("moda"), bodyStyle);
                writeCell(row, col++, item.get("jumlahToko"), bodyStyle);
                writeCell(row, col++, item.get("jumlahBon"), bodyStyle);
                writeCell(row, col++, item.get("totalNilai"), bodyStyle);
                writeCell(row, col++, item.get("bbmLiter"), bodyStyle);
                writeCell(row, col++, item.get("biayaBbm"), bodyStyle);
                writeCell(row, col++, item.get("jarakAktualKm"), bodyStyle);
                writeCell(row, col++, item.get("estimasiJarakKm"), bodyStyle);
                writeCell(row, col++, item.get("konsumsiKmPerLiter"), bodyStyle);
                writeCell(row, col, item.get("ratingRingkas"), bodyStyle);
            }

            autosize(sheet, headers.length);
            return workbookToBytes(workbook);
        } catch (IOException e) {
            throw new RuntimeException("Gagal membuat file Excel rute", e);
        }
    }

    public byte[] exportLaporanKeuangan(List<java.util.Map<String, Object>> tokoRows,
                                        List<java.util.Map<String, Object>> akunRows,
                                        List<com.accounting.template.model.TransaksiKas> kasRows,
                                        java.util.Map<String, Object> kasSummary,
                                        java.util.Map<String, Object> labaRugi,
                                        String periodeLabel) {
        try (XSSFWorkbook workbook = new XSSFWorkbook()) {
            CellStyle headerStyle = createHeaderStyle(workbook);
            CellStyle bodyStyle = createBodyStyle(workbook);

            XSSFSheet sheetToko = workbook.createSheet("Rekap per Toko");
            String[] headerToko = {"Periode", "Kode Toko", "Nama Toko", "Jumlah Bon", "Total Nilai (Rp)",
                "Cash (Rp)", "Transfer (Rp)", "Metode Lain (Rp)", "Sudah Dibayar (Rp)", "Sisa Tagihan (Rp)"};
            createHeaderRow(sheetToko, headerStyle, headerToko);
            int rowToko = 1;
            for (java.util.Map<String, Object> item : tokoRows) {
                Row row = sheetToko.createRow(rowToko++);
                int col = 0;
                writeCell(row, col++, periodeLabel, bodyStyle);
                writeCell(row, col++, item.get("mitraKode"), bodyStyle);
                writeCell(row, col++, item.get("mitraNama"), bodyStyle);
                writeCell(row, col++, item.get("jumlahBon"), bodyStyle);
                writeCell(row, col++, item.get("totalNilai"), bodyStyle);
                writeCell(row, col++, item.get("cash"), bodyStyle);
                writeCell(row, col++, item.get("transfer"), bodyStyle);
                writeCell(row, col++, item.get("lainnya"), bodyStyle);
                writeCell(row, col++, item.get("dibayar"), bodyStyle);
                writeCell(row, col, item.get("sisa"), bodyStyle);
            }
            autosize(sheetToko, headerToko.length);

            XSSFSheet sheetAkun = workbook.createSheet("Monitoring Akun");
            String[] headerAkun = {"Nama", "Username", "Role", "Status Akun", "Online", "Online Terakhir",
                "Login Terakhir", "Log Online Terakhir", "Input Terakhir", "Log Input Terakhir"};
            createHeaderRow(sheetAkun, headerStyle, headerAkun);
            int rowAkun = 1;
            for (java.util.Map<String, Object> item : akunRows) {
                Row row = sheetAkun.createRow(rowAkun++);
                int col = 0;
                writeCell(row, col++, item.get("nama"), bodyStyle);
                writeCell(row, col++, item.get("username"), bodyStyle);
                writeCell(row, col++, item.get("role"), bodyStyle);
                writeCell(row, col++, item.get("status"), bodyStyle);
                writeCell(row, col++, Boolean.TRUE.equals(item.get("online")) ? "ONLINE" : "OFFLINE", bodyStyle);
                writeCell(row, col++, item.get("onlineTerakhir"), bodyStyle);
                writeCell(row, col++, item.get("loginTerakhir"), bodyStyle);
                writeCell(row, col++, item.get("logOnline"), bodyStyle);
                writeCell(row, col++, item.get("inputTerakhir"), bodyStyle);
                writeCell(row, col, item.get("logInput"), bodyStyle);
            }
            autosize(sheetAkun, headerAkun.length);

            XSSFSheet sheetKas = workbook.createSheet("Buku Kas");
            String[] headerKas = {"Tanggal", "Tipe", "Akun / Kategori", "Metode", "Catatan", "Nominal (Rp)", "Dicatat Oleh", "Waktu Input"};
            createHeaderRow(sheetKas, headerStyle, headerKas);
            int rowKas = 1;
            for (com.accounting.template.model.TransaksiKas trx : kasRows) {
                Row row = sheetKas.createRow(rowKas++);
                int col = 0;
                writeCell(row, col++, formatDate(trx.getTanggal()), bodyStyle);
                writeCell(row, col++, trx.getTipe() != null ? trx.getTipe().replace('_', ' ') : "-", bodyStyle);
                writeCell(row, col++, trx.getKategori(), bodyStyle);
                writeCell(row, col++, trx.getMetode(), bodyStyle);
                writeCell(row, col++, trx.getKeterangan(), bodyStyle);
                writeCell(row, col++, trx.getNominal(), bodyStyle);
                writeCell(row, col++, trx.getDicatatOleh(), bodyStyle);
                writeCell(row, col, trx.getCreatedAt() != null ? trx.getCreatedAt().format(DATETIME_FORMAT) : "-", bodyStyle);
            }
            autosize(sheetKas, headerKas.length);

            XSSFSheet sheetLaba = workbook.createSheet("Laba Rugi");
            String[] headerLaba = {"Keterangan", "Nilai (Rp)"};
            createHeaderRow(sheetLaba, headerStyle, headerLaba);
            int rowLaba = 1;
            rowLaba = writeLabaRow(sheetLaba, rowLaba, "Periode", periodeLabel, bodyStyle);
            rowLaba = writeLabaRow(sheetLaba, rowLaba, "Pendapatan bon lunas", kasSummary.get("pendapatanBon"), bodyStyle);
            rowLaba = writeLabaRow(sheetLaba, rowLaba, "Pendapatan manual", kasSummary.get("pendapatanManual"), bodyStyle);
            rowLaba = writeLabaRow(sheetLaba, rowLaba, "Kas masuk (pendapatan lain)", kasSummary.get("kasMasuk"), bodyStyle);
            Object pemutihanObj = kasSummary.get("pemutihan");
            if (pemutihanObj instanceof Number pemutihanNum && pemutihanNum.longValue() > 0) {
                rowLaba = writeLabaRow(sheetLaba, rowLaba, "Pemutihan (pengurang pendapatan)", -pemutihanNum.longValue(), bodyStyle);
            }
            rowLaba = writeLabaRow(sheetLaba, rowLaba, "Total Pendapatan", kasSummary.get("totalPendapatan"), bodyStyle);
            rowLaba++;
            rowLaba = writeLabaRow(sheetLaba, rowLaba, "Beban", null, bodyStyle);
            Object bebanObj = labaRugi.get("bebanRows");
            if (bebanObj instanceof List<?> bebanList) {
                for (Object item : bebanList) {
                    if (item instanceof java.util.Map<?, ?> beban) {
                        rowLaba = writeLabaRow(sheetLaba, rowLaba, "  " + beban.get("kategori"), beban.get("nominal"), bodyStyle);
                    }
                }
            }
            rowLaba = writeLabaRow(sheetLaba, rowLaba, "Total Beban", labaRugi.get("totalBeban"), bodyStyle);
            rowLaba++;
            rowLaba = writeLabaRow(sheetLaba, rowLaba, "Laba Bersih", labaRugi.get("labaBersih"), bodyStyle);
            rowLaba = writeLabaRow(sheetLaba, rowLaba, "Margin (%)", labaRugi.get("marginLabel"), bodyStyle);
            rowLaba++;
            rowLaba = writeLabaRow(sheetLaba, rowLaba, "Modal (owner)", kasSummary.get("modal"), bodyStyle);
            rowLaba = writeLabaRow(sheetLaba, rowLaba, "Saldo Kas", kasSummary.get("saldo"), bodyStyle);
            rowLaba++;
            rowLaba = writeLabaRow(sheetLaba, rowLaba, "Neraca (periode)", null, bodyStyle);
            rowLaba = writeLabaRow(sheetLaba, rowLaba, "  Aset - Kas & Bank", kasSummary.get("saldo"), bodyStyle);
            rowLaba = writeLabaRow(sheetLaba, rowLaba, "  Ekuitas - Modal", kasSummary.get("modal"), bodyStyle);
            rowLaba = writeLabaRow(sheetLaba, rowLaba, "  Ekuitas - Laba berjalan", labaRugi.get("labaBersih"), bodyStyle);
            autosize(sheetLaba, headerLaba.length);

            return workbookToBytes(workbook);
        } catch (IOException e) {
            throw new RuntimeException("Gagal membuat file Excel laporan keuangan", e);
        }
    }

    /** Customer Care tersegmentasi per klasifikasi: satu seksi berwarna per kategori + subtotal & total. */
    public byte[] exportCustomerCare(List<java.util.Map<String, Object>> data, String periodeLabel) {
        try (XSSFWorkbook workbook = new XSSFWorkbook()) {
            XSSFSheet sheet = workbook.createSheet("Customer Care");
            CellStyle titleStyle = createMetaLabelStyle(workbook);
            CellStyle headerStyle = createHeaderStyle(workbook);
            CellStyle bodyStyle = createBodyStyle(workbook);
            CellStyle linkStyle = createHyperlinkStyle(workbook);

            String[] headers = {"Kode Toko", "Nama Toko", "No. Telepon", "Link Gmaps", "Pembelian", "% Bulan", "Klasifikasi", "Total Nilai (Rp)", "Terakhir Beli"};
            Row title = sheet.createRow(0);
            writeCell(title, 0, "CUSTOMER CARE — " + periodeLabel, titleStyle);
            sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, headers.length - 1));

            Row headerRow = sheet.createRow(2);
            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
            }

            List<java.util.Map<String, Object>> rows = data == null ? List.of() : data;
            int row = 3;
            long grandPembelian = 0L;
            long grandNilai = 0L;
            if (rows.isEmpty()) {
                Row empty = sheet.createRow(row++);
                writeCell(empty, 0, "Tidak ada data pada filter ini.", bodyStyle);
                sheet.addMergedRegion(new CellRangeAddress(row - 1, row - 1, 0, headers.length - 1));
            } else {
                for (String klasifikasi : List.of(CustomerCareService.LOYAL, CustomerCareService.BAGUS,
                        CustomerCareService.RENTAN, CustomerCareService.BURUK, CustomerCareService.TIDAK_ADA)) {
                    List<java.util.Map<String, Object>> segmen = rows.stream()
                        .filter(item -> klasifikasi.equals(String.valueOf(item.get("klasifikasi"))))
                        .toList();
                    if (segmen.isEmpty()) {
                        continue;
                    }
                    long subtotalPembelian = 0L;
                    long subtotalNilai = 0L;
                    for (java.util.Map<String, Object> item : segmen) {
                        subtotalPembelian += item.get("jumlahPembelian") instanceof Number n ? n.longValue() : 0L;
                        subtotalNilai += item.get("totalNilai") instanceof Number n ? n.longValue() : 0L;
                    }
                    grandPembelian += subtotalPembelian;
                    grandNilai += subtotalNilai;

                    Row section = sheet.createRow(row++);
                    writeCell(section, 0, ringkasSegmen(klasifikasi, segmen.size(), subtotalPembelian, subtotalNilai),
                        createSectionStyle(workbook, warnaKlasifikasi(klasifikasi)));
                    sheet.addMergedRegion(new CellRangeAddress(row - 1, row - 1, 0, headers.length - 1));

                    for (java.util.Map<String, Object> item : segmen) {
                        Row dataRow = sheet.createRow(row++);
                        int col = 0;
                        writeCell(dataRow, col++, item.get("mitraKode"), bodyStyle);
                        writeCell(dataRow, col++, item.get("mitraNama"), bodyStyle);
                        writeTeleponCell(dataRow, col++, item.get("telepon"), bodyStyle, linkStyle);
                        writeMapsCell(dataRow, col++, item.get("linkMaps"), bodyStyle, linkStyle);
                        writeCell(dataRow, col++, item.get("jumlahPembelian"), bodyStyle);
                        writeCell(dataRow, col++, item.get("persenLabel") + "%", bodyStyle);
                        writeCell(dataRow, col++, item.get("klasifikasi"), bodyStyle);
                        writeCell(dataRow, col++, item.get("totalNilai"), bodyStyle);
                        writeCell(dataRow, col, item.get("terakhirBeliLabel"), bodyStyle);
                    }
                }
                Row total = sheet.createRow(row++);
                writeCell(total, 0, "TOTAL — " + rows.size() + " toko · " + grandPembelian + " pembelian · Rp "
                    + String.format(LOCALE_ID, "%,d", grandNilai), createSectionStyle(workbook, IndexedColors.GREY_25_PERCENT));
                sheet.addMergedRegion(new CellRangeAddress(row - 1, row - 1, 0, headers.length - 1));
            }

            autosize(sheet, headers.length);
            return workbookToBytes(workbook);
        } catch (IOException e) {
            throw new RuntimeException("Gagal membuat file Excel customer care", e);
        }
    }

    /** Nomor telepon sebagai tautan klik (tel:) — angka saja di alamat, tampilan apa adanya. */
    private void writeTeleponCell(Row row, int col, Object telepon, CellStyle bodyStyle, CellStyle linkStyle) {
        String asli = telepon != null ? String.valueOf(telepon).trim() : "";
        String nomor = asli.replaceAll("[^+0-9]", "");
        if (nomor.isBlank()) {
            writeCell(row, col, "-", bodyStyle);
            return;
        }
        writeHyperlinkCell(row, col, asli, "tel:" + nomor, linkStyle);
    }

    /** Link Gmaps sebagai tautan klik — tanpa skema otomatis ditambah https://. */
    private void writeMapsCell(Row row, int col, Object linkMaps, CellStyle bodyStyle, CellStyle linkStyle) {
        String tautan = linkMaps != null ? String.valueOf(linkMaps).trim() : "";
        if (tautan.isBlank()) {
            writeCell(row, col, "-", bodyStyle);
            return;
        }
        if (!tautan.matches("(?i)^https?://.*")) {
            tautan = "https://" + tautan;
        }
        writeHyperlinkCell(row, col, "Buka Maps", tautan, linkStyle);
    }

    private void writeHyperlinkCell(Row row, int col, String label, String alamat, CellStyle style) {
        Cell cell = row.createCell(col);
        cell.setCellValue(label);
        cell.setCellStyle(style);
        org.apache.poi.ss.usermodel.Hyperlink link = ((XSSFWorkbook) row.getSheet().getWorkbook())
            .getCreationHelper().createHyperlink(HyperlinkType.URL);
        link.setAddress(alamat);
        cell.setHyperlink(link);
    }

    private CellStyle createHyperlinkStyle(Workbook workbook) {
        CellStyle style = createBodyStyle(workbook);
        XSSFFont font = ((XSSFWorkbook) workbook).createFont();
        font.setUnderline(org.apache.poi.ss.usermodel.Font.U_SINGLE);
        font.setColor(IndexedColors.BLUE.getIndex());
        style.setFont(font);
        return style;
    }

    private String ringkasSegmen(String klasifikasi, int jumlahToko, long totalPembelian, long totalNilai) {
        return klasifikasi.toUpperCase(LOCALE_ID) + " — " + jumlahToko + " toko · " + totalPembelian
            + " pembelian · Rp " + String.format(LOCALE_ID, "%,d", totalNilai);
    }

    private IndexedColors warnaKlasifikasi(String klasifikasi) {
        return switch (klasifikasi) {
            case CustomerCareService.LOYAL -> IndexedColors.LIGHT_GREEN;
            case CustomerCareService.BAGUS -> IndexedColors.PALE_BLUE;
            case CustomerCareService.RENTAN -> IndexedColors.LIGHT_YELLOW;
            case CustomerCareService.BURUK -> IndexedColors.ROSE;
            default -> IndexedColors.GREY_25_PERCENT;
        };
    }

    private CellStyle createSectionStyle(Workbook workbook, IndexedColors warna) {
        CellStyle style = workbook.createCellStyle();
        style.setFillForegroundColor(warna.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        style.setVerticalAlignment(VerticalAlignment.CENTER);

        XSSFFont font = ((XSSFWorkbook) workbook).createFont();
        font.setBold(true);
        style.setFont(font);
        return style;
    }

    private int writeLabaRow(XSSFSheet sheet, int rowIndex, String label, Object value, CellStyle style) {
        Row row = sheet.createRow(rowIndex);
        writeCell(row, 0, label, style);
        writeCell(row, 1, value, style);
        return rowIndex + 1;
    }

    private CellStyle createBodyStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        style.setVerticalAlignment(VerticalAlignment.TOP);
        style.setWrapText(true);
        return style;
    }

    private CellStyle createMetaLabelStyle(Workbook workbook) {
        CellStyle style = createBodyStyle(workbook);
        XSSFFont font = ((XSSFWorkbook) workbook).createFont();
        font.setBold(true);
        font.setFontHeightInPoints((short) 12);
        style.setFont(font);
        return style;
    }

    private CellStyle createMetaValueStyle(Workbook workbook) {
        CellStyle style = createBodyStyle(workbook);
        style.setAlignment(HorizontalAlignment.LEFT);
        return style;
    }

    private void writeCell(Row row, int colIndex, Object value, CellStyle style) {
        Cell cell = row.createCell(colIndex);
        if (value == null) {
            cell.setCellValue("-");
        } else if (value instanceof Number number) {
            cell.setCellValue(number.doubleValue());
        } else {
            cell.setCellValue(String.valueOf(value));
        }
        cell.setCellStyle(style);
    }

    private void autosize(XSSFSheet sheet, int columnCount) {
        for (int i = 0; i < columnCount; i++) {
            sheet.autoSizeColumn(i);
            sheet.setColumnWidth(i, Math.min(sheet.getColumnWidth(i) + 1024, 16000));
        }
    }

    private byte[] workbookToBytes(XSSFWorkbook workbook) throws IOException {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            workbook.write(out);
            return out.toByteArray();
        }
    }

    private String formatDate(java.time.LocalDate date) {
        return date != null ? date.format(DATE_FORMAT) : "-";
    }

    private void writePerjalananBaseColumns(Row row, Perjalanan item, CellStyle bodyStyle) {
        int col = 0;
        writeCell(row, col++, item.getNoPerjalanan(), bodyStyle);
        writeCell(row, col++, formatDate(item.getTanggalBerangkat()), bodyStyle);
        writeCell(row, col++, item.getHariBerangkat(), bodyStyle);
        writeCell(row, col++, item.getModaTransportasi(), bodyStyle);
        writeCell(row, col, item.getStatus(), bodyStyle);
        writeCell(row, 14, item.getKeterangan(), bodyStyle);
    }

    private void writeTagihanBaseColumns(Row row, Bon item, BonService bonService, CellStyle bodyStyle) {
        int col = 0;
        writeCell(row, col++, item.getNoBon(), bodyStyle);
        writeCell(row, col++, item.getNoPerjalanan(), bodyStyle);
        writeCell(row, col++, item.getDiverifikasiAt() != null ? item.getDiverifikasiAt().format(DATETIME_FORMAT) : formatDate(item.getTanggalBerangkat()), bodyStyle);
        writeCell(row, col++, item.getMitraNama(), bodyStyle);
        writeCell(row, col++, item.getPembayaran() != null ? item.getPembayaran().getMetodePembayaran() : "-", bodyStyle);
        writeCell(row, col++, bonService.resolveDisplayPaymentStatus(item), bodyStyle);
        writeCell(row, col, item.getRevisiStatus() != null ? item.getRevisiStatus() : "-", bodyStyle);
    }

    private void mergeIfNeeded(XSSFSheet sheet, int startRow, int endRow, int columnIndex) {
        if (endRow > startRow) {
            sheet.addMergedRegion(new CellRangeAddress(startRow, endRow, columnIndex, columnIndex));
        }
    }

    private String buildStokMasukItemLabel(ItemStokMasuk detail) {
        String jenisNama = detail.getJenisBarangNama() != null ? detail.getJenisBarangNama() : detail.getJenisBarang();
        String ukuranNama = detail.getUkuranBarangNama() != null ? detail.getUkuranBarangNama() : detail.getUkuranBarang();
        return (jenisNama != null ? jenisNama : "-") + " / " + (ukuranNama != null ? ukuranNama : "-");
    }

    private String buildBonItemsSummary(List<ItemPerjalanan> items) {
        if (items == null || items.isEmpty()) {
            return "-";
        }
        return items.stream()
            .map(item -> {
                String jenis = item.getJenisBarangNama() != null ? item.getJenisBarangNama() : item.getJenisBarang();
                String ukuran = item.getUkuranBarangNama() != null ? item.getUkuranBarangNama() : item.getUkuranBarang();
                String harga = item.getJenisHargaNama() != null ? item.getJenisHargaNama() : "-";
                Integer jumlah = item.getJumlahKirim() != null ? item.getJumlahKirim() : 0;
                return jenis + " / " + ukuran + " - " + harga + " (" + jumlah + " unit)";
            })
            .reduce((a, b) -> a + "\n" + b)
            .orElse("-");
    }

    private String bonServiceStatus(Bon bon) {
        if ("DIBATALKAN".equalsIgnoreCase(bon.getPerjalananStatus())) {
            return "DIBATALKAN";
        }
        long totalBon = bon.getTotalHarga() != null ? bon.getTotalHarga() : 0L;
        long totalTerbayar = bonService.getTotalTerbayar(bon);
        if (totalBon > 0L && totalTerbayar >= totalBon) return "LUNAS";
        if (totalTerbayar > 0L && totalTerbayar < totalBon) return "SEBAGIAN DIBAYAR";
        return "BELUM LUNAS";
    }
}
