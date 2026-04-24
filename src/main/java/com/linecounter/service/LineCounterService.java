package com.linecounter.service;

import com.linecounter.model.ExtensionStat;
import com.linecounter.model.ScanRequest;
import com.linecounter.model.ScanResult;
import org.springframework.stereotype.Service;

import java.io.*;
import java.nio.file.*;
import java.util.*;

@Service
public class LineCounterService {

    public ScanResult scan(ScanRequest request) throws IOException {
        Set<String>  exclude  = parseExcludes(request.getExclude());
        Path         rootPath = Paths.get(request.getPath()).toAbsolutePath().normalize();

        if (!Files.exists(rootPath))
            throw new IllegalArgumentException("Path does not exist: " + rootPath);
        if (!Files.isDirectory(rootPath))
            throw new IllegalArgumentException("Path is not a directory: " + rootPath);

        Map<String, long[]> statsMap = new TreeMap<>();
        List<String>        warnings = new ArrayList<>();
        long start = System.currentTimeMillis();

        Files.walk(rootPath)
             .filter(Files::isRegularFile)
             .filter(p -> !exclude.contains(extension(p.getFileName().toString())))
             .forEach(p -> processFile(p, statsMap, warnings));

        long duration = System.currentTimeMillis() - start;

        // Build sorted stat list
        List<ExtensionStat> stats = new ArrayList<>();
        long totalFiles = 0, totalLines = 0;
        for (Map.Entry<String, long[]> e : statsMap.entrySet()) {
            stats.add(new ExtensionStat(e.getKey(), e.getValue()[0], e.getValue()[1]));
            totalFiles += e.getValue()[0];
            totalLines += e.getValue()[1];
        }
        stats.sort(Comparator.comparingLong(ExtensionStat::lineCount).reversed());

        List<String> excludeList = new ArrayList<>(exclude);
        Collections.sort(excludeList);

        return new ScanResult(rootPath.toString(), excludeList,
                              stats, totalFiles, totalLines, warnings, duration);
    }

    private void processFile(Path path, Map<String, long[]> stats, List<String> warnings) {
        String ext = extension(path.getFileName().toString());
        try {
            long lines = countNonBlankLines(path);
            stats.computeIfAbsent(ext, k -> new long[2]);
            stats.get(ext)[0]++;
            stats.get(ext)[1] += lines;
        } catch (AccessDeniedException e) {
            warnings.add("Permission denied: " + path);
        } catch (IOException e) {
            warnings.add("Skipped (" + e.getClass().getSimpleName() + "): " + path);
        }
    }

    private long countNonBlankLines(Path path) throws IOException {
        long count = 0;
        try (BufferedReader reader = Files.newBufferedReader(path)) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (!line.isBlank()) count++;
            }
        }
        return count;
    }

    private String extension(String filename) {
        int dot = filename.lastIndexOf('.');
        return (dot > 0 && dot < filename.length() - 1)
                ? filename.substring(dot + 1).toLowerCase()
                : "(no extension)";
    }

    private Set<String> parseExcludes(String exclude) {
        Set<String> result = new HashSet<>();
        if (exclude != null && !exclude.isBlank()) {
            for (String ext : exclude.split(",")) {
                String t = ext.trim().toLowerCase();
                if (!t.isEmpty()) result.add(t);
            }
        }
        return result;
    }
}
