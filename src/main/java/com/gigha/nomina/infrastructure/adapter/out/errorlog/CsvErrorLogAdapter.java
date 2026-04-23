package com.gigha.nomina.infrastructure.adapter.out.errorlog;

import com.gigha.nomina.domain.model.OvertimeCsvRow;
import com.gigha.nomina.domain.port.ErrorLogPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

@Component
public class CsvErrorLogAdapter implements ErrorLogPort {

    private static final Logger log = LoggerFactory.getLogger(CsvErrorLogAdapter.class);

    @Value("${app.batch.output-dir:output/}")
    private String outputDir;

    private final AtomicReference<String> currentFile = new AtomicReference<>();

    @Override
    public void log(OvertimeCsvRow row, List<String> errors) {
        String filePath = resolveFilePath();
        if (filePath == null) return;

        try (PrintWriter pw = new PrintWriter(new FileWriter(filePath, true))) {
            String errorStr = String.join(" | ", errors);
            pw.printf("\"%s\",\"%s\",\"%s\",\"%s\",\"%s\"%n",
                    esc(row.getEmployeeDoc()),
                    esc(row.getOvertimeType()),
                    esc(row.getHoursAmount()),
                    esc(row.getReportDate()),
                    esc(errorStr));
        } catch (IOException e) {
            log.error("No se pudo escribir en el log de errores: {}", filePath, e);
        }
    }

    private String resolveFilePath() {
        return currentFile.updateAndGet(existing -> {
            if (existing != null) return existing;
            String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
            String path = outputDir + "errores_" + timestamp + ".csv";
            try {
                Files.createDirectories(Paths.get(outputDir));
                try (PrintWriter header = new PrintWriter(new FileWriter(path, false))) {
                    header.println("documento,tipo_he,cantidad_horas,fecha_reporte,errores");
                }
            } catch (IOException e) {
                log.error("No se pudo crear el archivo de errores: {}", path, e);
                return null;
            }
            log.info("Archivo de errores: {}", path);
            return path;
        });
    }

    public void reset() {
        currentFile.set(null);
    }

    private String esc(String s) {
        return s == null ? "" : s.replace("\"", "\"\"");
    }
}