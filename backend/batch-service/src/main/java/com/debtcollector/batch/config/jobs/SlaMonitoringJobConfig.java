package com.debtcollector.batch.config.jobs;

import com.debtcollector.batch.entity.Dossier;
import jakarta.persistence.EntityManagerFactory;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.item.ItemProcessor;
import org.springframework.batch.item.ItemWriter;
import org.springframework.batch.item.database.JpaItemWriter;
import org.springframework.batch.item.database.JpaPagingItemReader;
import org.springframework.batch.item.database.builder.JpaPagingItemReaderBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.transaction.PlatformTransactionManager;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Configuration
@RequiredArgsConstructor
@Slf4j
public class SlaMonitoringJobConfig {

    private final JobRepository jobRepository;
    private final PlatformTransactionManager transactionManager;
    private final EntityManagerFactory entityManagerFactory;
    private final RedisTemplate<String, Object> redisTemplate;
    private final JavaMailSender mailSender;

    @Bean
    public Job slaMonitoringJob(Step slaMonitoringStep) {
        return new JobBuilder("slaMonitoringJob", jobRepository)
                .start(slaMonitoringStep)
                .build();
    }

    @Bean
    public Step slaMonitoringStep(
            JpaPagingItemReader<Dossier> slaReader,
            ItemProcessor<Dossier, Dossier> slaProcessor,
            ItemWriter<Dossier> slaWriter) {
        return new StepBuilder("slaMonitoringStep", jobRepository)
                .<Dossier, Dossier>chunk(10, transactionManager)
                .reader(slaReader)
                .processor(slaProcessor)
                .writer(slaWriter)
                .build();
    }

    @Bean
    @StepScope
    public JpaPagingItemReader<Dossier> slaReader() {
        Map<String, Object> parameterValues = new HashMap<>();
        parameterValues.put("now", LocalDateTime.now());

        return new JpaPagingItemReaderBuilder<Dossier>()
                .name("slaReader")
                .entityManagerFactory(entityManagerFactory)
                .queryString("SELECT d FROM Dossier d WHERE d.workflowSlaDeadline < :now AND d.workflowSlaBreach = false")
                .parameterValues(parameterValues)
                .pageSize(10)
                .build();
    }

    @Bean
    @StepScope
    public ItemProcessor<Dossier, Dossier> slaProcessor() {
        return dossier -> {
            log.warn("SLA dépassé pour le dossier id={}, numéro={}", dossier.getId(), dossier.getNumero());
            dossier.setWorkflowSlaBreach(true);

            try {
                SimpleMailMessage message = new SimpleMailMessage();
                message.setTo("supervisor@debtcollector.com");
                message.setSubject("Alerte SLA Dépassé - Dossier " + dossier.getNumero());
                message.setText("Le dossier " + dossier.getNumero() + " a dépassé sa date limite de SLA (" 
                        + dossier.getWorkflowSlaDeadline() + "). Veuillez intervenir immédiatement.");
                mailSender.send(message);
                log.info("Email d'alerte SLA envoyé avec succès pour le dossier {}", dossier.getNumero());
            } catch (Exception e) {
                log.error("Échec de l'envoi de l'email d'alerte SLA : {}", e.getMessage());
            }

            return dossier;
        };
    }

    @Bean
    @StepScope
    public ItemWriter<Dossier> slaWriter() {
        JpaItemWriter<Dossier> jpaWriter = new JpaItemWriter<>();
        jpaWriter.setEntityManagerFactory(entityManagerFactory);

        return items -> {
            jpaWriter.write(items);
            for (Dossier d : items) {
                Map<String, String> payload = new HashMap<>();
                payload.put("type", "SLA_BREACH");
                payload.put("dossierId", String.valueOf(d.getId()));
                payload.put("numero", d.getNumero());
                redisTemplate.convertAndSend("dossier-updates", payload);
            }
        };
    }
}
