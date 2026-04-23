package com.gigha.nomina.infrastructure.adapter.in.api;

import com.gigha.nomina.application.OvertimeApplicationService;
import com.gigha.nomina.application.dto.OvertimeProcessResponse;
import com.gigha.nomina.application.dto.ServiceStatusResponse;
import com.gigha.nomina.domain.model.OvertimeEntry;
import com.gigha.nomina.domain.model.RejectedOvertimeEntry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobParameters;
import org.springframework.batch.core.JobParametersBuilder;
import org.springframework.batch.core.explore.JobExplorer;
import org.springframework.batch.core.launch.support.TaskExecutorJobLauncher;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/overtime")
public class OvertimeController {

    private static final Logger log = LoggerFactory.getLogger(OvertimeController.class);

    private final OvertimeApplicationService overtimeService;
    private final TaskExecutorJobLauncher asyncJobLauncher;
    private final Job processOvertimeJob;
    private final JobExplorer jobExplorer;

    public OvertimeController(OvertimeApplicationService overtimeService,
                              TaskExecutorJobLauncher asyncJobLauncher,
                              Job processOvertimeJob,
                              JobExplorer jobExplorer) {
        this.overtimeService = overtimeService;
        this.asyncJobLauncher = asyncJobLauncher;
        this.processOvertimeJob = processOvertimeJob;
        this.jobExplorer = jobExplorer;
    }

    /**
     * Procesamiento síncrono (pequeños volúmenes / testing).
     */
    @PostMapping("/process")
    public ResponseEntity<OvertimeProcessResponse> process(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            return ResponseEntity.badRequest().build();
        }
        try {
            return ResponseEntity.ok(overtimeService.processFile(file));
        } catch (IOException e) {
            log.error("Error al leer el archivo CSV", e);
            return ResponseEntity.internalServerError().body(null);
        }
    }

    /**
     * Procesamiento asíncrono con Spring Batch (cientos de miles de registros).
     * Devuelve el jobId de inmediato — el Job corre en background.
     */
    @PostMapping("/batch")
    public ResponseEntity<Map<String, Object>> launchBatch(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            return ResponseEntity.badRequest().build();
        }
        try {
            Path tempFile = Files.createTempFile("overtime_", ".csv");
            file.transferTo(tempFile);

            JobParameters params = new JobParametersBuilder()
                    .addString("filePath", tempFile.toAbsolutePath().toString())
                    .addLong("timestamp", System.currentTimeMillis())   // unicidad por ejecución
                    .toJobParameters();

            JobExecution execution = asyncJobLauncher.run(processOvertimeJob, params);
            return ResponseEntity.accepted().body(Map.of(
                    "jobId", execution.getJobId(),
                    "status", execution.getStatus().name()
            ));
        } catch (Exception e) {
            log.error("Error al lanzar el Job de Batch", e);
            return ResponseEntity.internalServerError().body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * Consulta el estado de un Job Batch por su ID.
     */
    @GetMapping("/batch/{jobId}")
    public ResponseEntity<Map<String, Object>> getBatchStatus(@PathVariable Long jobId) {
        JobExecution execution = jobExplorer.getJobExecution(jobId);
        if (execution == null) {
            return ResponseEntity.notFound().build();
        }
        BatchStatus status = execution.getStatus();
        Map<String, Object> response = Map.of(
                "jobId", jobId,
                "status", status.name(),
                "startTime", String.valueOf(execution.getStartTime()),
                "endTime", String.valueOf(execution.getEndTime()),
                "exitCode", execution.getExitStatus().getExitCode()
        );
        return ResponseEntity.ok(response);
    }

    @GetMapping("/clean")
    public ResponseEntity<List<OvertimeEntry>> getCleanEntries() {
        return ResponseEntity.ok(overtimeService.findAllValid());
    }

    @GetMapping("/rejected")
    public ResponseEntity<List<RejectedOvertimeEntry>> getRejectedEntries() {
        return ResponseEntity.ok(overtimeService.findAllRejected());
    }

    @GetMapping("/status")
    public ResponseEntity<ServiceStatusResponse> status() {
        return ResponseEntity.ok(overtimeService.getStatus());
    }
}
