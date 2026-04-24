package com.linecounter.model;

import java.util.List;

public record ScanResult(
        String       rootPath,
        List<String> excludedExtensions,
        List<ExtensionStat> stats,
        long         totalFiles,
        long         totalLines,
        List<String> warnings,
        long         scanDurationMs
) {}
