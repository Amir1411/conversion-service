package com.example.conversion.service;

import com.example.conversion.dto.WebhookNotification;
import com.example.conversion.interfaces.IWebhookService;
import com.example.conversion.model.ConversionJob;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;
import java.util.concurrent.CompletableFuture;

@Service
@RequiredArgsConstructor
@Slf4j
public class WebhookService implements IWebhookService {
    
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    
    @Value("${app.webhook.timeout-ms:5000}")
    private int webhookTimeoutMs;
    
    @Value("${app.webhook.retry-attempts:3}")
    private int retryAttempts;
    
    @Value("${app.webhook.enabled:true}")
    private boolean webhookEnabled;
    
    @Override
    public boolean sendJobCompletionNotification(ConversionJob job) {
        if (!webhookEnabled || job.getWebhookUrl() == null || job.getWebhookUrl().trim().isEmpty()) {
            log.debug("Webhook notification skipped for job {}: webhooks disabled or no URL", job.getId());
            return false;
        }
        
        try {
            WebhookNotification notification = WebhookNotification.success(
                job.getId(),
                job.getMediaFileId(),
                job.getDashManifestUrl(),
                job.getThumbnailUrl(),
                job.getTimelineUrl(),
                job.getTimelineThumbnails(),
                job.getVideoDuration(),
                job.getVideoWidth(),
                job.getVideoHeight(),
                job.getVideoBitrate(),
                job.getVideoFps(),
                job.getCreatedAt(),
                job.getStartedAt(),
                job.getCompletedAt()
            );
            
            return sendWebhookAsync(job.getWebhookUrl(), notification, "completion");
            
        } catch (Exception e) {
            log.error("Failed to send completion webhook for job {}: {}", job.getId(), e.getMessage());
            return false;
        }
    }
    
    @Override
    public boolean sendJobFailureNotification(ConversionJob job) {
        if (!webhookEnabled || job.getWebhookUrl() == null || job.getWebhookUrl().trim().isEmpty()) {
            log.debug("Webhook notification skipped for job {}: webhooks disabled or no URL", job.getId());
            return false;
        }
        
        try {
            WebhookNotification notification = WebhookNotification.failure(
                job.getId(),
                job.getMediaFileId(),
                job.getErrorMessage(),
                job.getCreatedAt(),
                job.getStartedAt(),
                job.getCompletedAt()
            );
            
            return sendWebhookAsync(job.getWebhookUrl(), notification, "failure");
            
        } catch (Exception e) {
            log.error("Failed to send failure webhook for job {}: {}", job.getId(), e.getMessage());
            return false;
        }
    }
    
    @Override
    public boolean sendJobCancellationNotification(ConversionJob job) {
        if (!webhookEnabled || job.getWebhookUrl() == null || job.getWebhookUrl().trim().isEmpty()) {
            log.debug("Webhook notification skipped for job {}: webhooks disabled or no URL", job.getId());
            return false;
        }
        
        try {
            WebhookNotification notification = WebhookNotification.cancellation(
                job.getId(),
                job.getMediaFileId(),
                job.getCreatedAt(),
                job.getCompletedAt()
            );
            
            return sendWebhookAsync(job.getWebhookUrl(), notification, "cancellation");
            
        } catch (Exception e) {
            log.error("Failed to send cancellation webhook for job {}: {}", job.getId(), e.getMessage());
            return false;
        }
    }

    private boolean sendWebhookAsync(String webhookUrl, WebhookNotification notification, String eventType) {
        CompletableFuture.runAsync(() -> {
            for (int attempt = 1; attempt <= retryAttempts; attempt++) {
                try {
                    HttpHeaders headers = createHeaders();
                    HttpEntity<WebhookNotification> request = new HttpEntity<>(notification, headers);
                    
                    log.debug("Sending {} webhook (attempt {}/{}) to: {}", eventType, attempt, retryAttempts, webhookUrl);
                    
                    ResponseEntity<String> response = restTemplate.exchange(
                        webhookUrl, HttpMethod.POST, request, String.class
                    );
                    
                    if (response.getStatusCode().is2xxSuccessful()) {
                        log.info("Webhook {} notification sent successfully for job {} (attempt {})", 
                                eventType, notification.getJobId(), attempt);
                        return; // Success, exit retry loop
                    } else {
                        log.warn("Webhook {} notification failed for job {} (attempt {}): HTTP {}", 
                                eventType, notification.getJobId(), attempt, response.getStatusCode());
                    }
                    
                } catch (Exception e) {
                    log.warn("Webhook {} notification failed for job {} (attempt {}): {}", 
                            eventType, notification.getJobId(), attempt, e.getMessage());
                }
                
                // Wait before retry (exponential backoff)
                if (attempt < retryAttempts) {
                    try {
                        Thread.sleep(1000 * attempt); // 1s, 2s, 3s...
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
            }
            
            log.error("Failed to send {} webhook for job {} after {} attempts", 
                     eventType, notification.getJobId(), retryAttempts);
        });
        
        return true; // Return true immediately as we're sending async
    }

    private HttpHeaders createHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.add("User-Agent", "ConversionService/1.0");
        headers.add("X-Webhook-Source", "conversion-service");
        headers.add("X-Webhook-Version", "1.0");
        return headers;
    }
}
