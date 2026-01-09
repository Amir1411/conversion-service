package com.example.conversion.util;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.Duration;

@Getter
@AllArgsConstructor
public class ProcessResult {
    private final int exitCode;
    private final String output;
    private final boolean success;
    private final boolean timedOut;
    private final Duration executionTime;
    
    public static ProcessResult success(String output, Duration executionTime) {
        return new ProcessResult(0, output, true, false, executionTime);
    }
    
    public static ProcessResult failure(int exitCode, String output, Duration executionTime) {
        return new ProcessResult(exitCode, output, false, false, executionTime);
    }
    
    public static ProcessResult timeout(String output, Duration executionTime) {
        return new ProcessResult(-1, output, false, true, executionTime);
    }
}
