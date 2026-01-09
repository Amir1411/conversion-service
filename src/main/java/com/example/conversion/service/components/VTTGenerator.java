package com.example.conversion.service.components;

import com.example.conversion.config.FFmpegConstants;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.nio.file.Files;
import java.nio.file.Paths;

@Component
@Slf4j
public class VTTGenerator {
    
    public void generateTimelineVTT(String vttPath, double duration, Long mediaId) {
        try {
            StringBuilder vtt = new StringBuilder();
            vtt.append("WEBVTT\n\n");
            
            // Generate chapters based on video duration for Vidstack timeline
            double chapterDuration = Math.max(FFmpegConstants.MIN_CHAPTER_DURATION, 
                                            duration / FFmpegConstants.MAX_CHAPTERS);
            int actualChapters = (int) Math.ceil(duration / chapterDuration);
            
            for (int i = 0; i < actualChapters; i++) {
                double startTime = i * chapterDuration;
                double endTime = Math.min((i + 1) * chapterDuration, duration);
                
                String chapterName = getChapterName(i, actualChapters);
                
                vtt.append(String.format("%s --> %s\n", 
                    formatVttTimestamp(startTime), formatVttTimestamp(endTime)));
                vtt.append(String.format("%s\n\n", chapterName));
            }
            
            Files.write(Paths.get(vttPath), vtt.toString().getBytes());
            log.debug("Generated chapters VTT file: {}", vttPath);
            
        } catch (Exception e) {
            log.warn("Failed to generate chapters VTT file: {}", e.getMessage());
        }
    }
    
    public void generateThumbnailsVTT(String vttPath, double duration, int thumbnailCount, 
                                    int cols, int rows, Long mediaId) {
        try {
            StringBuilder vtt = new StringBuilder("WEBVTT\n\n");
            
            double interval = duration / thumbnailCount;
            
            for (int i = 0; i < thumbnailCount; i++) {
                double startTime = i * interval;
                double endTime = Math.min((i + 1) * interval, duration);
                
                int col = i % cols;
                int row = i / cols;
                int x = col * FFmpegConstants.TIMELINE_THUMBNAIL_WIDTH;
                int y = row * FFmpegConstants.TIMELINE_THUMBNAIL_HEIGHT;
                
                vtt.append(String.format("%s --> %s\n", 
                    formatVttTimestamp(startTime), formatVttTimestamp(endTime)));
                vtt.append(String.format("http://localhost:5173/media-service/api/v1/media/%d/sprites#xywh=%d,%d,%d,%d\n\n", 
                    mediaId, x, y, FFmpegConstants.TIMELINE_THUMBNAIL_WIDTH, 
                    FFmpegConstants.TIMELINE_THUMBNAIL_HEIGHT));
            }
            
            Files.write(Paths.get(vttPath), vtt.toString().getBytes());
            log.debug("Generated thumbnails VTT file: {}", vttPath);
            
        } catch (Exception e) {
            log.warn("Failed to generate thumbnails VTT file: {}", e.getMessage());
        }
    }
    
    private String getChapterName(int index, int totalChapters) {
        if (index < FFmpegConstants.CHAPTER_NAMES.length) {
            String name = FFmpegConstants.CHAPTER_NAMES[index];
            if (index == totalChapters - 1 && totalChapters > 1) {
                return "Outro";
            }
            return name;
        }
        return "Section " + (index + 1);
    }
    
    private String formatVttTimestamp(double seconds) {
        int hours = (int) (seconds / 3600);
        int minutes = (int) ((seconds % 3600) / 60);
        double secs = seconds % 60;
        return String.format("%02d:%02d:%06.3f", hours, minutes, secs);
    }
}
