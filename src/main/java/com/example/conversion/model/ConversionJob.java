package com.example.conversion.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "conversion_jobs")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConversionJob {
    
    @Id
    private String id;
    
    @Column(name = "media_file_id", nullable = false)
    private Long mediaFileId;
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ConversionStatus status;
    
    @Column(nullable = false)
    @Builder.Default
    private Integer progress = 0;
    
    @Column(name = "progress_message")
    private String progressMessage;
    
    @Column(name = "input_s3_key", nullable = false, length = 500)
    private String inputS3Key;
    
    @Column(name = "output_s3_prefix", length = 500)
    private String outputS3Prefix;
    
    @Column(name = "dash_manifest_url", length = 500)
    private String dashManifestUrl;
    
    @Column(name = "thumbnail_url", length = 500)
    private String thumbnailUrl;
    
    @Column(name = "timeline_url", length = 500)
    private String timelineUrl;
    
    @ElementCollection
    @CollectionTable(name = "timeline_thumbnails", joinColumns = @JoinColumn(name = "job_id"))
    @Column(name = "timeline_url")
    private List<String> timelineThumbnails;
    
    @Column(name = "video_duration")
    private Integer videoDuration;
    
    @Column(name = "video_width")
    private Integer videoWidth;
    
    @Column(name = "video_height")
    private Integer videoHeight;
    
    @Column(name = "video_bitrate")
    private Long videoBitrate;
    
    @Column(name = "video_fps")
    private Double videoFps;
    
    @Column(name = "webhook_url", length = 500)
    private String webhookUrl;
    
    @CreationTimestamp
    @Column(name = "created_at")
    private LocalDateTime createdAt;
    
    @Column(name = "started_at")
    private LocalDateTime startedAt;
    
    @UpdateTimestamp
    @Column(name = "updated_at") 
    private LocalDateTime updatedAt;
    
    @Column(name = "completed_at")
    private LocalDateTime completedAt;
    
    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    public boolean isCompleted() {
        return status == ConversionStatus.COMPLETED;
    }
    
    public boolean isFailed() {
        return status == ConversionStatus.FAILED;
    }
    
    public boolean isProcessing() {
        return status == ConversionStatus.PROCESSING;
    }
    
    public boolean isPending() {
        return status == ConversionStatus.PENDING;
    }
}
