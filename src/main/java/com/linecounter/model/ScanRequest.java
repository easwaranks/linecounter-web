package com.linecounter.model;

import jakarta.validation.constraints.NotBlank;

public class ScanRequest {

    @NotBlank(message = "Directory path is required")
    private String path;

    private String exclude;

    public ScanRequest() {}

    public ScanRequest(String path, String exclude) {
        this.path    = path;
        this.exclude = exclude;
    }

    public String getPath()    { return path; }
    public String getExclude() { return exclude; }

    public void setPath(String path)       { this.path    = path; }
    public void setExclude(String exclude) { this.exclude = exclude; }
}
