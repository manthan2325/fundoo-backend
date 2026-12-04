package org.example.config;

import org.example.batch.ExcelNoteItemReader;
import org.example.batch.NoteBatchWriter;
import org.example.batch.NoteExcelItemProcessor;
import org.example.batch.dto.NoteExcelRow;
import org.example.entity.NoteEntity;
import org.springframework.batch.core.configuration.annotation.EnableBatchProcessing;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.Step;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.infrastructure.item.ItemReader;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

import java.io.IOException;
import java.nio.file.Path;

@Configuration
@EnableBatchProcessing
public class BatchConfig {

    @Bean
    @StepScope
    public ItemReader<NoteExcelRow> noteExcelReader(
            @Value("#{jobParameters['filePath']}") String filePath) throws IOException {
        Path path = (filePath != null && !filePath.isBlank()) ? Path.of(filePath) : null;
        return ExcelNoteItemReader.fromPath(path);
    }

    @Bean
    public Step noteImportStep(JobRepository jobRepository,
                               PlatformTransactionManager transactionManager,
                               ItemReader<NoteExcelRow> noteExcelReader,
                               NoteExcelItemProcessor processor,
                               NoteBatchWriter writer) {
        return new StepBuilder("noteImportStep", jobRepository)
                .<NoteExcelRow, NoteEntity>chunk(20, transactionManager)
                .reader(noteExcelReader)
                .processor(processor)
                .writer(writer)
                .build();
    }

    @Bean
    public Job importNotesJob(JobRepository jobRepository, Step noteImportStep) {
        return new JobBuilder("importNotesJob", jobRepository)
                .start(noteImportStep)
                .build();
    }
}
