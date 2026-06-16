package com.debtcollector.bff.module.scoring.client;

import com.debtcollector.bff.module.scoring.dto.ScoringRequestDto;
import com.debtcollector.bff.module.scoring.dto.ScoringResponseDto;
import com.debtcollector.bff.shared.exception.ScoringServiceException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Component
@RequiredArgsConstructor
@Slf4j
public class ScoringServiceClient {

    private final RestTemplate restTemplate;

    @Value("${scoring.service.url}")
    private String scoringServiceUrl;

    public ScoringResponseDto evaluateScore(ScoringRequestDto request) {
        String url = scoringServiceUrl + "/api/scoring/predict";
        log.info("Appel de l'API de scoring FastAPI: {}", url);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        HttpEntity<ScoringRequestDto> entity = new HttpEntity<>(request, headers);

        int maxRetries = 3;
        int attempt = 0;
        Exception lastException = null;

        while (attempt < maxRetries) {
            try {
                attempt++;
                ResponseEntity<ScoringResponseDto> response = restTemplate.postForEntity(url, entity, ScoringResponseDto.class);
                if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                    return response.getBody();
                }
            } catch (Exception e) {
                log.warn("Tentative {}/{} échouée pour le scoring: {}", attempt, maxRetries, e.getMessage());
                lastException = e;
                try {
                    Thread.sleep(500 * attempt); // exponential backoff
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw new ScoringServiceException("Scoring interrompu", ie);
                }
            }
        }

        throw new ScoringServiceException("Impossible d'obtenir le score après " + maxRetries + " tentatives. Cause: " +
                (lastException != null ? lastException.getMessage() : "Inconnue"));
    }
}
