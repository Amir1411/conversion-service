package com.example.conversion.service.components;

import com.example.conversion.config.FFmpegConstants;
import com.example.conversion.model.ConversionJob;
import com.example.conversion.model.ResolutionConfig;
import com.example.conversion.util.FFmpegCommandBuilder;
import com.example.conversion.util.ProcessExecutor;
import com.example.conversion.util.ProcessResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

@Component
@Slf4j
@RequiredArgsConstructor
public class DashConverter {
    
    @Value("${app.conversion.ffmpeg-path:/usr/local/bin/ffmpeg}")
    private String ffmpegPath;
    
    @Value("${app.conversion.temp-dir:/tmp/conversions}")
    private String tempDir;
    
    private final VideoInfoExtractor videoInfoExtractor;
    
    public void convertToDash(ConversionJob job, String inputFile) throws Exception {
        log.info("Starting DASH conversion for job: {}", job.getId());
        Path outputDir = createOutputDirectory(job);
        String outputManifest = outputDir.resolve(FFmpegConstants.MANIFEST_FILENAME).toString();
        
        try {
            // Check if input file has audio
            boolean inputHasAudio = videoInfoExtractor.hasAudioStream(inputFile);
            log.info("Input file {} audio: {}", job.getId(), inputHasAudio ? "YES" : "NO");
            
            // Step 1: Create individual encoded streams for each resolution
            List<String> encodedStreams = encodeMultipleResolutions(job, inputFile, outputDir, inputHasAudio);
            
            // Step 2: Create DASH manifest from encoded streams
            createDashManifest(job, encodedStreams, outputManifest, inputHasAudio);
            
            log.info("DASH conversion completed successfully for job: {}", job.getId());
            
        } catch (Exception e) {
            log.error("DASH conversion failed for job {}: {}", job.getId(), e.getMessage(), e);
            throw e;
        }
    }
    
    private List<String> encodeMultipleResolutions(ConversionJob job, String inputFile, 
                                                 Path outputDir, boolean inputHasAudio) throws Exception {
        List<ResolutionConfig> resolutions = ResolutionConfig.getDefaultResolutions();
        List<String> encodedStreams = new ArrayList<>();
        
        for (ResolutionConfig config : resolutions) {
            String encodedFile = outputDir.resolve(config.getName() + FFmpegConstants.ENCODED_FILE_SUFFIX).toString();
            encodedStreams.add(encodedFile);
            
            log.info("Creating {} stream for job: {}", config.getName(), job.getId());
            
            ProcessResult result = ProcessExecutor.executeCommand(
                FFmpegCommandBuilder.buildEncodingCommand(ffmpegPath, inputFile, encodedFile, config, inputHasAudio),
                outputDir,
                line -> extractProgress(line, job)
            );
            
            log.info("FFmpeg encode completed for {} with exit code: {}", config.getName(), result.getExitCode());
            
            if (!result.isSuccess()) {
                log.error("FFmpeg encode failed for {}:\n{}", config.getName(), result.getOutput());
                throw new RuntimeException("FFmpeg encoding failed for " + config.getName() + 
                                         " with exit code: " + result.getExitCode());
            }
        }
        
        return encodedStreams;
    }
    
    private void createDashManifest(ConversionJob job, List<String> encodedStreams, 
                                  String outputManifest, boolean inputHasAudio) throws Exception {
        log.info("Creating DASH manifest from encoded streams for job: {}", job.getId());
        
        // Check if the first encoded stream has audio
        boolean hasAudio = false;
        if (inputHasAudio && !encodedStreams.isEmpty()) {
            hasAudio = videoInfoExtractor.hasAudioStream(encodedStreams.get(0));
            if (hasAudio) {
                log.info("Including audio stream for job: {}", job.getId());
            }
        }
        
        ProcessResult result = ProcessExecutor.executeCommand(
            FFmpegCommandBuilder.buildDashCommand(ffmpegPath, encodedStreams, outputManifest, hasAudio),
            Paths.get(outputManifest).getParent()
        );
        
        log.info("DASH creation completed with exit code: {}", result.getExitCode());
        
        if (!result.isSuccess()) {
            log.error("DASH creation failed:\n{}", result.getOutput());
            throw new RuntimeException("DASH creation failed with exit code: " + result.getExitCode());
        }
    }
    
    private void extractProgress(String ffmpegOutput, ConversionJob job) {
        // Extract progress from FFmpeg output if needed
        // This is optional and can be implemented based on requirements
        // For example, parsing "frame=", "fps=", "time=" patterns
    }
    
    private Path createOutputDirectory(ConversionJob job) throws IOException {
        Path outputDir = Paths.get(tempDir, job.getId());
        Files.createDirectories(outputDir);
        return outputDir;
    }
}
