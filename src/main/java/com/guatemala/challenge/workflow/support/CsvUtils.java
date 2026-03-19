package com.guatemala.challenge.workflow.support;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.CSVRecord;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

public final class CsvUtils {
    private static final CSVFormat CSV_FORMAT = CSVFormat.DEFAULT;

    private CsvUtils() {
    }

    public static List<String[]> readAll(Path path) throws IOException {
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8);
             CSVParser parser = CSV_FORMAT.parse(reader)) {
            List<String[]> rows = new ArrayList<>();
            for (CSVRecord record : parser) {
                rows.add(toStringArray(record));
            }
            return rows;
        } catch (Exception readException) {
            throw new IOException("No se pudo leer CSV: " + path, readException);
        }
    }

    public static void writeAll(Path path, List<String[]> rows) throws IOException {
        Files.createDirectories(path.getParent());
        try (Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8);
             CSVPrinter printer = new CSVPrinter(writer, CSV_FORMAT)) {
            for (String[] row : rows) {
                printer.printRecord((Object[]) row);
            }
            printer.flush();
        }
    }

    public static int countDataRows(List<String[]> rows) {
        return Math.max(0, rows.size() - 1);
    }

    public static List<String[]> filterOutRole(List<String[]> rows, String roleToExclude) {
        if (rows.isEmpty()) {
            return rows;
        }
        int roleColumnIndex = findColumnIndex(rows.getFirst(), "role");
        if (roleColumnIndex < 0) {
            throw new IllegalStateException("No existe columna role en CSV");
        }

        List<String[]> filteredRows = new ArrayList<>();
        filteredRows.add(rows.getFirst());
        for (int i = 1; i < rows.size(); i++) {
            String[] row = rows.get(i);
            String role = safeValue(row, roleColumnIndex);
            if (!roleToExclude.equalsIgnoreCase(role.trim())) {
                filteredRows.add(row);
            }
        }
        return filteredRows;
    }

    public static List<String[]> combineWithSingleHeader(List<String[]> firstFile, List<String[]> secondFile) {
        if (firstFile.isEmpty()) {
            throw new IllegalArgumentException("firstFile no puede estar vacio");
        }
        if (secondFile.isEmpty()) {
            throw new IllegalArgumentException("secondFile no puede estar vacio");
        }

        String[] firstFileHeader = firstFile.getFirst();
        String[] secondFileHeader = secondFile.getFirst();
        if (!Arrays.equals(firstFileHeader, secondFileHeader)) {
            throw new IllegalStateException("Los encabezados no coinciden");
        }

        List<String[]> combinedRows = new ArrayList<>();
        combinedRows.add(firstFileHeader);
        combinedRows.addAll(firstFile.subList(1, firstFile.size()));
        combinedRows.addAll(secondFile.subList(1, secondFile.size()));
        return combinedRows;
    }

    public static boolean sameDataIgnoringOrder(List<String[]> expected, List<String[]> actual) {
        if (expected.isEmpty() || actual.isEmpty()) {
            return false;
        }
        String[] expectedHeader = expected.getFirst();
        String[] actualHeader = actual.getFirst();
        if (!Arrays.equals(expectedHeader, actualHeader)) {
            return false;
        }

        Map<String, Integer> expectedRowFrequency = buildRowFrequencyMap(expected.subList(1, expected.size()));
        Map<String, Integer> actualRowFrequency = buildRowFrequencyMap(actual.subList(1, actual.size()));
        return Objects.equals(expectedRowFrequency, actualRowFrequency);
    }

    private static Map<String, Integer> buildRowFrequencyMap(List<String[]> rows) {
        Map<String, Integer> rowFrequencyMap = new HashMap<>();
        for (String[] row : rows) {
            String rowKey = String.join("\u001F", normalizeRow(row));
            rowFrequencyMap.merge(rowKey, 1, Integer::sum);
        }
        return rowFrequencyMap;
    }

    private static String[] normalizeRow(String[] row) {
        String[] normalizedValues = new String[row.length];
        for (int i = 0; i < row.length; i++) {
            normalizedValues[i] = safeValue(row, i).trim().toLowerCase(Locale.ROOT);
        }
        return normalizedValues;
    }

    private static int findColumnIndex(String[] header, String columnName) {
        for (int i = 0; i < header.length; i++) {
            if (columnName.equalsIgnoreCase(header[i].trim())) {
                return i;
            }
        }
        return -1;
    }

    private static String safeValue(String[] row, int columnIndex) {
        if (columnIndex < 0 || columnIndex >= row.length) {
            return "";
        }
        return row[columnIndex] == null ? "" : row[columnIndex];
    }

    private static String[] toStringArray(CSVRecord record) {
        String[] row = new String[record.size()];
        for (int i = 0; i < record.size(); i++) {
            row[i] = record.get(i);
        }
        return row;
    }
}
