package com.example.conversion.interfaces;

import java.io.InputStream;

public interface IS3Service {

    InputStream downloadFile(String s3Key) throws Exception;

    String uploadFile(String s3Key, String localFilePath) throws Exception;

    String uploadFile(String s3Key, String localFilePath, String contentType) throws Exception;

    boolean deleteFile(String s3Key) throws Exception;

    String generatePresignedUrl(String s3Key, int expirationMinutes) throws Exception;

    boolean fileExists(String s3Key) throws Exception;
}
