package com.unpam.perpustakaan.util;

import javax.swing.table.TableModel;
import javax.xml.stream.XMLOutputFactory;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamWriter;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** Menulis workbook XLSX sebagai arsip ZIP yang berisi dokumen XML. */
public final class ExcelExporter {
    private static final String SPREADSHEET_NS = "http://schemas.openxmlformats.org/spreadsheetml/2006/main";
    private static final String DOCUMENT_REL_NS = "http://schemas.openxmlformats.org/officeDocument/2006/relationships";
    private static final String PACKAGE_REL_NS = "http://schemas.openxmlformats.org/package/2006/relationships";
    private static final String CONTENT_TYPE = "application/vnd.openxmlformats-officedocument.spreadsheetml.";
    private static final LocalDate EXCEL_EPOCH = LocalDate.of(1899, 12, 31);
    private static final LocalDate EXCEL_LEAP_DAY_CUTOFF = LocalDate.of(1900, 3, 1);
    private static final Pattern INVALID_XML_CHARACTERS =
            Pattern.compile("[\\x00-\\x08\\x0B\\x0C\\x0E-\\x1F\\uFFFE\\uFFFF]");
    private static final Pattern EXCEL_ESCAPE_PREFIX = Pattern.compile("_(?=x[0-9a-fA-F]{4}_)");

    private ExcelExporter() {}

    public record Sheet(String name, List<String> headers, List<List<Object>> rows) {
        public static Sheet fromTable(String name, TableModel model) {
            List<String> headers = new ArrayList<>();
            List<List<Object>> rows = new ArrayList<>();
            for (int col = 0; col < model.getColumnCount(); col++) {
                headers.add(model.getColumnName(col));
            }
            for (int row = 0; row < model.getRowCount(); row++) {
                List<Object> values = new ArrayList<>();
                for (int col = 0; col < headers.size(); col++) {
                    values.add(model.getValueAt(row, col));
                }
                rows.add(values);
            }
            return new Sheet(name, headers, rows);
        }
    }

    public static void write(Path target, boolean replaceExisting, List<Sheet> sheets) throws IOException {
        Path destination = target.toAbsolutePath();
        Path temp = Files.createTempFile(destination.getParent(), "perpustakaan-", ".tmp");
        try {
            try (ZipOutputStream archive = new ZipOutputStream(Files.newOutputStream(temp))) {
                writePackage(archive, sheets);
            } catch (XMLStreamException e) {
                throw new IOException("Gagal membuat XML untuk workbook.", e);
            }
            if (replaceExisting) {
                Files.move(temp, destination, StandardCopyOption.REPLACE_EXISTING);
            } else {
                Files.move(temp, destination);
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    private static void writePackage(ZipOutputStream archive, List<Sheet> sheets) throws IOException, XMLStreamException {
        StringBuilder types = new StringBuilder("""
                <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
                  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
                  <Default Extension="xml" ContentType="application/xml"/>
                  <Override PartName="/xl/workbook.xml" ContentType="%ssheet.main+xml"/>
                  <Override PartName="/xl/styles.xml" ContentType="%sstyles+xml"/>
                """.formatted(CONTENT_TYPE, CONTENT_TYPE));
        StringBuilder workbookRels = new StringBuilder("<Relationships xmlns=\"" + PACKAGE_REL_NS + "\">");
        workbookRels.append(relationship("styles", "styles", "styles.xml"));
        for (int i = 1; i <= sheets.size(); i++) {
            String part = "worksheets/sheet" + i + ".xml";
            types.append("<Override PartName=\"/xl/").append(part)
                    .append("\" ContentType=\"").append(CONTENT_TYPE).append("worksheet+xml\"/>");
            workbookRels.append(relationship("rId" + i, "worksheet", part));
        }
        putText(archive, "[Content_Types].xml", types.append("</Types>").toString());
        putText(archive, "_rels/.rels", "<Relationships xmlns=\"" + PACKAGE_REL_NS + "\">"
                + relationship("rId1", "officeDocument", "xl/workbook.xml") + "</Relationships>");
        putText(archive, "xl/_rels/workbook.xml.rels", workbookRels.append("</Relationships>").toString());
        putText(archive, "xl/styles.xml", STYLES);

        XMLOutputFactory factory = XMLOutputFactory.newFactory();
        XMLStreamWriter workbook = startPart(archive, factory, "xl/workbook.xml", "workbook");
        workbook.writeNamespace("r", DOCUMENT_REL_NS);
        workbook.writeStartElement("bookViews");
        workbook.writeEmptyElement("workbookView");
        workbook.writeEndElement();
        workbook.writeStartElement("sheets");
        for (int i = 1; i <= sheets.size(); i++) {
            workbook.writeEmptyElement("sheet");
            workbook.writeAttribute("name", sheets.get(i - 1).name());
            workbook.writeAttribute("sheetId", Integer.toString(i));
            workbook.writeAttribute("r", DOCUMENT_REL_NS, "id", "rId" + i);
        }
        workbook.writeEndElement();
        finishPart(archive, workbook);

        for (int i = 1; i <= sheets.size(); i++) {
            writeSheet(archive, factory, i, sheets.get(i - 1));
        }
    }

    private static void writeSheet(ZipOutputStream archive, XMLOutputFactory factory, int id, Sheet sheet)
            throws IOException, XMLStreamException {
        if (sheet.rows().size() > 1_048_575) {
            throw new IOException("Jumlah baris melebihi batas Excel pada sheet " + sheet.name() + ".");
        }
        XMLStreamWriter xml = startPart(archive, factory, "xl/worksheets/sheet" + id + ".xml", "worksheet");
        xml.writeStartElement("sheetViews");
        xml.writeStartElement("sheetView");
        xml.writeAttribute("workbookViewId", "0");
        xml.writeEmptyElement("pane");
        xml.writeAttribute("ySplit", "1");
        xml.writeAttribute("topLeftCell", "A2");
        xml.writeAttribute("activePane", "bottomLeft");
        xml.writeAttribute("state", "frozen");
        xml.writeEndElement();
        xml.writeEndElement();

        xml.writeStartElement("cols");
        for (int col = 0; col < sheet.headers().size(); col++) {
            int width = Math.max(14, sheet.headers().get(col).length() + 5);
            for (List<Object> row : sheet.rows()) {
                Object value = row.get(col);
                if (value != null) width = Math.max(width, value.toString().length() + 3);
            }
            xml.writeEmptyElement("col");
            xml.writeAttribute("min", Integer.toString(col + 1));
            xml.writeAttribute("max", Integer.toString(col + 1));
            xml.writeAttribute("width", Integer.toString(Math.min(width, 55)));
            xml.writeAttribute("customWidth", "1");
        }
        xml.writeEndElement();

        xml.writeStartElement("sheetData");
        writeRow(xml, 1, sheet.headers(), true);
        for (int i = 0; i < sheet.rows().size(); i++) {
            writeRow(xml, i + 2, sheet.rows().get(i), false);
        }
        xml.writeEndElement();
        xml.writeEmptyElement("autoFilter");
        xml.writeAttribute("ref", "A1:" + columnName(sheet.headers().size()) + (sheet.rows().size() + 1));
        finishPart(archive, xml);
    }

    private static void writeRow(XMLStreamWriter xml, int row, List<?> values, boolean header)
            throws XMLStreamException, IOException {
        xml.writeStartElement("row");
        xml.writeAttribute("r", Integer.toString(row));
        for (int col = 0; col < values.size(); col++) {
            Object value = values.get(col);
            if (value == null) continue;
            xml.writeStartElement("c");
            xml.writeAttribute("r", columnName(col + 1) + row);
            if (value instanceof BigDecimal amount) {
                writeNumber(xml, amount.toPlainString(), "4");
            } else if (value instanceof Number number) {
                writeNumber(xml, number.toString(), null);
            } else if (value instanceof LocalDate date && date.isAfter(EXCEL_EPOCH)) {
                writeNumber(xml, Long.toString(excelDay(date)), "2");
            } else if (value instanceof LocalDateTime time && time.toLocalDate().isAfter(EXCEL_EPOCH)) {
                double serial = excelDay(time.toLocalDate()) + time.toLocalTime().toNanoOfDay() / 86_400_000_000_000.0;
                writeNumber(xml, Double.toString(serial), "3");
            } else {
                if (header) xml.writeAttribute("s", "1");
                writeTextCell(xml, value.toString());
            }
            xml.writeEndElement();
        }
        xml.writeEndElement();
    }

    private static void writeNumber(XMLStreamWriter xml, String number, String style) throws XMLStreamException {
        if (style != null) xml.writeAttribute("s", style);
        xml.writeStartElement("v");
        xml.writeCharacters(number);
        xml.writeEndElement();
    }

    private static void writeTextCell(XMLStreamWriter xml, String value) throws XMLStreamException, IOException {
        if (value.length() > 32_767) {
            throw new IOException("Salah satu sel melebihi batas 32.767 karakter di Excel.");
        }
        // Kode anggota, NIM/NIK, dan nomor HP harus tetap bertipe teks.
        xml.writeAttribute("t", "inlineStr");
        xml.writeStartElement("is");
        xml.writeStartElement("t");
        xml.writeAttribute("xml", "http://www.w3.org/XML/1998/namespace", "space", "preserve");
        String sanitized = INVALID_XML_CHARACTERS.matcher(value).replaceAll("\uFFFD");
        String escaped = EXCEL_ESCAPE_PREFIX.matcher(sanitized).replaceAll("_x005F_");
        xml.writeCharacters(escaped.replace("\r", "_x000D_"));
        xml.writeEndElement();
        xml.writeEndElement();
    }

    private static long excelDay(LocalDate date) {
        // Excel menghitung 29 Februari 1900 sebagai satu hari tambahan.
        return ChronoUnit.DAYS.between(EXCEL_EPOCH, date) + (date.isBefore(EXCEL_LEAP_DAY_CUTOFF) ? 0 : 1);
    }

    private static String columnName(int column) {
        StringBuilder name = new StringBuilder();
        for (int index = column - 1; index >= 0; index = index / 26 - 1) {
            name.append((char) ('A' + index % 26));
        }
        return name.reverse().toString();
    }

    private static String relationship(String id, String type, String target) {
        return "<Relationship Id=\"" + id + "\" Type=\"" + DOCUMENT_REL_NS + "/" + type + "\" Target=\"" + target + "\"/>";
    }

    private static XMLStreamWriter startPart(ZipOutputStream archive, XMLOutputFactory factory, String path, String root)
            throws IOException, XMLStreamException {
        archive.putNextEntry(new ZipEntry(path));
        XMLStreamWriter xml = factory.createXMLStreamWriter(archive, "UTF-8");
        xml.writeStartDocument("UTF-8", "1.0");
        xml.writeStartElement(root);
        xml.writeDefaultNamespace(SPREADSHEET_NS);
        return xml;
    }

    private static void finishPart(ZipOutputStream archive, XMLStreamWriter xml) throws IOException, XMLStreamException {
        xml.writeEndElement();
        xml.writeEndDocument();
        xml.flush();
        archive.closeEntry();
    }

    private static void putText(ZipOutputStream archive, String path, String text) throws IOException {
        archive.putNextEntry(new ZipEntry(path));
        archive.write(text.getBytes(StandardCharsets.UTF_8));
        archive.closeEntry();
    }

    private static final String STYLES = """
            <styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
              <numFmts count="2">
                <numFmt numFmtId="164" formatCode="dd mmm yyyy"/>
                <numFmt numFmtId="165" formatCode="dd mmm yyyy hh:mm"/>
              </numFmts>
              <fonts count="2">
                <font><sz val="11"/><name val="Calibri"/></font>
                <font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>
              </fonts>
              <fills count="3">
                <fill><patternFill patternType="none"/></fill>
                <fill><patternFill patternType="gray125"/></fill>
                <fill><patternFill patternType="solid"><fgColor rgb="FF182642"/><bgColor indexed="64"/></patternFill></fill>
              </fills>
              <borders count="1"><border><left/><right/><top/><bottom/><diagonal/></border></borders>
              <cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
              <cellXfs count="5">
                <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
                <xf numFmtId="0" fontId="1" fillId="2" borderId="0" xfId="0" applyFont="1" applyFill="1"/>
                <xf numFmtId="164" fontId="0" fillId="0" borderId="0" xfId="0" applyNumberFormat="1"/>
                <xf numFmtId="165" fontId="0" fillId="0" borderId="0" xfId="0" applyNumberFormat="1"/>
                <xf numFmtId="4" fontId="0" fillId="0" borderId="0" xfId="0" applyNumberFormat="1"/>
              </cellXfs>
              <cellStyles count="1"><cellStyle name="Normal" xfId="0" builtinId="0"/></cellStyles>
            </styleSheet>
            """;
}
