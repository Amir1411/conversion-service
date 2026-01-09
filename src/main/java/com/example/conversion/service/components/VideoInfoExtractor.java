package com.example.conversion.service.components;

import com.example.conversion.model.ConversionJob;
import com.example.conversion.util.FFmpegCommandBuilder;
import com.example.conversion.util.ProcessExecutor;
import com.example.conversion.util.ProcessResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
@Slf4j
public class VideoInfoExtractor {
    
    private static final Pattern DURATION_PATTERN = Pattern.compile("\"duration\"\\s*:\\s*\"([\\d.]+)\"");
    private static final Pattern WIDTH_PATTERN = Pattern.compile("\"width\"\\s*:\\s*(\\d+)");
    private static final Pattern HEIGHT_PATTERN = Pattern.compile("\"height\"\\s*:\\s*(\\d+)");
    private static final Pattern BITRATE_PATTERN = Pattern.compile("\"bit_rate\"\\s*:\\s*\"(\\d+)\"");
    private static final Pattern FPS_PATTERN = Pattern.compile("\"r_frame_rate\"\\s*:\\s*\"(\\d+)/(\\d+)\"");
    
    public void extractVideoInfo(ConversionJob job, String inputFile) {
        try {
            ProcessResult result = ProcessExecutor.executeCommand(
                FFmpegCommandBuilder.buildProbeCommand(inputFile)
            );
            
            if (result.isSuccess()) {
                String probeOutput = result.getOutput();
                extractDuration(job, probeOutput);
                extractResolution(job, probeOutput);
                extractBitrate(job, probeOutput);
                extractFps(job, probeOutput);
            } else {
                log.warn("Failed to get video info for job {}: probe command failed", job.getId());
            }
            
        } catch (Exception e) {
            log.warn("Failed to get video info for job {}: {}", job.getId(), e.getMessage(), e);
        }
    }
    
    public double extractDuration(String inputFile) {
        try {
            String durationStr = ProcessExecutor.executeForSingleLineOutput(
                FFmpegCommandBuilder.buildDurationProbeCommand(inputFile)
            );
            
            if (durationStr != null && !durationStr.trim().isEmpty()) {
                return Double.parseDouble(durationStr.trim());
            }
        } catch (Exception e) {
            log.warn("Failed to extract duration from {}: {}", inputFile, e.getMessage());
        }
        return 0.0;
    }
    
    public boolean hasAudioStream(String inputFile) {
        try {
            String result = ProcessExecutor.executeForSingleLineOutput(
                FFmpegCommandBuilder.buildAudioProbeCommand(inputFile)
            );
            return result != null && !result.trim().isEmpty();
        } catch (Exception e) {
            log.warn("Could not probe input audio streams: {}", e.getMessage());
            return false;
        }
    }
    
    private void extractDuration(ConversionJob job, String probeOutput) {
        try {
            Matcher matcher = DURATION_PATTERN.matcher(probeOutput);
            if (matcher.find()) {
                double duration = Double.parseDouble(matcher.group(1));
                job.setVideoDuration((int) duration);
                log.debug("Extracted duration: {} seconds", duration);
            }
        } catch (Exception e) {
            log.warn("Failed to extract duration: {}", e.getMessage());
        }
    }
    
    private void extractResolution(ConversionJob job, String probeOutput) {
        try {
            Matcher widthMatcher = WIDTH_PATTERN.matcher(probeOutput);
            Matcher heightMatcher = HEIGHT_PATTERN.matcher(probeOutput);
            
            if (widthMatcher.find() && heightMatcher.find()) {
                int width = Integer.parseInt(widthMatcher.group(1));
                int height = Integer.parseInt(heightMatcher.group(1));
                job.setVideoWidth(width);
                job.setVideoHeight(height);
                log.debug("Extracted resolution: {}x{}", width, height);
            }
        } catch (Exception e) {
            log.warn("Failed to extract resolution: {}", e.getMessage());
        }
    }
    
    private void extractBitrate(ConversionJob job, String probeOutput) {
        try {
            Matcher matcher = BITRATE_PATTERN.matcher(probeOutput);
            if (matcher.find()) {
                long bitrate = Long.parseLong(matcher.group(1));
                job.setVideoBitrate(bitrate);
                log.debug("Extracted bitrate: {}", bitrate);
            }
        } catch (Exception e) {
            log.warn("Failed to extract bitrate: {}", e.getMessage());
        }
    }
    
    private void extractFps(ConversionJob job, String probeOutput) {
        try {
            Matcher matcher = FPS_PATTERN.matcher(probeOutput);
            if (matcher.find()) {
                double numerator = Double.parseDouble(matcher.group(1));
                double denominator = Double.parseDouble(matcher.group(2));
                double fps = numerator / denominator;
                job.setVideoFps(fps);
                log.debug("Extracted FPS: {}", fps);
            }
        } catch (Exception e) {
            log.warn("Failed to extract FPS: {}", e.getMessage());
        }
    }
}
