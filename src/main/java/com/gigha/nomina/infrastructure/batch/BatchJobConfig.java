package com.gigha.nomina.infrastructure.batch;

import com.gigha.nomina.domain.model.OvertimeCsvRow;
import com.gigha.nomina.domain.port.ErrorLogPort;
import com.gigha.nomina.domain.port.OvertimeRepository;
import com.gigha.nomina.domain.port.OvertimeValidationService;
import com.gigha.nomina.domain.port.RejectedOvertimeRepository;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.launch.support.TaskExecutorJobLauncher;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.item.file.FlatFileItemReader;
import org.springframework.batch.item.file.builder.FlatFileItemReaderBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.task.SimpleAsyncTaskExecutor;
import org.springframework.transaction.PlatformTransactionManager;

@Configuration
public class BatchJobConfig {

    /**
     * Lanzador asíncrono: la API responde de inmediato con el jobId
     * y Batch procesa el archivo en un hilo separado.
     * TenantAwareTaskDecorator propaga el TenantContext al thread del Job.
     */
    @Bean
    public TaskExecutorJobLauncher asyncJobLauncher(JobRepository jobRepository) throws Exception {
        SimpleAsyncTaskExecutor executor = new SimpleAsyncTaskExecutor();
        executor.setTaskDecorator(new TenantAwareTaskDecorator());

        TaskExecutorJobLauncher launcher = new TaskExecutorJobLauncher();
        launcher.setJobRepository(jobRepository);
        launcher.setTaskExecutor(executor);
        launcher.afterPropertiesSet();
        return launcher;
    }

    @Bean
    public Job processOvertimeJob(JobRepository jobRepository, Step overtimeStep) {
        return new JobBuilder("processOvertimeJob", jobRepository)
                .start(overtimeStep)
                .build();
    }

    /**
     * Reader con @StepScope: se crea una instancia por ejecución de Step,
     * inyectando el filePath del JobParameter en ese momento.
     */
    @Bean
    @org.springframework.batch.core.configuration.annotation.StepScope
    public FlatFileItemReader<OvertimeCsvRow> overtimeCsvReader(
            @Value("#{jobParameters['filePath']}") String filePath) {

        return new FlatFileItemReaderBuilder<OvertimeCsvRow>()
                .name("overtimeCsvReader")
                .resource(new FileSystemResource(filePath))
                .linesToSkip(1)
                .delimited()
                .names("employeeDoc", "overtimeType", "hoursAmount", "reportDate")
                .targetType(OvertimeCsvRow.class)
                .build();
    }

    @Bean
    public Step overtimeStep(JobRepository jobRepository,
                             PlatformTransactionManager txManager,
                             FlatFileItemReader<OvertimeCsvRow> overtimeCsvReader,
                             OvertimeValidationService validationService,
                             OvertimeRepository overtimeRepository,
                             RejectedOvertimeRepository rejectedRepository,
                             ErrorLogPort errorLogPort,
                             @Value("${app.batch.chunk-size:100}") int chunkSize) {

        return new StepBuilder("overtimeStep", jobRepository)
                .<OvertimeCsvRow, ProcessedEntry>chunk(chunkSize, txManager)
                .reader(overtimeCsvReader)
                .processor(new OvertimeBatchItemProcessor(validationService, errorLogPort))
                .writer(new OvertimeBatchItemWriter(overtimeRepository, rejectedRepository))
                .build();
    }
}
