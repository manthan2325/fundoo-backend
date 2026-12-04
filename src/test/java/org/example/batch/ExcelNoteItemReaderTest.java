package org.example.batch;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.example.batch.dto.NoteExcelRow;
import org.junit.jupiter.api.Test;
import org.springframework.batch.infrastructure.item.support.ListItemReader;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;

import static org.junit.jupiter.api.Assertions.*;

class ExcelNoteItemReaderTest {

    @Test
    void readsRowsFromExcelWorkbookAndSkipsHeader() throws Exception {
        byte[] xlsxBytes;
        try (XSSFWorkbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Notes");
            Row header = sheet.createRow(0);
            header.createCell(0).setCellValue("title");
            header.createCell(1).setCellValue("description");
            header.createCell(2).setCellValue("ownerEmail");
            header.createCell(3).setCellValue("pinned");
            header.createCell(4).setCellValue("archived");

            Row row1 = sheet.createRow(1);
            row1.createCell(0).setCellValue("Grocery");
            row1.createCell(1).setCellValue("Milk and eggs");
            row1.createCell(2).setCellValue("rohan@example.com");
            row1.createCell(3).setCellValue("true");
            row1.createCell(4).setCellValue("false");

            workbook.write(out);
            xlsxBytes = out.toByteArray();
        }

        ListItemReader<NoteExcelRow> reader =
                ExcelNoteItemReader.fromInputStream(new ByteArrayInputStream(xlsxBytes));

        NoteExcelRow parsed = reader.read();
        assertNotNull(parsed);
        assertEquals("Grocery", parsed.title());
        assertEquals("Milk and eggs", parsed.description());
        assertEquals("rohan@example.com", parsed.ownerEmail());
        assertTrue(parsed.pinned());
        assertFalse(parsed.archived());
        assertNull(reader.read());
    }
}
