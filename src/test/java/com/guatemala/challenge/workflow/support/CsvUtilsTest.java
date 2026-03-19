package com.guatemala.challenge.workflow.support;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CsvUtilsTest {

    @TempDir
    Path temporaryFolder;

    @Test
    void filterOutRole_removesAdministradorRows() {
        List<String[]> rows = List.of(
                new String[]{"id", "name", "role"},
                new String[]{"1", "Ana", "Administrador"},
                new String[]{"2", "Luis", "Operador"},
                new String[]{"3", "Eva", "Administrador"}
        );

        List<String[]> filtered = CsvUtils.filterOutRole(rows, "Administrador");

        assertEquals(1, CsvUtils.countDataRows(filtered));
        assertEquals("Operador", filtered.get(1)[2]);
    }

    @Test
    void combineAndCompare_ignoreOrderButKeepCardinality() {
        List<String[]> a = List.of(
                new String[]{"id", "name", "role"},
                new String[]{"1", "Ana", "Operador"},
                new String[]{"2", "Luis", "Analista"}
        );
        List<String[]> b = List.of(
                new String[]{"id", "name", "role"},
                new String[]{"3", "Eva", "Administrador"}
        );

        List<String[]> consolidated = CsvUtils.combineWithSingleHeader(a, b);
        List<String[]> sameDataDifferentOrder = List.of(
                new String[]{"id", "name", "role"},
                new String[]{"3", "Eva", "Administrador"},
                new String[]{"2", "Luis", "Analista"},
                new String[]{"1", "Ana", "Operador"}
        );

        assertTrue(CsvUtils.sameDataIgnoringOrder(consolidated, sameDataDifferentOrder));

        List<String[]> missingRow = List.of(
                new String[]{"id", "name", "role"},
                new String[]{"3", "Eva", "Administrador"},
                new String[]{"2", "Luis", "Analista"}
        );

        assertFalse(CsvUtils.sameDataIgnoringOrder(consolidated, missingRow));
    }

    @Test
    void filterOutRole_withAccentsAndSpecialCharactersInName_preservesFieldValues() {
        List<String[]> rows = List.of(
                new String[]{"id", "name", "role"},
                new String[]{"1", "María, García", "Administrador"},
                new String[]{"2", "José \"Pepe\" Sánchez", "Operador"},
                new String[]{"3", "Señor Pérez & Cía", "Analista"}
        );

        List<String[]> filtered = CsvUtils.filterOutRole(rows, "Administrador");

        assertEquals(2, CsvUtils.countDataRows(filtered));
        assertEquals("José \"Pepe\" Sánchez", filtered.get(1)[1]);
        assertEquals("Señor Pérez & Cía", filtered.get(2)[1]);
    }

    @Test
    void filterOutRole_roleMatchingIsCaseInsensitive() {
        List<String[]> rows = List.of(
                new String[]{"id", "name", "role"},
                new String[]{"1", "Carlos", "administrador"},
                new String[]{"2", "Ana", "ADMINISTRADOR"},
                new String[]{"3", "Luis", "Operador"}
        );

        List<String[]> filtered = CsvUtils.filterOutRole(rows, "Administrador");

        assertEquals(1, CsvUtils.countDataRows(filtered));
        assertEquals("Operador", filtered.get(1)[2]);
    }

    @Test
    void writeAndRead_roundtripPreservesAccentsCommasAndQuotes() throws IOException {
        List<String[]> rows = List.of(
                new String[]{"id", "name", "role"},
                new String[]{"1", "María, García", "Operador"},
                new String[]{"2", "José \"Pepe\" Sánchez", "Analista"},
                new String[]{"3", "Ñoño O'Brien", "Editor"}
        );

        Path csvFile = temporaryFolder.resolve("special-chars.csv");
        CsvUtils.writeAll(csvFile, rows);
        List<String[]> restoredRows = CsvUtils.readAll(csvFile);

        assertTrue(CsvUtils.sameDataIgnoringOrder(rows, restoredRows));
    }

    @Test
    void writeAndRead_roundtripPreservesUnicodeAccents() throws IOException {
        List<String[]> rows = List.of(
                new String[]{"id", "name", "role"},
                new String[]{"1", "Ángel Martínez", "Operador"},
                new String[]{"2", "Zürich Böhm", "Analista"},
                new String[]{"3", "François Lefèvre", "Editor"}
        );

        Path csvFile = temporaryFolder.resolve("unicode-accents.csv");
        CsvUtils.writeAll(csvFile, rows);
        List<String[]> restoredRows = CsvUtils.readAll(csvFile);

        assertEquals(CsvUtils.countDataRows(rows), CsvUtils.countDataRows(restoredRows));
        assertTrue(CsvUtils.sameDataIgnoringOrder(rows, restoredRows));
    }
}
