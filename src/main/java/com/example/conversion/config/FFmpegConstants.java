package com.example.conversion.config;

public final class FFmpegConstants {
    
    // Video processing constants
    public static final int DEFAULT_THUMBNAIL_WIDTH = 320;
    public static final int DEFAULT_THUMBNAIL_HEIGHT = 180;
    public static final int TIMELINE_THUMBNAIL_WIDTH = 160;
    public static final int TIMELINE_THUMBNAIL_HEIGHT = 90;
    public static final int TIMELINE_COLUMNS = 10;
    public static final int MAX_TIMELINE_THUMBNAILS = 120;
    public static final int MIN_TIMELINE_THUMBNAILS = 10;
    public static final double THUMBNAIL_INTERVAL_SECONDS = 2.0;
    
    // VTT constants
    public static final int MAX_CHAPTERS = 6;
    public static final double MIN_CHAPTER_DURATION = 10.0;
    public static final String[] CHAPTER_NAMES = {
        "Intro", "Section 1", "Section 2", "Section 3", 
        "Section 4", "Section 5", "Section 6", "Outro"
    };
    
    // DASH encoding constants
    public static final String VIDEO_CODEC = "libx264";
    public static final String AUDIO_CODEC = "aac";
    public static final String PRESET = "ultrafast";
    public static final String PIXEL_FORMAT = "yuv420p";
    public static final String ASPECT_RATIO = "16:9";
    public static final String SAMPLE_ASPECT_RATIO = "1:1";
    public static final String AUDIO_BITRATE = "128k";
    public static final int AUDIO_CHANNELS = 2;
    public static final int AUDIO_SAMPLE_RATE = 44100;
    public static final String AUDIO_PROFILE = "aac_low";
    public static final String AUDIO_CODER = "twoloop";
    public static final int DASH_SEGMENT_DURATION = 4;
    
    // File patterns
    public static final String THUMBNAIL_FILENAME_PATTERN = "thumb_%03d.jpg";
    public static final String ENCODED_FILE_SUFFIX = "_encoded.mp4";
    public static final String MANIFEST_FILENAME = "manifest.mpd";
    public static final String INIT_SEGMENT_PATTERN = "init-$RepresentationID$.m4s";
    public static final String MEDIA_SEGMENT_PATTERN = "chunk-$RepresentationID$-$Number$.m4s";
    
    // Default values
    public static final double DEFAULT_FALLBACK_DURATION = 10.0;
    public static final String DEFAULT_TIMESTAMP_OFFSET = "00:00:02";
    public static final int DEFAULT_THUMBNAIL_QUALITY = 2;
    
    private FFmpegConstants() {
        // Utility class
    }
}
