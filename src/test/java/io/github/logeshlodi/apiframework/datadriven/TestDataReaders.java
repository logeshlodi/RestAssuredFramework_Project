package io.github.logeshlodi.apiframework.datadriven;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Turns JSON, CSV and Excel test-data files into TestNG {@code Object[][]} rows.
 * Each row is {@code {userId, expectedName}}.
 */
final class TestDataReaders {

    private TestDataReaders() {
    }

    static Object[][] fromJson(String resource) throws IOException {
        try (InputStream in = open(resource)) {
            List<Map<String, String>> rows = new ObjectMapper().readValue(in, new TypeReference<>() { });
            return rows.stream()
                    .map(row -> new Object[] { row.get("id"), row.get("name") })
                    .toArray(Object[][]::new);
        }
    }

    static Object[][] fromCsv(String resource) throws IOException {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(open(resource), StandardCharsets.UTF_8))) {
            return reader.lines()
                    .skip(1) // header row
                    .filter(line -> !line.isBlank())
                    .map(line -> line.split(",", 2))
                    .map(cells -> new Object[] { cells[0].trim(), cells[1].trim() })
                    .toArray(Object[][]::new);
        }
    }

    static Object[][] fromExcel(String resource) throws IOException {
        DataFormatter formatter = new DataFormatter(); // reads every cell as the text Excel shows
        List<Object[]> rows = new ArrayList<>();
        try (InputStream in = open(resource); Workbook workbook = WorkbookFactory.create(in)) {
            Sheet sheet = workbook.getSheetAt(0);
            for (Row row : sheet) {
                if (row.getRowNum() == 0) {
                    continue; // header row
                }
                rows.add(new Object[] { formatter.formatCellValue(row.getCell(0)), formatter.formatCellValue(row.getCell(1)) });
            }
        }
        return rows.toArray(Object[][]::new);
    }

    private static InputStream open(String resource) throws IOException {
        InputStream in = TestDataReaders.class.getResourceAsStream(resource);
        if (in == null) {
            throw new IOException("Test data file not found on the classpath: " + resource);
        }
        return in;
    }
}
