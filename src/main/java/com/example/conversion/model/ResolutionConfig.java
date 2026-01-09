package com.example.conversion.model;

import lombok.Value;

import java.util.Arrays;
import java.util.List;

@Value
public class ResolutionConfig {
    String name;
    String resolution;
    String bitrate;
    
    public static List<ResolutionConfig> getDefaultResolutions() {
        return Arrays.asList(
            new ResolutionConfig("480p", "854x480", "1000k"),
            new ResolutionConfig("720p", "1280x720", "2500k"),
            new ResolutionConfig("1080p", "1920x1080", "5000k")
        );
    }
}
