package com.example.conversion.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConversionRequest {
    private Long mediaFileId;
    private String s3InputKey;
    private List<String> outputFormats; // ["480p", "720p", "1080p"]
    private String webhookUrl;
    
    // Thumbnail settings
    private Boolean generateThumbnails;
    private Integer thumbnailCount;
    
    // Timeline settings
    private Boolean generateTimeline;
    private Integer timelineInterval; // seconds
}
