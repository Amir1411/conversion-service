package com.example.conversion.service;

import com.example.conversion.dto.ConversionRequest;
import com.example.conversion.dto.ConversionResponse;
import com.example.conversion.interfaces.IFFmpegService;
import com.example.conversion.interfaces.IWebhookService;
import com.example.conversion.model.ConversionJob;
import com.example.conversion.model.ConversionStatus;
import com.example.conversion.repository.ConversionJobRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

@Service
@RequiredArgsConstructor
@Slf4j
public class ConversionService {
    
    private final ConversionJobRepository jobRepository;
    private final IFFmpegService ffmpegService;
    private final S3Service s3Service;
    private final IWebhookService webhookService;
    
    @Value("${app.conversion.temp-dir:/tmp/conversions}")
    private String tempDir;
    
    @Value("${app.conversion.cleanup-temp-files:true}")
    private boolean cleanupTempFiles;
    
    @Value("${app.s3.output-prefix:converted}")
    private String s3OutputPrefix;

    public ConversionResponse startConversion(ConversionRequest request) {
        log.info("Starting conversion for mediaFileId: {}", request.getMediaFileId());
        
        try {
            String jobId = UUID.randomUUID().toString();
            
            ConversionJob job = ConversionJob.builder()
                    .id(jobId)
                    .mediaFileId(request.getMediaFileId())
                    .status(ConversionStatus.PENDING)
                    .progress(0)
                    .progressMessage("Conversion job created")
                    .inputS3Key(request.getS3InputKey())
                    .webhookUrl(request.getWebhookUrl())
                    .createdAt(LocalDateTime.now())
                    .build();

            job = jobRepository.save(job);
            
            log.info("Conversion job created successfully: jobId={}, mediaFileId={}", 
                     jobId, request.getMediaFileId());

            processConversionAsync(job);
            
            return ConversionResponse.success(jobId, "Conversion job created successfully");
            
        } catch (Exception e) {
            log.error("Failed to start conversion: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to start conversion", e);
        }
    }

    @Async
    public CompletableFuture<Void> processConversionAsync(ConversionJob job) {
        try {
            log.info("Starting async conversion processing for job: {}", job.getId());

            job.setStatus(ConversionStatus.PROCESSING);
            job.setProgress(10);
            job.setProgressMessage("Initializing conversion...");
            job.setStartedAt(LocalDateTime.now());
            jobRepository.save(job);

            Path workingDir = createWorkingDirectory(job);

            job.setProgress(20);
            job.setProgressMessage("Downloading input file...");
            jobRepository.save(job);
            
            String inputFile = downloadInputFile(job, workingDir);

            job.setProgress(30);
            job.setProgressMessage("Extracting video information...");
            jobRepository.save(job);
            
            log.info("Extracting video information for job: {}", job.getId());
            ffmpegService.extractVideoInfo(job, inputFile);
            jobRepository.save(job);
            
            // Step 3: Generate thumbnail
            job.setProgress(40);
            job.setProgressMessage("Generating thumbnail...");
            jobRepository.save(job);
            
            log.info("Generating thumbnail for job: {}", job.getId());
            String thumbnailPath = workingDir.resolve("thumbnail.jpg").toString();
            boolean thumbnailGenerated = ffmpegService.generateThumbnail(inputFile, thumbnailPath);
            if (thumbnailGenerated) {
                job.setThumbnailUrl(thumbnailPath);
                log.info("Thumbnail generated for job: {}", job.getId());
            }

            job.setProgress(50);
            job.setProgressMessage("Generating timeline sprites...");
            jobRepository.save(job);
            
            log.info("Generating timeline for job: {}", job.getId());
            String timelinePath = workingDir.resolve("timeline.jpg").toString();
            String vttPath = workingDir.resolve("timeline.vtt").toString();
            boolean timelineGenerated = ffmpegService.generateTimelineWithMediaId(
                inputFile, timelinePath, vttPath, job.getVideoDuration(), job.getMediaFileId()
            );
            if (timelineGenerated) {
                job.setTimelineUrl(timelinePath);
                log.info("Timeline generated for job: {}", job.getId());
            }

            job.setProgress(60);
            job.setProgressMessage("Generating additional thumbnails...");
            jobRepository.save(job);
            
            if (job.getVideoDuration() > 0) {
                log.info("Generating multiple thumbnails for job: {}", job.getId());
                int thumbnailCount = Math.min(10, Math.max(3, job.getVideoDuration() / 10));
                String thumbDir = workingDir.resolve("thumbnails").toString();
                List<String> thumbnails = ffmpegService.generateMultipleThumbnails(
                    inputFile, thumbDir, thumbnailCount, job.getVideoDuration()
                );
                log.info("Generated {} thumbnails for job: {}", thumbnails.size(), job.getId());

                if (!thumbnails.isEmpty()) {
                    log.debug("Thumbnail paths: {}", thumbnails);
                }
            }

            job.setProgress(70);
            job.setProgressMessage("Converting to DASH format...");
            jobRepository.save(job);
            
            log.info("Converting to DASH for job: {}", job.getId());
            ffmpegService.convertToDash(job, inputFile);

            job.setProgress(90);
            job.setProgressMessage("Finalizing DASH conversion...");
            jobRepository.save(job);

            job.setStatus(ConversionStatus.COMPLETED);
            job.setProgress(100);
            job.setProgressMessage("Conversion completed successfully");
            job.setCompletedAt(LocalDateTime.now());
            jobRepository.save(job);
            
            log.info("Conversion completed successfully for job: {}", job.getId());

            uploadConversionResultsToS3(job);

            webhookService.sendJobCompletionNotification(job);

            cleanupTempFiles(job);
        } catch (Exception e) {
            log.error("Conversion failed for job {}: {}", job.getId(), e.getMessage(), e);

            job.setStatus(ConversionStatus.FAILED);
            job.setProgress(0);
            job.setProgressMessage("Conversion failed: " + e.getMessage());
            job.setErrorMessage(e.getMessage());
            job.setCompletedAt(LocalDateTime.now());
            jobRepository.save(job);

            webhookService.sendJobFailureNotification(job);

            cleanupTempFiles(job);
        }
        return CompletableFuture.completedFuture(null);
    }

    public Optional<ConversionResponse> getJobStatus(String jobId) {
        log.debug("Getting status for job: {}", jobId);
        
        return jobRepository.findById(jobId)
                .map(this::convertToResponse);
    }

    private ConversionResponse convertToResponse(ConversionJob job) {
        return ConversionResponse.builder()
                .jobId(job.getId())
                .mediaFileId(job.getMediaFileId())
                .status(job.getStatus())
                .progress(job.getProgress())
                .progressMessage(job.getProgressMessage())
                .dashManifestUrl(job.getDashManifestUrl())
                .thumbnailUrl(job.getThumbnailUrl())
                .timelineThumbnails(job.getTimelineThumbnails())
                .videoDuration(job.getVideoDuration())
                .videoWidth(job.getVideoWidth())
                .videoHeight(job.getVideoHeight())
                .videoBitrate(job.getVideoBitrate())
                .videoFps(job.getVideoFps())
                .createdAt(job.getCreatedAt())
                .completedAt(job.getCompletedAt())
                .errorMessage(job.getErrorMessage())
                .build();
    }

    private Path createWorkingDirectory(ConversionJob job) throws IOException {
        Path workingDir = Paths.get(tempDir, job.getId());
        Files.createDirectories(workingDir);
        log.debug("Created working directory: {}", workingDir);
        return workingDir;
    }
    
    private String downloadInputFile(ConversionJob job, Path workingDir) throws IOException {
        String inputFile = s3Service.downloadFile(job.getInputS3Key(), job.getId());
        log.info("Downloaded input file for job {}: {}", job.getId(), inputFile);
        return inputFile;
    }

    private void cleanupTempFiles(ConversionJob job) {
        if (!cleanupTempFiles) {
            log.debug("Cleanup disabled by configuration for job: {}", job.getId());
            return;
        }
        
        try {
            Path workingDir = Paths.get(tempDir, job.getId());
            if (Files.exists(workingDir)) {
                deleteDirectoryRecursively(workingDir);
                log.info("Successfully cleaned up temporary files for job: {}", job.getId());
            } else {
                log.debug("Working directory does not exist for job: {}", job.getId());
            }
        } catch (Exception e) {
            log.warn("Failed to cleanup temporary files for job {}: {}", job.getId(), e.getMessage());
        }
    }

    private void deleteDirectoryRecursively(Path directory) throws IOException {
        if (Files.exists(directory)) {
            Files.walk(directory)
                .sorted((path1, path2) -> path2.compareTo(path1)) // Reverse order to delete files before directories
                .forEach(path -> {
                    try {
                        Files.delete(path);
                        log.debug("Deleted: {}", path);
                    } catch (IOException e) {
                        log.warn("Failed to delete: {}", path, e);
                    }
                });
        }
    }

    private void uploadConversionResultsToS3(ConversionJob job) {
        try {
            log.info("Starting S3 upload for job: {}", job.getId());
            Path workingDir = Paths.get(tempDir, job.getId());

            String s3OutputPrefix = generateS3OutputPrefix(job);

            uploadDashContent(job, workingDir, s3OutputPrefix);

            uploadThumbnail(job, workingDir, s3OutputPrefix);

            uploadTimelineContent(job, workingDir, s3OutputPrefix);

            uploadAdditionalThumbnails(job, workingDir, s3OutputPrefix);

            job.setOutputS3Prefix(s3OutputPrefix);
            jobRepository.save(job);
            
            log.info("Successfully uploaded all conversion results to S3 for job: {}", job.getId());
            
        } catch (Exception e) {
            log.error("Failed to upload conversion results to S3 for job {}: {}", job.getId(), e.getMessage(), e);
        }
    }

    private void uploadDashContent(ConversionJob job, Path workingDir, String s3OutputPrefix) throws IOException {
        log.info("Uploading DASH content for job: {}", job.getId());

        String dashS3Prefix = s3OutputPrefix + "/dash";
        String dashLocalDir = workingDir.toString();
        
        String manifestUrl = s3Service.uploadDirectory(dashLocalDir, dashS3Prefix);
        job.setDashManifestUrl(manifestUrl);
        
        log.info("DASH content uploaded for job {}: {}", job.getId(), manifestUrl);
    }

    private void uploadThumbnail(ConversionJob job, Path workingDir, String s3OutputPrefix) {
        try {
            Path thumbnailPath = workingDir.resolve("thumbnail.jpg");
            if (Files.exists(thumbnailPath)) {
                String thumbnailS3Key = s3OutputPrefix + "/thumbnail.jpg";
                String thumbnailUrl = s3Service.uploadThumbnail(thumbnailPath.toString(), thumbnailS3Key);
                
                job.setThumbnailUrl(thumbnailUrl);
                log.info("Thumbnail uploaded for job {}: {}", job.getId(), thumbnailUrl);
            }
        } catch (Exception e) {
            log.warn("Failed to upload thumbnail for job {}: {}", job.getId(), e.getMessage());
        }
    }

    private void uploadTimelineContent(ConversionJob job, Path workingDir, String s3OutputPrefix) {
        try {
            Path timelinePath = workingDir.resolve("timeline.jpg");
            if (Files.exists(timelinePath)) {
                String timelineS3Key = s3OutputPrefix + "/timeline.jpg";
                String timelineUrl = s3Service.uploadFile(timelinePath.toString(), timelineS3Key);
                job.setTimelineUrl(timelineUrl);
                log.info("Timeline sprite uploaded for job {}: {}", job.getId(), timelineUrl);
            }

            Path vttPath = workingDir.resolve("timeline.vtt");
            if (Files.exists(vttPath)) {
                String vttS3Key = s3OutputPrefix + "/timeline.vtt";
                String vttUrl = s3Service.uploadFile(vttPath.toString(), vttS3Key);
                log.info("Timeline VTT uploaded for job {}: {}", job.getId(), vttUrl);
            }
            
        } catch (Exception e) {
            log.warn("Failed to upload timeline content for job {}: {}", job.getId(), e.getMessage());
        }
    }

    private void uploadAdditionalThumbnails(ConversionJob job, Path workingDir, String s3OutputPrefix) {
        try {
            Path thumbnailsDir = workingDir.resolve("thumbnails");
            if (Files.exists(thumbnailsDir) && Files.isDirectory(thumbnailsDir)) {
                String thumbnailsS3Prefix = s3OutputPrefix + "/thumbnails/";
                String thumbnailsBaseUrl = s3Service.uploadTimelineThumbnails(thumbnailsDir.toString(), thumbnailsS3Prefix);

                log.info("Additional thumbnails uploaded for job {}: {}", job.getId(), thumbnailsBaseUrl);
            }
        } catch (Exception e) {
            log.warn("Failed to upload additional thumbnails for job {}: {}", job.getId(), e.getMessage());
        }
    }

    private String generateS3OutputPrefix(ConversionJob job) {
        String datePrefix = job.getCreatedAt().toLocalDate().toString().replace("-", "/");
        return String.format("%s/%s/%s", s3OutputPrefix, datePrefix, job.getId());
    }
}
