package com.example.conversion.controller;

import com.example.conversion.controller.model.API;
import com.example.conversion.dto.ConversionRequest;
import com.example.conversion.dto.ConversionResponse;
import com.example.conversion.interfaces.IWebhookService;
import com.example.conversion.service.ConversionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(API.V1.CONVERSION)
@RequiredArgsConstructor
@Slf4j
public class ConversionController {
    
    private final ConversionService conversionService;
    private final IWebhookService webhookService;

    @PostMapping("/start")
    public ResponseEntity<ConversionResponse> startConversion(@RequestBody ConversionRequest request) {
        log.info("Received conversion request: mediaFileId={}, inputKey={}, formats={}", 
                 request.getMediaFileId(), request.getS3InputKey(), request.getOutputFormats());
        
        try {
            ConversionResponse response = conversionService.startConversion(request);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Failed to start conversion: {}", e.getMessage(), e);
            ConversionResponse errorResponse = ConversionResponse.error(null, 
                    "Failed to start conversion: " + e.getMessage());
            return ResponseEntity.internalServerError().body(errorResponse);
        }
    }

    @GetMapping("/jobs/{jobId}/status")
    public ResponseEntity<ConversionResponse> getJobStatus(@PathVariable String jobId) {
        log.debug("Getting status for job: {}", jobId);
        
        return conversionService.getJobStatus(jobId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("Conversion Service is running");
    }
}
