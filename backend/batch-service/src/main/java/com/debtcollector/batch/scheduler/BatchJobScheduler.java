package com.debtcollector.batch.scheduler;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobParameters;
import org.springframework.batch.core.JobParametersBuilder;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class BatchJobScheduler {

    private final JobLauncher jobLauncher;
    private final Job segmentationJob;
    private final Job slaMonitoringJob;

    @Scheduled(fixedDelay = 600000)
    public void runSegmentationJob() {
        log.info("Lancement planifié du job de segmentation...");
        try {
            JobParameters params = new JobParametersBuilder()
                    .addLong("time", System.currentTimeMillis())
                    .toJobParameters();
            jobLauncher.run(segmentationJob, params);
        } catch (Exception e) {
            log.error("Erreur lors de l'exécution du job de segmentation", e);
        }
    }

    @Scheduled(fixedDelay = 300000)
    public void runSlaMonitoringJob() {
        log.info("Lancement planifié du job de surveillance SLA...");
        try {
            JobParameters params = new JobParametersBuilder()
                    .addLong("time", System.currentTimeMillis())
                    .toJobParameters();
            jobLauncher.run(slaMonitoringJob, params);
        } catch (Exception e) {
            log.error("Erreur lors de l'exécution du job de surveillance SLA", e);
        }
    }
}
