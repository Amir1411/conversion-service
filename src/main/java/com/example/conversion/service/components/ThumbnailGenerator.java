package com.example.conversion.service.components;

import com.example.conversion.config.FFmpegConstants;
import com.example.conversion.util.FFmpegCommandBuilder;
import com.example.conversion.util.ProcessExecutor;
import com.example.conversion.util.ProcessResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

@Component
@Slf4j
@RequiredArgsConstructor
public class ThumbnailGenerator {
    
    @Value("${app.conversion.ffmpeg-path:/usr/local/bin/ffmpeg}")
    private String ffmpegPath;
    
    private final VideoInfoExtractor videoInfoExtractor;
    private final VTTGenerator vttGenerator;
    
    public boolean generateThumbnail(String inputFile, String thumbnailPath) {
        try {
            ProcessResult result = ProcessExecutor.executeCommand(
                FFmpegCommandBuilder.buildThumbnailCommand(ffmpegPath, inputFile, thumbnailPath, 
                                                         FFmpegConstants.DEFAULT_TIMESTAMP_OFFSET)
            );
            
            boolean success = result.isSuccess() && Files.exists(Paths.get(thumbnailPath));
            if (success) {
                log.info("Thumbnail generated: {}", thumbnailPath);
            } else {
                log.warn("Failed to generate thumbnail (exit code: {})", result.getExitCode());
            }
            
            return success;
            
        } catch (Exception e) {
            log.warn("Failed to generate thumbnail: {}", e.getMessage());
            return false;
        }
    }
    
    public boolean generateTimelineWithMediaId(String inputFile, String timelinePath, String vttPath, 
                                             double duration, Long mediaId) {
        try {
            log.info("Generating timeline sprite sheet for input: {} with media ID: {}", inputFile, mediaId);
            
            // Get video duration if not provided or invalid
            if (duration <= 0) {
                duration = videoInfoExtractor.extractDuration(inputFile);
                if (duration <= 0) {
                    duration = FFmpegConstants.DEFAULT_FALLBACK_DURATION;
                    log.warn("Could not determine video duration, using fallback: {} seconds", duration);
                } else {
                    log.debug("Extracted duration: {} seconds", duration);
                }
            }
            
            int thumbnailCount = calculateThumbnailCount(duration);
            int rows = (thumbnailCount + FFmpegConstants.TIMELINE_COLUMNS - 1) / FFmpegConstants.TIMELINE_COLUMNS;
            
            log.debug("Timeline config - thumbnails: {}, cols: {}, rows: {}", 
                     thumbnailCount, FFmpegConstants.TIMELINE_COLUMNS, rows);
            
            ProcessResult result = ProcessExecutor.executeCommand(
                FFmpegCommandBuilder.buildTimelineCommand(ffmpegPath, inputFile, timelinePath, 
                                                        FFmpegConstants.TIMELINE_COLUMNS, rows)
            );
            
            boolean success = result.isSuccess() && Files.exists(Paths.get(timelinePath));
            if (success) {
                // Generate VTT files
                vttGenerator.generateTimelineVTT(vttPath, duration, mediaId);
                
                String thumbnailsVttPath = vttPath.replace("timeline.vtt", "thumbnails.vtt");
                vttGenerator.generateThumbnailsVTT(thumbnailsVttPath, duration, thumbnailCount, 
                                                 FFmpegConstants.TIMELINE_COLUMNS, rows, mediaId);
                
                log.info("Timeline with chapters and thumbnails VTT generated: {}", timelinePath);
            } else {
                log.warn("Failed to generate timeline (exit code: {})", result.getExitCode());
            }
            
            return success;
            
        } catch (Exception e) {
            log.warn("Failed to generate timeline: {}", e.getMessage());
            return false;
        }
    }
    
    public List<String> generateMultipleThumbnails(String inputFile, String outputDir, int count, double duration) {
        List<String> thumbnailPaths = new ArrayList<>();
        
        try {
            // Ensure output directory exists
            Path outputDirPath = Paths.get(outputDir);
            Files.createDirectories(outputDirPath);
            
            // Calculate intervals
            double interval = duration / (count + 1); // +1 to avoid the very end
            
            for (int i = 1; i <= count; i++) {
                double timestamp = interval * i;
                String thumbnailPath = outputDirPath.resolve(
                    String.format(FFmpegConstants.THUMBNAIL_FILENAME_PATTERN, i)
                ).toString();
                
                ProcessResult result = ProcessExecutor.executeCommand(
                    FFmpegCommandBuilder.buildThumbnailCommand(ffmpegPath, inputFile, thumbnailPath, 
                                                             formatTimestamp(timestamp))
                );
                
                if (result.isSuccess() && Files.exists(Paths.get(thumbnailPath))) {
                    thumbnailPaths.add(thumbnailPath);
                    log.debug("Generated thumbnail {}: {}", i, thumbnailPath);
                } else {
                    log.warn("Failed to generate thumbnail {} (exit code: {})", i, result.getExitCode());
                }
            }
            
            log.info("Generated {} thumbnails out of {} requested", thumbnailPaths.size(), count);
            
        } catch (Exception e) {
            log.warn("Failed to generate multiple thumbnails: {}", e.getMessage());
        }
        
        return thumbnailPaths;
    }
    
    private int calculateThumbnailCount(double duration) {
        return Math.min(FFmpegConstants.MAX_TIMELINE_THUMBNAILS, 
                       Math.max(FFmpegConstants.MIN_TIMELINE_THUMBNAILS, 
                               (int)(duration / FFmpegConstants.THUMBNAIL_INTERVAL_SECONDS)));
    }
    
    private String formatTimestamp(double seconds) {
        int hours = (int) (seconds / 3600);
        int minutes = (int) ((seconds % 3600) / 60);
        int secs = (int) (seconds % 60);
        return String.format("%02d:%02d:%02d", hours, minutes, secs);
    }
}
