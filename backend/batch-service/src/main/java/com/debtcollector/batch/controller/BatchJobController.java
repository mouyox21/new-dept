package com.debtcollector.batch.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobParameters;
import org.springframework.batch.core.JobParametersBuilder;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/batch")
@RequiredArgsConstructor
@Slf4j
public class BatchJobController {

    private final JobLauncher jobLauncher;
    private final Job segmentationJob;
    private final Job slaMonitoringJob;

    @PostMapping("/segmentation/run")
    public ResponseEntity<String> runSegmentation() {
        log.info("Déclenchement manuel du job de segmentation...");
        try {
            JobParameters params = new JobParametersBuilder()
                    .addLong("time", System.currentTimeMillis())
                    .toJobParameters();
            jobLauncher.run(segmentationJob, params);
            return ResponseEntity.ok("Segmentation Job démarré avec succès.");
        } catch (Exception e) {
            log.error("Erreur lors du démarrage du job de segmentation", e);
            return ResponseEntity.internalServerError().body("Erreur: " + e.getMessage());
        }
    }

    @PostMapping("/sla/run")
    public ResponseEntity<String> runSlaMonitoring() {
        log.info("Déclenchement manuel du job de surveillance SLA...");
        try {
            JobParameters params = new JobParametersBuilder()
                    .addLong("time", System.currentTimeMillis())
                    .toJobParameters();
            jobLauncher.run(slaMonitoringJob, params);
            return ResponseEntity.ok("SLA Monitoring Job démarré avec succès.");
        } catch (Exception e) {
            log.error("Erreur lors du démarrage du job SLA", e);
            return ResponseEntity.internalServerError().body("Erreur: " + e.getMessage());
        }
    }
}
