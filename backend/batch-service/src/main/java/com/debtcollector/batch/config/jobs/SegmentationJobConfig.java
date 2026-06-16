package com.debtcollector.batch.config.jobs;

import com.debtcollector.batch.entity.Credit;
import com.debtcollector.batch.entity.Dossier;
import com.debtcollector.batch.entity.Segment;
import com.debtcollector.batch.repository.SegmentRepository;
import com.debtcollector.bff.module.workflow.rules.SegmentationFact;
import jakarta.persistence.EntityManagerFactory;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.kie.api.runtime.KieContainer;
import org.kie.api.runtime.KieSession;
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
import org.springframework.transaction.PlatformTransactionManager;

import java.util.HashMap;
import java.util.Map;

@Configuration
@RequiredArgsConstructor
@Slf4j
public class SegmentationJobConfig {

    private final JobRepository jobRepository;
    private final PlatformTransactionManager transactionManager;
    private final EntityManagerFactory entityManagerFactory;
    private final KieContainer kieContainer;
    private final SegmentRepository segmentRepository;
    private final RedisTemplate<String, Object> redisTemplate;

    @Bean
    public Job segmentationJob(Step segmentationStep) {
        return new JobBuilder("segmentationJob", jobRepository)
                .start(segmentationStep)
                .build();
    }

    @Bean
    public Step segmentationStep(
            JpaPagingItemReader<Dossier> reader,
            ItemProcessor<Dossier, Dossier> processor,
            ItemWriter<Dossier> writer) {
        return new StepBuilder("segmentationStep", jobRepository)
                .<Dossier, Dossier>chunk(10, transactionManager)
                .reader(reader)
                .processor(processor)
                .writer(writer)
                .build();
    }

    @Bean
    @StepScope
    public JpaPagingItemReader<Dossier> reader() {
        return new JpaPagingItemReaderBuilder<Dossier>()
                .name("dossierReader")
                .entityManagerFactory(entityManagerFactory)
                .queryString("SELECT d FROM Dossier d WHERE d.statut IN ('NOUVEAU', 'EN_COURS')")
                .pageSize(10)
                .build();
    }

    @Bean
    @StepScope
    public ItemProcessor<Dossier, Dossier> processor() {
        return dossier -> {
            log.info("Traitement batch du dossier id={} (client type={})", dossier.getId(), dossier.getClient().getTypePersonne());

            SegmentationFact fact = new SegmentationFact();
            fact.setTypePersonne(dossier.getClient().getTypePersonne());
            fact.setSolde(dossier.getSolde());
            fact.setRiskClass(dossier.getRiskClass());

            int totalImpaye = 0;
            if (dossier.getCredits() != null) {
                for (Credit c : dossier.getCredits()) {
                    totalImpaye += c.getEcheancesImpayees() != null ? c.getEcheancesImpayees() : 0;
                }
            }
            fact.setEcheancesImpayees(totalImpaye);
            fact.setDelaiJours(0);

            KieSession kieSession = kieContainer.newKieSession();
            try {
                kieSession.insert(fact);
                kieSession.fireAllRules();
            } finally {
                kieSession.dispose();
            }

            if (fact.getSegmentCode() != null) {
                Segment seg = segmentRepository.findByCode(fact.getSegmentCode()).orElse(null);
                if (seg != null) {
                    dossier.setSegment(seg);
                }
            }

            if (fact.getPriorite() != null) {
                log.info("Dossier id={} priorité calculée: {}", dossier.getId(), fact.getPriorite());
            }

            if (fact.isCritique()) {
                dossier.setRiskClass("CRITIQUE");
            }

            return dossier;
        };
    }

    @Bean
    @StepScope
    public ItemWriter<Dossier> writer() {
        JpaItemWriter<Dossier> jpaWriter = new JpaItemWriter<>();
        jpaWriter.setEntityManagerFactory(entityManagerFactory);

        return items -> {
            jpaWriter.write(items);
            for (Dossier d : items) {
                log.info("Dossier id={} sauvegardé avec segment={}", d.getId(), d.getSegment() != null ? d.getSegment().getCode() : "null");
                Map<String, String> payload = new HashMap<>();
                payload.put("type", "DOSSIER_SEGMENTED");
                payload.put("dossierId", String.valueOf(d.getId()));
                payload.put("segmentCode", d.getSegment() != null ? d.getSegment().getCode() : "");
                redisTemplate.convertAndSend("dossier-updates", payload);
            }
        };
    }
}
