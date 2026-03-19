package com.guatemala.challenge.workflow.service;

import com.guatemala.challenge.config.BotConfig;
import com.guatemala.challenge.workflow.support.CsvUtils;
import com.guatemala.challenge.workflow.support.RpaLogger;

import java.io.IOException;
import java.util.List;

public class CsvArtifactService {
    private final BotConfig config;
    private final RpaLogger logger;

    public CsvArtifactService(BotConfig config, RpaLogger logger) {
        this.config = config;
        this.logger = logger;
    }

    public List<String[]> readOriginalUsers() throws IOException {
        List<String[]> original = CsvUtils.readAll(config.usersCsv());
        assertRowCount("users.csv", original, 15);
        return original;
    }

    public List<String[]> createFilteredUsers(List<String[]> original) throws IOException {
        List<String[]> filtered = CsvUtils.filterOutRole(original, "Administrador");
        CsvUtils.writeAll(config.filteredUsersCsv(), filtered);
        List<String[]> saved = CsvUtils.readAll(config.filteredUsersCsv());
        assertRowCount("filtered_users.csv", saved, 12);
        return saved;
    }

    public List<String[]> readAdminUsersExport() throws IOException {
        List<String[]> adminRows = CsvUtils.readAll(config.adminUsersCsv());
        assertRowCount("users_administrador.csv", adminRows, 3);
        return adminRows;
    }

    public List<String[]> createConsolidatedUsers(List<String[]> filtered, List<String[]> admins) throws IOException {
        List<String[]> consolidated = CsvUtils.combineWithSingleHeader(filtered, admins);
        CsvUtils.writeAll(config.consolidatedUsersCsv(), consolidated);
        List<String[]> saved = CsvUtils.readAll(config.consolidatedUsersCsv());
        assertRowCount("consolidated_users.csv", saved, 15);
        return saved;
    }

    public void validateConsolidatedMatchesOriginal(List<String[]> original, List<String[]> consolidated) {
        boolean same = CsvUtils.sameDataIgnoringOrder(original, consolidated);
        if (!same) {
            throw new IllegalStateException("La validacion de consolidado fallo: faltan o sobran filas");
        }
        logger.info("Validacion correcta: sin faltantes ni duplicados");
    }

    private void assertRowCount(String fileName, List<String[]> rows, int expected) {
        int actual = CsvUtils.countDataRows(rows);
        if (actual != expected) {
            throw new IllegalStateException(fileName + " tiene " + actual + " filas, esperado " + expected);
        }
        logger.info(fileName + " contiene " + actual + " filas de datos");
    }
}


