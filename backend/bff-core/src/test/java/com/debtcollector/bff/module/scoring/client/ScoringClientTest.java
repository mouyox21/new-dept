package com.debtcollector.bff.module.scoring.client;

import com.debtcollector.bff.module.scoring.dto.ScoringRequestDto;
import com.debtcollector.bff.module.scoring.dto.ScoringResponseDto;
import com.debtcollector.bff.shared.exception.ScoringServiceException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class ScoringClientTest {

    @Mock private RestTemplate restTemplate;

    @InjectMocks private ScoringServiceClient scoringServiceClient;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(scoringServiceClient, "scoringServiceUrl", "http://localhost:8000");
    }

    @Test
    void testEvaluateScoreSuccessOnFirstAttempt() {
        ScoringRequestDto request = new ScoringRequestDto();
        ScoringResponseDto mockResponse = new ScoringResponseDto();
        mockResponse.setScore(75.5);

        ResponseEntity<ScoringResponseDto> responseEntity = new ResponseEntity<>(mockResponse, HttpStatus.OK);
        when(restTemplate.postForEntity(eq("http://localhost:8000/api/scoring/predict"), any(HttpEntity.class), eq(ScoringResponseDto.class)))
                .thenReturn(responseEntity);

        ScoringResponseDto result = scoringServiceClient.evaluateScore(request);

        assertNotNull(result);
        assertEquals(75.5, result.getScore());
        verify(restTemplate, times(1)).postForEntity(any(String.class), any(HttpEntity.class), any());
    }

    @Test
    void testEvaluateScoreSuccessAfterRetry() {
        ScoringRequestDto request = new ScoringRequestDto();
        ScoringResponseDto mockResponse = new ScoringResponseDto();
        mockResponse.setScore(80.0);

        ResponseEntity<ScoringResponseDto> responseEntity = new ResponseEntity<>(mockResponse, HttpStatus.OK);
        
        // Fail on first attempt, succeed on second
        when(restTemplate.postForEntity(eq("http://localhost:8000/api/scoring/predict"), any(HttpEntity.class), eq(ScoringResponseDto.class)))
                .thenThrow(new RestClientException("Connection Timeout"))
                .thenReturn(responseEntity);

        ScoringResponseDto result = scoringServiceClient.evaluateScore(request);

        assertNotNull(result);
        assertEquals(80.0, result.getScore());
        verify(restTemplate, times(2)).postForEntity(any(String.class), any(HttpEntity.class), any());
    }

    @Test
    void testEvaluateScoreFailureAfterThreeAttempts() {
        ScoringRequestDto request = new ScoringRequestDto();

        when(restTemplate.postForEntity(eq("http://localhost:8000/api/scoring/predict"), any(HttpEntity.class), eq(ScoringResponseDto.class)))
                .thenThrow(new RestClientException("Connection Refused"));

        assertThrows(ScoringServiceException.class, () -> scoringServiceClient.evaluateScore(request));
        verify(restTemplate, times(3)).postForEntity(any(String.class), any(HttpEntity.class), any());
    }
}
