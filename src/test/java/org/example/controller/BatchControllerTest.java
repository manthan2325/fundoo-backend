package org.example.controller;

import org.junit.jupiter.api.Test;
import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.ExitStatus;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.job.JobInstance;
import org.springframework.batch.core.job.parameters.JobParameters;
import org.springframework.batch.core.launch.JobOperator;
import org.springframework.batch.core.repository.explore.JobExplorer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BatchController.class)
class BatchControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private JobOperator jobOperator;

    @MockitoBean
    private JobExplorer jobExplorer;

    @MockitoBean(name = "importNotesJob")
    private Job importNotesJob;

    @Test
    void importNotes_validFile_returnsAcceptedWithExecutionDetails() throws Exception {
        JobInstance instance = new JobInstance(1L, "importNotesJob");
        JobExecution execution = new JobExecution(42L, instance, new JobParameters());
        execution.setStatus(BatchStatus.COMPLETED);
        execution.setExitStatus(ExitStatus.COMPLETED);

        when(jobOperator.start(eq(importNotesJob), any(JobParameters.class)))
                .thenReturn(execution);

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "notes.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                new byte[]{1, 2, 3}
        );

        mockMvc.perform(multipart("/api/batch/notes/import").file(file))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.executionId").value(42))
                .andExpect(jsonPath("$.jobName").value("importNotesJob"))
                .andExpect(jsonPath("$.status").value("COMPLETED"));
    }

    @Test
    void importNotes_emptyFile_returnsBadRequest() throws Exception {
        MockMultipartFile emptyFile = new MockMultipartFile(
                "file", "empty.xlsx", "application/octet-stream", new byte[0]);

        mockMvc.perform(multipart("/api/batch/notes/import").file(emptyFile))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getJobStatus_unknownExecutionId_returnsNotFound() throws Exception {
        when(jobExplorer.getJobExecution(99L)).thenReturn(null);

        mockMvc.perform(get("/api/batch/jobs/99"))
                .andExpect(status().isNotFound());
    }
}
