package com.example.conversion.dto;

import com.example.conversion.model.ConversionStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConversionResponse {
    private String jobId;
    private Long mediaFileId;
    private ConversionStatus status;
    private Integer progress;
    private String progressMessage;
    
    // Output URLs
    private String dashManifestUrl;
    private String thumbnailUrl;
    private List<String> timelineThumbnails;
    
    // Video metadata
    private Integer videoDuration;
    private Integer videoWidth;
    private Integer videoHeight;
    private Long videoBitrate;
    private Double videoFps;
    
    // Timestamps
    private LocalDateTime createdAt;
    private LocalDateTime completedAt;
    private String errorMessage;
    
    public static ConversionResponse success(String jobId, String message) {
        return ConversionResponse.builder()
                .jobId(jobId)
                .status(ConversionStatus.PENDING)
                .progress(0)
                .progressMessage(message)
                .build();
    }
    
    public static ConversionResponse error(String jobId, String errorMessage) {
        return ConversionResponse.builder()
                .jobId(jobId)
                .status(ConversionStatus.FAILED)
                .progress(0)
                .errorMessage(errorMessage)
                .build();
    }
}
