package com.example.conversion.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Service for S3 file operations - downloading input videos and uploading processed content.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class S3Service {

    @Value("${app.storage.s3.bucket}")
    private String bucketName;

    @Value("${app.storage.s3.region}")
    private String region;

    @Value("${app.storage.s3.access-key:}")
    private String accessKey;

    @Value("${app.storage.s3.secret-key:}")
    private String secretKey;

    @Value("${app.conversion.temp-dir:/tmp/conversions}")
    private String tempDir;

    private S3Client s3Client;

    /**
     * Initialize S3 client.
     */
    private S3Client getS3Client() {
        if (s3Client == null) {
            if (accessKey != null && !accessKey.isEmpty()) {
                // Use provided credentials
                AwsBasicCredentials credentials = AwsBasicCredentials.create(accessKey, secretKey);
                s3Client = S3Client.builder()
                        .region(Region.of(region))
                        .credentialsProvider(StaticCredentialsProvider.create(credentials))
                        .build();
            } else {
                // Use default credential chain (IAM roles, etc.)
                s3Client = S3Client.builder()
                        .region(Region.of(region))
                        .build();
            }
        }
        return s3Client;
    }

    /**
     * Download file from S3 to local temporary directory.
     */
    public String downloadFile(String s3Key, String jobId) throws IOException {
        log.info("Downloading file from S3: bucket={}, key={}", bucketName, s3Key);
        
        // Create temp directory for this job
        String jobTempDir = tempDir + "/" + jobId;
        Files.createDirectories(Paths.get(jobTempDir));
        
        // Extract filename from S3 key
        String filename = s3Key.substring(s3Key.lastIndexOf("/") + 1);
        String localPath = jobTempDir + "/" + filename;
        
        try {
            GetObjectRequest getRequest = GetObjectRequest.builder()
                    .bucket(bucketName)
                    .key(s3Key)
                    .build();
            
            // Download file
            try (InputStream inputStream = getS3Client().getObject(getRequest);
                 FileOutputStream outputStream = new FileOutputStream(localPath)) {
                
                inputStream.transferTo(outputStream);
            }
            
            log.info("File downloaded successfully: {}", localPath);
            return localPath;
            
        } catch (Exception e) {
            log.error("Failed to download file from S3: {}", e.getMessage(), e);
            throw new IOException("Failed to download file from S3: " + s3Key, e);
        }
    }

    /**
     * Upload file to S3.
     */
    public String uploadFile(String localPath, String s3Key) throws IOException {
        log.info("Uploading file to S3: local={}, s3Key={}", localPath, s3Key);
        
        try {
            File file = new File(localPath);
            if (!file.exists()) {
                throw new IOException("Local file does not exist: " + localPath);
            }
            
            PutObjectRequest putRequest = PutObjectRequest.builder()
                    .bucket(bucketName)
                    .key(s3Key)
                    .contentType(getContentType(localPath))
                    .build();
            
            getS3Client().putObject(putRequest, RequestBody.fromFile(file));
            
            String s3Url = String.format("https://%s.s3.%s.amazonaws.com/%s", 
                                       bucketName, region, s3Key);
            
            log.info("File uploaded successfully: {}", s3Url);
            return s3Url;
            
        } catch (Exception e) {
            log.error("Failed to upload file to S3: {}", e.getMessage(), e);
            throw new IOException("Failed to upload file to S3: " + localPath, e);
        }
    }

    /**
     * Upload directory contents to S3 (for DASH output).
     */
    public String uploadDirectory(String localDir, String s3Prefix) throws IOException {
        log.info("Uploading directory to S3: local={}, s3Prefix={}", localDir, s3Prefix);
        
        Path dirPath = Paths.get(localDir);
        if (!Files.exists(dirPath) || !Files.isDirectory(dirPath)) {
            throw new IOException("Local directory does not exist: " + localDir);
        }
        
        final String[] manifestS3Key = {null}; // Use array to allow modification in lambda
        
        try {
            Files.walk(dirPath)
                    .filter(Files::isRegularFile)
                    .forEach(file -> {
                        try {
                            String relativePath = dirPath.relativize(file).toString().replace("\\", "/");
                            String fileName = file.getFileName().toString();
                            
                            String s3Key;
                            if ("manifest.mpd".equals(fileName)) {
                                s3Key = s3Prefix + "/manifest.mpd";
                                manifestS3Key[0] = s3Key;
                                log.info("Uploading manifest.mpd directly to: {}", s3Key);
                            } else {
                                s3Key = s3Prefix + "/" + relativePath;
                            }
                            
                            uploadFile(file.toString(), s3Key);
                        } catch (IOException e) {
                            log.error("Failed to upload file: {}", file, e);
                            throw new RuntimeException("Upload failed", e);
                        }
                    });
            
            String manifestUrl;
            if (manifestS3Key[0] != null) {
                manifestUrl = String.format("https://%s.s3.%s.amazonaws.com/%s", 
                                          bucketName, region, manifestS3Key[0]);
                log.info("Using tracked manifest location: {}", manifestS3Key[0]);
            } else {
                manifestUrl = String.format("https://%s.s3.%s.amazonaws.com/%s/manifest.mpd", 
                                          bucketName, region, s3Prefix);
                log.warn("No manifest.mpd found during upload, using fallback URL");
            }
            
            log.info("Directory uploaded successfully, manifest URL: {}", manifestUrl);
            return manifestUrl;
            
        } catch (Exception e) {
            log.error("Failed to upload directory to S3: {}", e.getMessage(), e);
            throw new IOException("Failed to upload directory to S3: " + localDir, e);
        }
    }

    /**
     * Upload thumbnail file to S3.
     */
    public String uploadThumbnail(String localPath, String s3Key) throws IOException {
        log.info("Uploading thumbnail to S3: local={}, s3Key={}", localPath, s3Key);
        return uploadFile(localPath, "thumbnails/" + s3Key);
    }

    /**
     * Upload timeline thumbnails to S3.
     */
    public String uploadTimelineThumbnails(String localDir, String s3Prefix) throws IOException {
        log.info("Uploading timeline thumbnails to S3: local={}, s3Prefix={}", localDir, s3Prefix);
        return uploadDirectory(localDir, "timeline/" + s3Prefix);
    }

    /**
     * Clean up temporary files.
     */
    public void cleanupTempFiles(String jobId) {
        String jobTempDir = tempDir + "/" + jobId;
        try {
            Path dirPath = Paths.get(jobTempDir);
            if (Files.exists(dirPath)) {
                Files.walk(dirPath)
                        .sorted((a, b) -> b.compareTo(a)) // Delete files before directories
                        .forEach(path -> {
                            try {
                                Files.deleteIfExists(path);
                            } catch (IOException e) {
                                log.warn("Failed to delete temp file: {}", path, e);
                            }
                        });
                log.info("Cleaned up temp files for job: {}", jobId);
            }
        } catch (IOException e) {
            log.warn("Failed to cleanup temp files for job: {}", jobId, e);
        }
    }

    /**
     * Determine content type based on file extension.
     */
    private String getContentType(String filePath) {
        String extension = filePath.substring(filePath.lastIndexOf(".") + 1).toLowerCase();
        
        return switch (extension) {
            case "mp4" -> "video/mp4";
            case "mpd" -> "application/dash+xml";
            case "m4s" -> "video/mp4";
            case "jpg", "jpeg" -> "image/jpeg";
            case "png" -> "image/png";
            default -> "application/octet-stream";
        };
    }
}
