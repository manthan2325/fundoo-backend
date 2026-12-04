package org.example.batch;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.example.batch.dto.NoteExcelRow;
import org.springframework.batch.infrastructure.item.support.ListItemReader;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class ExcelNoteItemReader {

    private static final DataFormatter FORMATTER = new DataFormatter();

    private ExcelNoteItemReader() {
    }

    public static ListItemReader<NoteExcelRow> fromPath(Path filePath) throws IOException {
        if (filePath == null || !Files.exists(filePath)) {
            return new ListItemReader<>(List.of());
        }
        try (InputStream in = Files.newInputStream(filePath)) {
            return fromInputStream(in);
        }
    }

    public static ListItemReader<NoteExcelRow> fromInputStream(InputStream inputStream) throws IOException {
        List<NoteExcelRow> rows = new ArrayList<>();
        try (Workbook workbook = WorkbookFactory.create(inputStream)) {
            Sheet sheet = workbook.getNumberOfSheets() > 0 ? workbook.getSheetAt(0) : null;
            if (sheet == null) {
                return new ListItemReader<>(rows);
            }
            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) {
                    continue;
                }
                String title = cellString(row.getCell(0));
                String description = cellString(row.getCell(1));
                String ownerEmail = cellString(row.getCell(2));
                boolean pinned = Boolean.parseBoolean(cellString(row.getCell(3)));
                boolean archived = Boolean.parseBoolean(cellString(row.getCell(4)));

                rows.add(new NoteExcelRow(title, description, ownerEmail, pinned, archived));
            }
        }
        return new ListItemReader<>(rows);
    }

    private static String cellString(Cell cell) {
        if (cell == null) {
            return "";
        }
        return FORMATTER.formatCellValue(cell).trim();
    }
}
