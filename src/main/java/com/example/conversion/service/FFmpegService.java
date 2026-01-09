package com.example.conversion.service;

import com.example.conversion.interfaces.IFFmpegService;
import com.example.conversion.model.ConversionJob;
import com.example.conversion.service.components.DashConverter;
import com.example.conversion.service.components.ThumbnailGenerator;
import com.example.conversion.service.components.VideoInfoExtractor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@Slf4j
@RequiredArgsConstructor
public class FFmpegService implements IFFmpegService {
    
    private final VideoInfoExtractor videoInfoExtractor;
    private final ThumbnailGenerator thumbnailGenerator;
    private final DashConverter dashConverter;
    
    @Override
    public void extractVideoInfo(ConversionJob job, String inputFile) {
        videoInfoExtractor.extractVideoInfo(job, inputFile);
    }
    
    @Override
    public boolean generateThumbnail(String inputFile, String thumbnailPath) {
        return thumbnailGenerator.generateThumbnail(inputFile, thumbnailPath);
    }

    public boolean generateTimelineWithMediaId(String inputFile, String timelinePath, String vttPath, 
                                             double duration, Long mediaId) {
        return thumbnailGenerator.generateTimelineWithMediaId(inputFile, timelinePath, vttPath, duration, mediaId);
    }
    
    @Override
    public boolean hasAudioStream(String inputFile) {
        return videoInfoExtractor.hasAudioStream(inputFile);
    }
    
    @Override
    public List<String> generateMultipleThumbnails(String inputFile, String outputDir, int count, double duration) {
        return thumbnailGenerator.generateMultipleThumbnails(inputFile, outputDir, count, duration);
    }
    
    @Override
    public void convertToDash(ConversionJob job, String inputFile) throws Exception {
        dashConverter.convertToDash(job, inputFile);
    }
}
