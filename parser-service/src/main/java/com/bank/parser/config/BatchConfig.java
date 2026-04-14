package com.bank.parser.config;

import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.configuration.annotation.EnableBatchProcessing;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

@Configuration
@EnableBatchProcessing
public class BatchConfig {
    @Bean
    public Step noopStep(JobRepository jobRepository, PlatformTransactionManager transactionManager) {
        return new StepBuilder("noop-step", jobRepository).tasklet((contribution, chunkContext) -> null, transactionManager).build();
    }
    @Bean
    public Job parserBatchJob(JobRepository jobRepository, Step noopStep) {
        return new JobBuilder("parser-batch-job", jobRepository).start(noopStep).build();
    }
}
