package com.example.conversion.util;

import lombok.extern.slf4j.Slf4j;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

@Slf4j
public class ProcessExecutor {
    
    // Convenience methods for backward compatibility
    public static ProcessResult executeCommand(List<String> command) throws IOException, InterruptedException {
        return executeCommand(ProcessConfig.builder().command(command).build());
    }
    
    public static ProcessResult executeCommand(List<String> command, Path workingDirectory) 
            throws IOException, InterruptedException {
        return executeCommand(ProcessConfig.builder()
                .command(command)
                .workingDirectory(workingDirectory)
                .build());
    }
    
    public static ProcessResult executeCommand(List<String> command, Path workingDirectory, 
                                             Consumer<String> lineProcessor) 
            throws IOException, InterruptedException {
        return executeCommand(ProcessConfig.builder()
                .command(command)
                .workingDirectory(workingDirectory)
                .lineProcessor(lineProcessor)
                .build());
    }
    
    // Main execution method with full configuration
    public static ProcessResult executeCommand(ProcessConfig config) throws IOException, InterruptedException {
        if (config.getCommand() == null || config.getCommand().isEmpty()) {
            throw new IllegalArgumentException("Command cannot be null or empty");
        }

        long startTime = System.currentTimeMillis();
        
        if (config.isLogExecution()) {
            log.debug("Executing command: {}", String.join(" ", config.getCommand()));
        }
        
        ProcessBuilder builder = new ProcessBuilder(config.getCommand());        if (config.getWorkingDirectory() != null) {
            builder.directory(config.getWorkingDirectory().toFile());
        }
        
        builder.redirectErrorStream(config.isRedirectErrorStream());
        
        Process process = builder.start();
        StringBuilder output = new StringBuilder();
        
        // Handle process output
        Thread outputReader = new Thread(() -> {
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    output.append(line).append("\n");
                    if (config.getLineProcessor() != null) {
                        config.getLineProcessor().accept(line);
                    }
                }
            } catch (IOException e) {
                log.warn("Error reading process output: {}", e.getMessage());
            }
        });
        
        outputReader.start();
        
        boolean finished;
        if (config.getTimeout() != null) {
            finished = process.waitFor(config.getTimeout().toMillis(), TimeUnit.MILLISECONDS);
        } else {
            process.waitFor();
            finished = true;
        }
        
        outputReader.join(1000); // Wait up to 1 second for output reader to finish
        
        long endTime = System.currentTimeMillis();
        Duration executionTime = Duration.ofMillis(endTime - startTime);
        
        ProcessResult result;
        
        if (!finished) {
            // Process timed out
            process.destroyForcibly();
            result = ProcessResult.timeout(output.toString(), executionTime);
            if (config.isLogFailures()) {
                log.warn("Command timed out after {}: {}", config.getTimeout(), String.join(" ", config.getCommand()));
            }
        } else {
            int exitCode = process.exitValue();
            result = exitCode == 0 
                ? ProcessResult.success(output.toString(), executionTime)
                : ProcessResult.failure(exitCode, output.toString(), executionTime);
                
            if (config.isLogExecution()) {
                log.debug("Command completed in {}ms with exit code: {}", 
                         System.currentTimeMillis() - startTime, exitCode);
            }
            
            if (!result.isSuccess() && config.isLogFailures()) {
                log.warn("Command failed with exit code {}: {}", exitCode, String.join(" ", config.getCommand()));
                log.warn("Output: {}", result.getOutput());
            }
        }
        
        return result;
    }
    
    // Simplified method for single line output
    public static String executeForSingleLineOutput(List<String> command) 
            throws IOException, InterruptedException {
        return executeForSingleLineOutput(command, null);
    }
    
    public static String executeForSingleLineOutput(List<String> command, Duration timeout) 
            throws IOException, InterruptedException {
        ProcessConfig config = ProcessConfig.builder()
                .command(command)
                .timeout(timeout)
                .logExecution(false)
                .logFailures(false)
                .build();
                
        ProcessResult result = executeCommand(config);
        
        if (result.isTimedOut()) {
            throw new InterruptedException("Command timed out: " + String.join(" ", command));
        }
        
        if (!result.isSuccess()) {
            log.debug("Single line command failed: {}", String.join(" ", command));
        }
        
        String output = result.getOutput().trim();
        return output.lines().findFirst().orElse(null);
    }
}
