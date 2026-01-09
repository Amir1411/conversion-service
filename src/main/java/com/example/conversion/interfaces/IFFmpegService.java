package com.example.conversion.interfaces;

import com.example.conversion.model.ConversionJob;

import java.util.List;

public interface IFFmpegService {

    void extractVideoInfo(ConversionJob job, String inputFile);

    void convertToDash(ConversionJob job, String inputFile) throws Exception;

    boolean generateThumbnail(String inputFile, String thumbnailPath);

    boolean generateTimelineWithMediaId(String inputFile, String timelinePath, String vttPath, double duration, Long mediaId);

    boolean hasAudioStream(String inputFile);

    List<String> generateMultipleThumbnails(String inputFile, String outputDir, int count, double duration);
}
