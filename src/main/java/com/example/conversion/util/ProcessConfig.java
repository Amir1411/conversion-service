package com.example.conversion.util;

import lombok.Builder;
import lombok.Getter;

import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.function.Consumer;

@Builder
@Getter
public class ProcessConfig {
    private final List<String> command;
    private final Path workingDirectory;
    private final Consumer<String> lineProcessor;
    private final Duration timeout;
    private final boolean redirectErrorStream;
    
    @Builder.Default
    private final boolean logExecution = true;
    
    @Builder.Default
    private final boolean logFailures = true;
}
