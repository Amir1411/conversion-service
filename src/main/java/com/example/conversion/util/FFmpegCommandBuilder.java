package com.example.conversion.util;

import com.example.conversion.config.FFmpegConstants;
import com.example.conversion.model.ResolutionConfig;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class FFmpegCommandBuilder {
    
    public static List<String> buildProbeCommand(String inputFile) {
        return Arrays.asList(
            "ffprobe",
            "-v", "quiet",
            "-print_format", "json",
            "-show_format",
            "-show_streams",
            inputFile
        );
    }
    
    public static List<String> buildDurationProbeCommand(String inputFile) {
        return Arrays.asList(
            "ffprobe", "-v", "quiet", "-show_entries", "format=duration",
            "-of", "csv=p=0", inputFile
        );
    }
    
    public static List<String> buildAudioProbeCommand(String inputFile) {
        return Arrays.asList(
            "ffprobe", "-v", "quiet", "-select_streams", "a",
            "-show_entries", "stream=index", "-of", "csv=p=0",
            inputFile
        );
    }
    
    public static List<String> buildThumbnailCommand(String ffmpegPath, String inputFile, 
                                                   String outputPath, String timestamp) {
        return Arrays.asList(
            ffmpegPath,
            "-i", inputFile,
            "-ss", timestamp,
            "-vf", String.format("scale=%d:%d", 
                   FFmpegConstants.DEFAULT_THUMBNAIL_WIDTH, 
                   FFmpegConstants.DEFAULT_THUMBNAIL_HEIGHT),
            "-vframes", "1",
            "-q:v", String.valueOf(FFmpegConstants.DEFAULT_THUMBNAIL_QUALITY),
            "-y",
            outputPath
        );
    }
    
    public static List<String> buildTimelineCommand(String ffmpegPath, String inputFile, 
                                                  String outputPath, int cols, int rows) {
        return Arrays.asList(
            ffmpegPath,
            "-i", inputFile,
            "-vf", String.format("fps=1/2,scale=%d:%d,tile=%dx%d", 
                   FFmpegConstants.TIMELINE_THUMBNAIL_WIDTH,
                   FFmpegConstants.TIMELINE_THUMBNAIL_HEIGHT,
                   cols, rows),
            "-y",
            outputPath
        );
    }
    
    public static List<String> buildEncodingCommand(String ffmpegPath, String inputFile, 
                                                  String outputFile, ResolutionConfig config, 
                                                  boolean hasAudio) {
        List<String> command = new ArrayList<>(Arrays.asList(
            ffmpegPath,
            "-i", inputFile,
            "-c:v", FFmpegConstants.VIDEO_CODEC,
            "-preset", FFmpegConstants.PRESET,
            "-s", config.getResolution(),
            "-b:v", config.getBitrate(),
            "-aspect", FFmpegConstants.ASPECT_RATIO,
            "-sar", FFmpegConstants.SAMPLE_ASPECT_RATIO,
            "-pix_fmt", FFmpegConstants.PIXEL_FORMAT,
            "-movflags", "+faststart"
        ));
        
        if (hasAudio) {
            command.addAll(Arrays.asList(
                "-c:a", FFmpegConstants.AUDIO_CODEC,
                "-b:a", FFmpegConstants.AUDIO_BITRATE,
                "-ac", String.valueOf(FFmpegConstants.AUDIO_CHANNELS),
                "-ar", String.valueOf(FFmpegConstants.AUDIO_SAMPLE_RATE),
                "-profile:a", FFmpegConstants.AUDIO_PROFILE,
                "-aac_coder", FFmpegConstants.AUDIO_CODER,
                "-strict", "-2"
            ));
        } else {
            command.add("-an");
        }
        
        command.addAll(Arrays.asList("-y", outputFile));
        return command;
    }
    
    public static List<String> buildDashCommand(String ffmpegPath, List<String> inputFiles, 
                                              String outputManifest, boolean hasAudio) {
        List<String> command = new ArrayList<>();
        command.add(ffmpegPath);
        
        // Add input files
        for (String inputFile : inputFiles) {
            command.add("-i");
            command.add(inputFile);
        }
        
        // Map video streams
        for (int i = 0; i < inputFiles.size(); i++) {
            command.add("-map");
            command.add(i + ":v:0");
        }
        
        // Map audio if available
        if (hasAudio) {
            command.add("-map");
            command.add("0:a:0");
        }
        
        String adaptationSets = hasAudio ? "id=0,streams=v id=1,streams=a" : "id=0,streams=v";
        
        command.addAll(Arrays.asList(
            "-c:v", "copy",
            "-c:a", "copy",
            "-f", "dash",
            "-seg_duration", String.valueOf(FFmpegConstants.DASH_SEGMENT_DURATION),
            "-use_template", "1",
            "-use_timeline", "1",
            "-init_seg_name", FFmpegConstants.INIT_SEGMENT_PATTERN,
            "-media_seg_name", FFmpegConstants.MEDIA_SEGMENT_PATTERN,
            "-adaptation_sets", adaptationSets,
            "-single_file", "0",
            "-y",
            outputManifest
        ));
        
        return command;
    }
}
