package com.linecounter.model;

public record ExtensionStat(String extension, long fileCount, long lineCount) {

    public double sharePct(long totalLines) {
        return totalLines == 0 ? 0.0 : lineCount * 100.0 / totalLines;
    }
}
