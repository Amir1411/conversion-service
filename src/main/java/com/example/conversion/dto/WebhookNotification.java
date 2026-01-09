package com.example.conversion.dto;

import com.example.conversion.model.ConversionStatus;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class WebhookNotification {

    public enum EventType {
        CONVERSION_COMPLETED,
        CONVERSION_FAILED,
        CONVERSION_CANCELLED
    }
    
    // Event metadata
    private EventType eventType;
    private LocalDateTime timestamp;
    private String source;
    
    // Job information
    private String jobId;
    private Long mediaFileId;
    private ConversionStatus status;
    private Integer progress;
    private String progressMessage;
    
    // Processing details
    private LocalDateTime createdAt;
    private LocalDateTime startedAt;
    private LocalDateTime completedAt;
    
    // Conversion results (for successful conversions)
    private String dashManifestUrl;
    private String thumbnailUrl;
    private String timelineUrl;
    private List<String> timelineThumbnails;
    
    // Video metadata
    private Integer videoDuration;
    private Integer videoWidth;
    private Integer videoHeight;
    private Long videoBitrate;
    private Double videoFps;
    
    // Error information (for failed conversions)
    private String errorMessage;

    public static WebhookNotification success(String jobId, Long mediaFileId, 
                                            String dashManifestUrl, String thumbnailUrl, 
                                            String timelineUrl, List<String> timelineThumbnails,
                                            Integer videoDuration, Integer videoWidth, Integer videoHeight,
                                            Long videoBitrate, Double videoFps,
                                            LocalDateTime createdAt, LocalDateTime startedAt, LocalDateTime completedAt) {
        return WebhookNotification.builder()
                .eventType(EventType.CONVERSION_COMPLETED)
                .timestamp(LocalDateTime.now())
                .source("conversion-service")
                .jobId(jobId)
                .mediaFileId(mediaFileId)
                .status(ConversionStatus.COMPLETED)
                .progress(100)
                .progressMessage("Conversion completed successfully")
                .createdAt(createdAt)
                .startedAt(startedAt)
                .completedAt(completedAt)
                .dashManifestUrl(dashManifestUrl)
                .thumbnailUrl(thumbnailUrl)
                .timelineUrl(timelineUrl)
                .timelineThumbnails(timelineThumbnails)
                .videoDuration(videoDuration)
                .videoWidth(videoWidth)
                .videoHeight(videoHeight)
                .videoBitrate(videoBitrate)
                .videoFps(videoFps)
                .build();
    }

    public static WebhookNotification failure(String jobId, Long mediaFileId, String errorMessage,
                                            LocalDateTime createdAt, LocalDateTime startedAt, LocalDateTime completedAt) {
        return WebhookNotification.builder()
                .eventType(EventType.CONVERSION_FAILED)
                .timestamp(LocalDateTime.now())
                .source("conversion-service")
                .jobId(jobId)
                .mediaFileId(mediaFileId)
                .status(ConversionStatus.FAILED)
                .progress(0)
                .progressMessage("Conversion failed")
                .createdAt(createdAt)
                .startedAt(startedAt)
                .completedAt(completedAt)
                .errorMessage(errorMessage)
                .build();
    }

    public static WebhookNotification cancellation(String jobId, Long mediaFileId,
                                                  LocalDateTime createdAt, LocalDateTime completedAt) {
        return WebhookNotification.builder()
                .eventType(EventType.CONVERSION_CANCELLED)
                .timestamp(LocalDateTime.now())
                .source("conversion-service")
                .jobId(jobId)
                .mediaFileId(mediaFileId)
                .status(ConversionStatus.CANCELLED)
                .progress(0)
                .progressMessage("Conversion cancelled by user")
                .createdAt(createdAt)
                .completedAt(completedAt)
                .build();
    }
}
