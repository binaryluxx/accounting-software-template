package com.accounting.template.service;

import com.accounting.template.model.Bon;
import com.accounting.template.model.ItemPerjalanan;
import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.Image;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.PdfContentByte;
import com.lowagie.text.pdf.PdfCopy;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfGState;
import com.lowagie.text.pdf.PdfImportedPage;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class BonInvoicePdfService {

    private static final Locale LOCALE_NUMBER = Locale.US;
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public byte[] generateInvoice(Bon bon) {
        return generateInvoice(bon, false);
    }

    public byte[] generatePelunasanInvoice(Bon bon) {
        return generateInvoicePortrait(bon, false, false, true);
    }

    /** Gabungkan banyak invoice (A4 landscape, versi putih + versi merah per bon) menjadi satu file PDF. */
    public byte[] generateCombinedInvoices(List<Bon> bons) {
        if (bons == null || bons.isEmpty()) {
            throw new IllegalArgumentException("Belum ada bon yang dipilih untuk diunduh.");
        }
        List<PdfReader> readers = new ArrayList<>();
        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4, 0, 0, 0, 0);
            PdfCopy copy = new PdfCopy(document, output);
            document.open();
            for (Bon bon : bons) {
                PdfReader reader = new PdfReader(generateMirroredInvoice(bon, true));
                readers.add(reader);
                int totalPages = reader.getNumberOfPages();
                for (int page = 1; page <= totalPages; page++) {
                    copy.addPage(copy.getImportedPage(reader, page));
                }
            }
            document.close();
            return output.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Gagal membuat PDF gabungan invoice bon: " + e.getMessage(), e);
        } finally {
            for (PdfReader reader : readers) {
                try {
                    reader.close();
                } catch (Exception ignored) {
                }
            }
        }
    }

    /** Mode hemat kertas: 2 invoice per lembar A4 landscape, ada garis potong. */
    public byte[] generateCompactCombinedInvoices(List<Bon> bons) {
        if (bons == null || bons.isEmpty()) {
            throw new IllegalArgumentException("Belum ada bon yang dipilih untuk diunduh.");
        }
        List<PdfReader> readers = new ArrayList<>();
        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Rectangle compactPageSize = PageSize.A4.rotate();
            Document document = new Document(compactPageSize, 18, 18, 18, 18);
            PdfWriter writer = PdfWriter.getInstance(document, output);
            document.open();

            PdfContentByte canvas = writer.getDirectContent();
            float pageWidth = compactPageSize.getWidth();
            float pageHeight = compactPageSize.getHeight();
            float margin = 18f;
            float slotGap = 10f;
            float usableWidth = pageWidth - (margin * 2);
            float usableHeight = pageHeight - (margin * 2);
            float slotWidth = (usableWidth - slotGap) / 2f;

            int slotIndex = 0;
            for (Bon bon : bons) {
                PdfReader reader = new PdfReader(generateInvoice(bon));
                readers.add(reader);
                int totalPages = reader.getNumberOfPages();
                for (int page = 1; page <= totalPages; page++) {
                    if (slotIndex > 0 && slotIndex % 2 == 0) {
                        document.newPage();
                    }
                    if (slotIndex % 2 == 0) {
                        drawCutLine(canvas, pageWidth / 2f, margin, pageHeight - margin);
                    }
                    PdfImportedPage importedPage = writer.getImportedPage(reader, page);
                    Rectangle sourceSize = reader.getPageSize(page);
                    float scale = Math.min(slotWidth / sourceSize.getWidth(), usableHeight / sourceSize.getHeight());
                    float scaledWidth = sourceSize.getWidth() * scale;
                    float scaledHeight = sourceSize.getHeight() * scale;
                    float xBase = (slotIndex % 2 == 0) ? margin : margin + slotWidth + slotGap;
                    float x = xBase + ((slotWidth - scaledWidth) / 2f);
                    float y = margin + ((usableHeight - scaledHeight) / 2f);
                    canvas.addTemplate(importedPage, scale, 0, 0, scale, x, y);
                    slotIndex++;
                }
            }
            document.close();
            return output.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Gagal membuat PDF hemat kertas invoice bon: " + e.getMessage(), e);
        } finally {
            for (PdfReader reader : readers) {
                try {
                    reader.close();
                } catch (Exception ignored) {
                }
            }
        }
    }

    /** ZIP berisi satu file PDF per bon (format landscape dengan versi merah). */
    public byte[] generateZipInvoices(List<Bon> bons) {
        if (bons == null || bons.isEmpty()) {
            throw new IllegalArgumentException("Belum ada bon yang dipilih untuk diunduh.");
        }
        java.util.Set<String> dipakai = new java.util.HashSet<>();
        try (ByteArrayOutputStream output = new ByteArrayOutputStream();
             java.util.zip.ZipOutputStream zip = new java.util.zip.ZipOutputStream(output)) {
            int urutan = 1;
            for (Bon bon : bons) {
                String dasar = bon.getNoBon() != null && !bon.getNoBon().isBlank() ? bon.getNoBon() : bon.getId();
                String nama = dasar + ".pdf";
                if (!dipakai.add(nama)) {
                    nama = dasar + "-" + (urutan++) + ".pdf";
                    dipakai.add(nama);
                }
                zip.putNextEntry(new java.util.zip.ZipEntry(nama));
                zip.write(generateMirroredInvoice(bon, true));
                zip.closeEntry();
            }
            zip.finish();
            return output.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Gagal membuat ZIP invoice bon: " + e.getMessage(), e);
        }
    }

    private void addInfoCell(PdfPTable table, String label, String value, Font labelFont, Font valueFont) {
        addInfoCell(table, label, value, labelFont, valueFont, 1, Color.WHITE);
    }

    private void addInfoCell(PdfPTable table, String label, String value, Font labelFont, Font valueFont, int colspan) {
        addInfoCell(table, label, value, labelFont, valueFont, colspan, Color.WHITE);
    }

    private void addInfoCell(PdfPTable table, String label, String value, Font labelFont, Font valueFont, int colspan, Color background) {
        PdfPCell cell = createCell(null, Rectangle.BOX, 6f, background);
        cell.setBorderColor(new Color(226, 232, 240));
        cell.setUseBorderPadding(false);
        cell.setColspan(colspan);
        cell.addElement(new Paragraph(label, labelFont));
        Paragraph valueParagraph = new Paragraph(value, valueFont);
        valueParagraph.setSpacingBefore(2f);
        cell.addElement(valueParagraph);
        table.addCell(cell);
    }

    private void addHeaderCell(PdfPTable table, String text, Font font) {
        addHeaderCell(table, text, font, Color.WHITE);
    }

    private void addHeaderCell(PdfPTable table, String text, Font font, Color background) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setPadding(7f);
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        if (background != null) {
            cell.setBackgroundColor(background);
        }
        cell.setBorderColor(new Color(205, 219, 229));
        table.addCell(cell);
    }

    private void addBodyCell(PdfPTable table, String text, Font font, int alignment) {
        addBodyCell(table, text, font, alignment, Color.WHITE);
    }

    private void addBodyCell(PdfPTable table, String text, Font font, int alignment, Color background) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setPadding(7f);
        cell.setHorizontalAlignment(alignment);
        if (background != null) {
            cell.setBackgroundColor(background);
        }
        cell.setBorderColor(new Color(226, 232, 240));
        table.addCell(cell);
    }

    private void addSignatureCell(PdfPTable table, String label, Font labelFont, Font valueFont) {
        addSignatureCell(table, label, labelFont, valueFont, Color.WHITE);
    }

    private void addSignatureCell(PdfPTable table, String label, Font labelFont, Font valueFont, Color background) {
        PdfPCell cell = createCell(null, Rectangle.NO_BORDER, 8f, background);
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        cell.setVerticalAlignment(Element.ALIGN_TOP);

        Paragraph labelParagraph = new Paragraph(label, labelFont);
        labelParagraph.setAlignment(Element.ALIGN_CENTER);
        labelParagraph.setSpacingAfter(34f);
        cell.addElement(labelParagraph);

        Paragraph lineParagraph = new Paragraph("____________________", valueFont);
        lineParagraph.setAlignment(Element.ALIGN_CENTER);
        lineParagraph.setSpacingAfter(4f);
        cell.addElement(lineParagraph);

        Paragraph noteParagraph = new Paragraph("(____________________)", FontFactory.getFont(FontFactory.HELVETICA, 7, new Color(148, 163, 184)));
        noteParagraph.setAlignment(Element.ALIGN_CENTER);
        cell.addElement(noteParagraph);
        table.addCell(cell);
    }

    private PdfPCell createCell(Phrase phrase, int border, float padding, Color background) {
        PdfPCell cell = phrase != null ? new PdfPCell(phrase) : new PdfPCell();
        cell.setBorder(border);
        cell.setPadding(padding);
        if (background != null) {
            cell.setBackgroundColor(background);
        }
        return cell;
    }

    private Paragraph createSectionTitle(String text, Font font) {
        Paragraph paragraph = new Paragraph(text, font);
        paragraph.setSpacingBefore(2f);
        paragraph.setSpacingAfter(4f);
        return paragraph;
    }

    private Paragraph createRightParagraph(String text, Font font) {
        Paragraph paragraph = new Paragraph(text, font);
        paragraph.setAlignment(Element.ALIGN_RIGHT);
        paragraph.setSpacingBefore(3f);
        return paragraph;
    }

    private Paragraph createMetaLine(String label, String value, Font labelFont, Font valueFont) {
        Paragraph paragraph = new Paragraph();
        paragraph.setSpacingAfter(4f);
        paragraph.add(new Phrase(String.format("%-10s", label) + ": ", labelFont));
        paragraph.add(new Phrase(value, valueFont));
        return paragraph;
    }

    private PdfPTable createStatusBadgeTable(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        boolean isLunas = isLunasStatus(status);
        boolean isWaiting = "Menunggu Verifikasi Pelunasan".equalsIgnoreCase(status);
        Color background = isLunas ? new Color(220, 252, 231) : (isWaiting ? new Color(254, 243, 199) : new Color(254, 226, 226));
        Color border = isLunas ? new Color(34, 197, 94) : (isWaiting ? new Color(245, 158, 11) : new Color(239, 68, 68));
        Color text = isLunas ? new Color(22, 101, 52) : (isWaiting ? new Color(146, 64, 14) : new Color(153, 27, 27));

        PdfPCell badge = new PdfPCell(new Phrase(status.toUpperCase(Locale.ROOT), FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, text)));
        badge.setHorizontalAlignment(Element.ALIGN_CENTER);
        badge.setVerticalAlignment(Element.ALIGN_MIDDLE);
        badge.setPadding(8f);
        badge.setBackgroundColor(background);
        badge.setBorderColor(border);
        PdfPTable table = new PdfPTable(1);
        table.setHorizontalAlignment(Element.ALIGN_RIGHT);
        table.setTotalWidth(110f);
        table.setLockedWidth(true);
        table.addCell(badge);
        return table;
    }

    private Image loadLogoImage() {
        try (InputStream inputStream = new ClassPathResource("static/images/accounting-software.png").getInputStream()) {
            return Image.getInstance(inputStream.readAllBytes());
        } catch (Exception e) {
            return null;
        }
    }

    private void addWatermark(PdfWriter writer, Document document, String watermarkText) throws Exception {
        if (watermarkText == null || watermarkText.isBlank()) {
            return;
        }
        PdfContentByte canvas = writer.getDirectContentUnder();
        PdfGState state = new PdfGState();
        state.setFillOpacity(0.18f);
        canvas.saveState();
        canvas.setGState(state);
        canvas.setColorFill(new Color(34, 197, 94));
        BaseFont baseFont = BaseFont.createFont(BaseFont.HELVETICA_BOLD, BaseFont.WINANSI, BaseFont.EMBEDDED);
        canvas.beginText();
        canvas.setFontAndSize(baseFont, 64);
        canvas.showTextAligned(
            Element.ALIGN_CENTER,
            watermarkText.toUpperCase(Locale.ROOT),
            (document.left() + document.right()) / 2f,
            ((document.top() + document.bottom()) / 2f) + 40f,
            45f
        );
        canvas.endText();
        canvas.restoreState();
    }

    private String safeValue(String value) {
        return value != null && !value.isBlank() ? value : "-";
    }

    private String formatDate(LocalDate value) {
        return value != null ? value.format(DATE_FORMAT) : "-";
    }

    private String formatDeliveryDate(LocalDate value) {
        if (value == null) return "-";
        String dayName = value.getDayOfWeek().getDisplayName(java.time.format.TextStyle.FULL, Locale.forLanguageTag("id-ID"));
        return dayName + ", " + value.format(DATE_FORMAT);
    }

    private String formatUnit(Integer value) {
        return formatNumber(value != null ? value.longValue() : 0L) + " unit";
    }

    private String formatCurrency(Long value) {
        return "Rp " + formatNumber(value != null ? value : 0L);
    }

    private String resolveJenisBarang(ItemPerjalanan item) {
        return item.getJenisBarangNama() != null && !item.getJenisBarangNama().isBlank()
            ? item.getJenisBarangNama()
            : item.getJenisBarang();
    }

    private String resolveUkuranBarang(ItemPerjalanan item) {
        return item.getUkuranBarangNama() != null && !item.getUkuranBarangNama().isBlank()
            ? item.getUkuranBarangNama()
            : item.getUkuranBarang();
    }

    private Long calculateRemainingAmount(Bon bon) {
        long totalHarga = bon.getTotalHarga() != null ? bon.getTotalHarga() : 0L;
        long nominalDibayar = getEffectivePaidAmount(bon);
        return Math.max(0L, totalHarga - nominalDibayar);
    }

    private long calculateGrossTotal(Bon bon) {
        if (bon.getItems() == null || bon.getItems().isEmpty()) {
            long total = bon.getTotalHarga() != null ? bon.getTotalHarga() : 0L;
            long diskon = bon.getDiskon() != null ? bon.getDiskon() : 0L;
            return total + diskon;
        }
        long total = 0L;
        for (ItemPerjalanan item : bon.getItems()) {
            total += item != null && item.getTotalHarga() != null ? item.getTotalHarga() : 0L;
        }
        return total;
    }

    private long getEffectivePaidAmount(Bon bon) {
        if (bon.getPembayaran() == null || bon.getPembayaran().getNominalDibayar() == null) {
            return 0L;
        }
        if ("DITOLAK".equalsIgnoreCase(bon.getPembayaran().getStatusVerifikasiPelunasan())) {
            return 0L;
        }
        return bon.getPembayaran().getNominalDibayar();
    }

    private String formatNumber(Long value) {
        return NumberFormat.getIntegerInstance(LOCALE_NUMBER).format(value != null ? value : 0L);
    }

    private boolean isLunasStatus(String status) {
        return "Lunas".equalsIgnoreCase(status) || "Sudah Lunas".equalsIgnoreCase(status);
    }

    public byte[] generateMirroredInvoice(Bon bon, boolean highlightRightCopy) {
        List<PdfReader> readers = new ArrayList<>();
        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Document document = new Document();
            PdfCopy copy = new PdfCopy(document, output);
            document.open();

            PdfReader leftReader = new PdfReader(generateInvoicePortrait(bon, false, true, false));
            PdfReader rightReader = new PdfReader(generateInvoicePortrait(bon, highlightRightCopy, true, false));
            readers.add(leftReader);
            readers.add(rightReader);

            int totalPages = Math.max(leftReader.getNumberOfPages(), rightReader.getNumberOfPages());
            for (int page = 1; page <= totalPages; page++) {
                PdfReader mirroredReader = new PdfReader(createMirroredLandscapePage(leftReader, rightReader, page));
                readers.add(mirroredReader);
                copy.addPage(copy.getImportedPage(mirroredReader, 1));
            }

            document.close();
            return output.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Gagal membuat PDF invoice bon landscape: " + e.getMessage(), e);
        } finally {
            for (PdfReader reader : readers) {
                try {
                    reader.close();
                } catch (Exception ignored) {
                }
            }
        }
    }

    private byte[] generateInvoice(Bon bon, boolean highlightForPrintCopy) {
        return generateInvoicePortrait(bon, highlightForPrintCopy, true, false);
    }

    private byte[] generateInvoicePortrait(Bon bon, boolean highlightForPrintCopy, boolean includeSignatures, boolean showLunasDecorations) {
        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4, 36, 36, 42, 42);
            PdfWriter writer = PdfWriter.getInstance(document, output);
            document.open();
            Color surfaceBackground = highlightForPrintCopy
                ? new Color(255, 241, 241)
                : (showLunasDecorations ? null : Color.WHITE);
            String printedStatus = showLunasDecorations ? resolvePrintedStatus(bon) : "";

            if (highlightForPrintCopy) {
                PdfContentByte backgroundCanvas = writer.getDirectContentUnder();
                backgroundCanvas.saveState();
                backgroundCanvas.setColorFill(new Color(255, 236, 236));
                backgroundCanvas.rectangle(document.left(), document.bottom(), document.right() - document.left(), document.top() - document.bottom());
                backgroundCanvas.fill();
                backgroundCanvas.restoreState();
            }

            addWatermark(writer, document, isLunasStatus(printedStatus) ? "SUDAH LUNAS" : "");

            Font brandFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, new Color(39, 92, 122));
            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 19, new Color(28, 40, 60));
            Font subtitleFont = FontFactory.getFont(FontFactory.HELVETICA, 8, new Color(100, 116, 139));
            Font sectionFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, new Color(39, 92, 122));
            Font labelFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 7, new Color(100, 116, 139));
            Font valueFont = FontFactory.getFont(FontFactory.HELVETICA, 9, new Color(30, 41, 59));
            Font strongValueFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, new Color(15, 23, 42));

            PdfPTable headerTable = new PdfPTable(2);
            headerTable.setWidthPercentage(100);
            headerTable.setSpacingAfter(10f);
            PdfPCell leftHeader = createCell(null, Rectangle.NO_BORDER, 0f, surfaceBackground);
            Image logoImage = loadLogoImage();
            PdfPTable identityTable = new PdfPTable(2);
            identityTable.setWidthPercentage(100);
            identityTable.setWidths(new float[]{0.85f, 2.15f});

            PdfPCell logoCell = createCell(null, Rectangle.NO_BORDER, 0f, surfaceBackground);
            if (logoImage != null) {
                logoImage.scaleToFit(72f, 72f);
                logoImage.setAlignment(Element.ALIGN_CENTER);
                logoCell.setHorizontalAlignment(Element.ALIGN_CENTER);
                logoCell.setVerticalAlignment(Element.ALIGN_MIDDLE);
                logoCell.addElement(logoImage);
            }
            identityTable.addCell(logoCell);

            PdfPCell textCell = createCell(null, Rectangle.NO_BORDER, 0f, surfaceBackground);
            textCell.setPaddingLeft(8f);
            textCell.setVerticalAlignment(Element.ALIGN_MIDDLE);
            Paragraph title = new Paragraph("Tagihan Bon", titleFont);
            title.setSpacingAfter(2f);
            textCell.addElement(title);
            Paragraph brand = new Paragraph("ACCOUNTING SOFTWARE", brandFont);
            brand.setSpacingAfter(2f);
            textCell.addElement(brand);
            Paragraph subtitle = new Paragraph("Dokumen tagihan pengiriman barang untuk mitra/toko.", subtitleFont);
            subtitle.setLeading(9f);
            subtitle.setSpacingAfter(0f);
            textCell.addElement(subtitle);
            identityTable.addCell(textCell);
            leftHeader.addElement(identityTable);
            headerTable.addCell(leftHeader);

            PdfPCell rightHeader = createCell(null, Rectangle.NO_BORDER, 0f, surfaceBackground);
            rightHeader.setHorizontalAlignment(Element.ALIGN_RIGHT);
            PdfPTable statusBadgeTable = createStatusBadgeTable(printedStatus);
            if (statusBadgeTable != null) {
                rightHeader.addElement(statusBadgeTable);
            }
            Paragraph bonNumber = new Paragraph(safeValue("#"+bon.getNoBon()), FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16, new Color(39, 92, 122)));
            bonNumber.setAlignment(Element.ALIGN_RIGHT);
            bonNumber.setSpacingBefore(statusBadgeTable != null ? 12f : 18f);
            rightHeader.addElement(bonNumber);
            rightHeader.addElement(createRightParagraph("Tanggal invoice: " + formatDate(LocalDate.now()), subtitleFont));
            headerTable.addCell(rightHeader);
            document.add(headerTable);

            document.add(createSectionTitle("INFORMASI BON", sectionFont));

            PdfPTable infoTable = new PdfPTable(3);
            infoTable.setWidthPercentage(100);
            infoTable.setSpacingAfter(8f);
            infoTable.setWidths(new float[]{1f, 1f, 1f});
            addInfoCell(infoTable, "Mitra / Toko", safeValue(bon.getMitraNama()), labelFont, valueFont, 1, surfaceBackground);
            addInfoCell(infoTable, "Tanggal Pemesanan", formatDate(bon.getTanggalPemesanan()), labelFont, valueFont, 1, surfaceBackground);
            addInfoCell(infoTable, "Tanggal Jatuh Tempo", bon.getPembayaran() != null ? formatDate(bon.getPembayaran().getTanggalJatuhTempo()) : "-", labelFont, valueFont, 1, surfaceBackground);
            addInfoCell(infoTable, "Tanggal Pengantaran", formatDeliveryDate(bon.getTanggalBerangkat()), labelFont, valueFont, 2, surfaceBackground);
            addInfoCell(infoTable, "Metode Pembayaran", bon.getPembayaran() != null ? safeValue(bon.getPembayaran().getMetodePembayaran()) : "-", labelFont, valueFont, 1, surfaceBackground);
            document.add(infoTable);

            document.add(createSectionTitle("RINCIAN ITEM BON", sectionFont));

            PdfPTable itemsTable = new PdfPTable(5);
            itemsTable.setWidthPercentage(100);
            itemsTable.setSpacingAfter(8f);
            itemsTable.setWidths(new float[]{1.8f, 1.6f, 1.2f, 1.4f, 1.5f});
            addHeaderCell(itemsTable, "Jenis Barang", labelFont, surfaceBackground);
            addHeaderCell(itemsTable, "Ukuran", labelFont, surfaceBackground);
            addHeaderCell(itemsTable, "Jumlah", labelFont, surfaceBackground);
            addHeaderCell(itemsTable, "Harga / Unit", labelFont, surfaceBackground);
            addHeaderCell(itemsTable, "Subtotal", labelFont, surfaceBackground);

            List<ItemPerjalanan> items = bon.getItems() != null ? bon.getItems() : List.of();
            if (items.isEmpty()) {
                PdfPCell emptyCell = new PdfPCell(new Phrase("Belum ada rincian item.", valueFont));
                emptyCell.setColspan(5);
                emptyCell.setPadding(12f);
                emptyCell.setHorizontalAlignment(Element.ALIGN_CENTER);
                emptyCell.setBackgroundColor(surfaceBackground);
                emptyCell.setBorderColor(new Color(220, 226, 232));
                itemsTable.addCell(emptyCell);
            } else {
                for (ItemPerjalanan item : items) {
                    addBodyCell(itemsTable, safeValue(resolveJenisBarang(item)), strongValueFont, Element.ALIGN_CENTER, surfaceBackground);
                    addBodyCell(itemsTable, safeValue(resolveUkuranBarang(item)), valueFont, Element.ALIGN_CENTER, surfaceBackground);
                    addBodyCell(itemsTable, formatUnit(item.getJumlahKirim()), valueFont, Element.ALIGN_CENTER, surfaceBackground);
                    addBodyCell(itemsTable, formatCurrency(item.getHargaSatuan()), valueFont, Element.ALIGN_RIGHT, surfaceBackground);
                    addBodyCell(itemsTable, formatCurrency(item.getTotalHarga()), strongValueFont, Element.ALIGN_RIGHT, surfaceBackground);
                }
            }
            document.add(itemsTable);

            PdfPTable totalHero = new PdfPTable(2);
            totalHero.setWidthPercentage(100);
            totalHero.setSpacingAfter(8f);
            totalHero.setWidths(new float[]{1.1f, 0.95f});

            long subtotalSebelumDiskon = calculateGrossTotal(bon);
            PdfPCell metaLeft = createCell(null, Rectangle.BOX, 8f, surfaceBackground);
            metaLeft.setBorderColor(new Color(226, 232, 240));
            metaLeft.addElement(createMetaLine("Subtotal", formatCurrency(subtotalSebelumDiskon),
                FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8, new Color(71, 85, 105)),
                FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, new Color(15, 23, 42))));
            metaLeft.addElement(createMetaLine("Diskon", formatCurrency(bon.getDiskon()),
                FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8, new Color(71, 85, 105)),
                FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, new Color(15, 23, 42))));
            totalHero.addCell(metaLeft);

            PdfPCell totalRight = createCell(null, Rectangle.BOX, 12f, new Color(39, 92, 122));
            totalRight.setBorderColor(new Color(39, 92, 122));
            totalRight.setHorizontalAlignment(Element.ALIGN_RIGHT);
            totalRight.setVerticalAlignment(Element.ALIGN_MIDDLE);
            Paragraph totalCaption = new Paragraph("TAGIHAN TOTAL", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, Color.WHITE));
            totalCaption.setAlignment(Element.ALIGN_RIGHT);
            totalCaption.setSpacingBefore(8f);
            totalCaption.setSpacingAfter(10f);
            totalRight.addElement(totalCaption);
            Paragraph totalValue = new Paragraph(formatCurrency(bon.getTotalHarga()), FontFactory.getFont(FontFactory.HELVETICA_BOLD, 19, Color.WHITE));
            totalValue.setAlignment(Element.ALIGN_RIGHT);
            totalValue.setSpacingAfter(4f);
            totalRight.addElement(totalValue);
            Paragraph totalUnit = new Paragraph(formatUnit(bon.getTotalUnit()), FontFactory.getFont(FontFactory.HELVETICA, 8, new Color(226, 232, 240)));
            totalUnit.setAlignment(Element.ALIGN_RIGHT);
            totalRight.addElement(totalUnit);
            totalHero.addCell(totalRight);
            document.add(totalHero);

            if (bon.getKeterangan() != null && !bon.getKeterangan().isBlank()) {
                document.add(createSectionTitle("KETERANGAN", sectionFont));
                PdfPCell notesCell = createCell(null, Rectangle.BOX, 11f, surfaceBackground);
                notesCell.setBorderColor(new Color(226, 232, 240));
                notesCell.addElement(new Paragraph(bon.getKeterangan(), valueFont));
                PdfPTable notesTable = new PdfPTable(1);
                notesTable.setWidthPercentage(100);
                notesTable.addCell(notesCell);
                notesTable.setSpacingAfter(8f);
                document.add(notesTable);
            }

            if (includeSignatures) {
                document.add(createSectionTitle("TANDA TANGAN", sectionFont));
                PdfPTable signatureTable = new PdfPTable(4);
                signatureTable.setWidthPercentage(100);
                signatureTable.setSpacingBefore(6f);
                signatureTable.setWidths(new float[]{1f, 1f, 1f, 1f});
                addSignatureCell(signatureTable, "TTD PENGIRIM", labelFont, valueFont, surfaceBackground);
                addSignatureCell(signatureTable, "TTD PENERIMA", labelFont, valueFont, surfaceBackground);
                addSignatureCell(signatureTable, "TTD PELUNASAN", labelFont, valueFont, surfaceBackground);
                addSignatureCell(signatureTable, "TTD HUTANG", labelFont, valueFont, surfaceBackground);
                document.add(signatureTable);
            }

            Paragraph footer = new Paragraph("Dokumen ini dibuat otomatis oleh Accounting Software.", subtitleFont);
            footer.setAlignment(Element.ALIGN_CENTER);
            footer.setSpacingBefore(18f);
            document.add(footer);

            document.close();
            return output.toByteArray();
        } catch (Exception e) {
            String cause = e.getMessage() != null && !e.getMessage().isBlank() ? ": " + e.getMessage() : "";
            throw new RuntimeException("Gagal membuat PDF invoice bon" + cause, e);
        }
    }

    private byte[] createMirroredLandscapePage(PdfReader leftReader, PdfReader rightReader, int pageNumber) {
        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Rectangle pageSize = PageSize.A4.rotate();
            Document document = new Document(pageSize, 18, 18, 18, 18);
            PdfWriter writer = PdfWriter.getInstance(document, output);
            document.open();

            PdfContentByte canvas = writer.getDirectContent();
            float margin = 18f;
            float slotGap = 10f;
            float usableWidth = pageSize.getWidth() - (margin * 2);
            float usableHeight = pageSize.getHeight() - (margin * 2);
            float slotWidth = (usableWidth - slotGap) / 2f;

            drawCutLine(canvas, pageSize.getWidth() / 2f, margin, pageSize.getHeight() - margin);

            if (pageNumber <= leftReader.getNumberOfPages()) {
                PdfImportedPage leftPage = writer.getImportedPage(leftReader, pageNumber);
                Rectangle leftSize = leftReader.getPageSize(pageNumber);
                float leftScale = Math.min(slotWidth / leftSize.getWidth(), usableHeight / leftSize.getHeight());
                float leftScaledWidth = leftSize.getWidth() * leftScale;
                float leftScaledHeight = leftSize.getHeight() * leftScale;
                float leftY = margin + ((usableHeight - leftScaledHeight) / 2f);
                float leftX = margin + ((slotWidth - leftScaledWidth) / 2f);
                canvas.addTemplate(leftPage, leftScale, 0, 0, leftScale, leftX, leftY);
            }

            if (pageNumber <= rightReader.getNumberOfPages()) {
                PdfImportedPage rightPage = writer.getImportedPage(rightReader, pageNumber);
                Rectangle rightSize = rightReader.getPageSize(pageNumber);
                float rightScale = Math.min(slotWidth / rightSize.getWidth(), usableHeight / rightSize.getHeight());
                float rightScaledWidth = rightSize.getWidth() * rightScale;
                float rightScaledHeight = rightSize.getHeight() * rightScale;
                float rightY = margin + ((usableHeight - rightScaledHeight) / 2f);
                float rightX = margin + slotWidth + slotGap + ((slotWidth - rightScaledWidth) / 2f);
                canvas.addTemplate(rightPage, rightScale, 0, 0, rightScale, rightX, rightY);
            }

            document.close();
            return output.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Gagal membuat halaman invoice landscape: " + e.getMessage(), e);
        }
    }

    private void drawCutLine(PdfContentByte canvas, float x, float yStart, float yEnd) {
        canvas.saveState();
        canvas.setLineWidth(1f);
        canvas.setColorStroke(new Color(180, 190, 200));
        float currentY = yStart;
        while (currentY < yEnd) {
            float nextY = Math.min(currentY + 6f, yEnd);
            canvas.moveTo(x, currentY);
            canvas.lineTo(x, nextY);
            currentY += 12f;
        }
        canvas.stroke();
        canvas.restoreState();
    }

    private String resolvePaymentStatus(Bon bon) {
        if ("DIBATALKAN".equalsIgnoreCase(bon.getPerjalananStatus())) {
            return "Dibatalkan";
        }
        if (bon.getPembayaran() != null && "Lunas".equalsIgnoreCase(bon.getPembayaran().getStatusPembayaran())
            && "TERVERIFIKASI".equalsIgnoreCase(bon.getPembayaran().getStatusVerifikasiPelunasan())) {
            return "Lunas";
        }
        if (bon.getPembayaran() != null && "Menunggu Verifikasi Pelunasan".equalsIgnoreCase(bon.getPembayaran().getStatusPembayaran())) {
            return "Menunggu Verifikasi Pelunasan";
        }
        return "";
    }

    private String resolveInvoiceStatus(Bon bon) {
        if (bon.getPembayaran() != null && "Lunas".equalsIgnoreCase(bon.getPembayaran().getStatusPembayaran())
            && "TERVERIFIKASI".equalsIgnoreCase(bon.getPembayaran().getStatusVerifikasiPelunasan())) {
            return "Lunas";
        }
        if (bon.getPembayaran() != null && "MENUNGGU_VERIFIKASI".equalsIgnoreCase(bon.getPembayaran().getStatusVerifikasiPelunasan())) {
            return "Menunggu Verifikasi Pelunasan";
        }
        return "";
    }

    private String resolvePrintedStatus(Bon bon) {
        return isLunasStatus(resolveInvoiceStatus(bon)) ? "Lunas" : "";
    }
}
