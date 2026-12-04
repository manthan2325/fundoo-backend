package org.example.controller;

import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.job.parameters.JobParameters;
import org.springframework.batch.core.job.parameters.JobParametersBuilder;
import org.springframework.batch.core.launch.JobOperator;
import org.springframework.batch.core.repository.explore.JobExplorer;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

@RestController
@RequestMapping("/api/batch")
public class BatchController {

    private final JobOperator jobOperator;
    private final JobExplorer jobExplorer;
    private final Job importNotesJob;

    public BatchController(JobOperator jobOperator,
                           JobExplorer jobExplorer,
                           Job importNotesJob) {
        this.jobOperator = jobOperator;
        this.jobExplorer = jobExplorer;
        this.importNotesJob = importNotesJob;
    }

    @PostMapping("/notes/import")
    public ResponseEntity<Map<String, Object>> importNotes(
            @RequestParam("file") MultipartFile file) throws Exception {
        if (file == null || file.isEmpty()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Excel file is required"));
        }

        Path tempFile = Files.createTempFile("fundoo-notes-import-", ".xlsx");
        try {
            file.transferTo(tempFile);
            JobParameters params = new JobParametersBuilder()
                    .addString("filePath", tempFile.toAbsolutePath().toString())
                    .addLong("timestamp", System.currentTimeMillis())
                    .toJobParameters();

            JobExecution execution = jobOperator.start(importNotesJob, params);

            return ResponseEntity.status(HttpStatus.ACCEPTED).body(Map.of(
                    "executionId", execution.getId(),
                    "jobName", execution.getJobInstance().getJobName(),
                    "status", execution.getStatus().toString(),
                    "exitCode", execution.getExitStatus().getExitCode()
            ));
        } finally {
            Files.deleteIfExists(tempFile);
        }
    }

    @GetMapping("/jobs/{executionId}")
    public ResponseEntity<Map<String, Object>> getJobStatus(
            @PathVariable Long executionId) {
        JobExecution execution = jobExplorer.getJobExecution(executionId);
        if (execution == null) {
            return ResponseEntity.notFound().build();
        }

        long readCount = execution.getStepExecutions().stream()
                .mapToLong(se -> se.getReadCount())
                .sum();
        long writeCount = execution.getStepExecutions().stream()
                .mapToLong(se -> se.getWriteCount())
                .sum();

        return ResponseEntity.ok(Map.of(
                "executionId", execution.getId(),
                "jobName", execution.getJobInstance().getJobName(),
                "status", execution.getStatus().toString(),
                "exitCode", execution.getExitStatus().getExitCode(),
                "readCount", readCount,
                "writeCount", writeCount
        ));
    }
}
