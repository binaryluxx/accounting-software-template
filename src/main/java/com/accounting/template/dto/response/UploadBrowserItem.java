package com.accounting.template.dto.response;

public class UploadBrowserItem {

    private String name;
    private String relativePath;
    private boolean directory;
    private String sizeLabel;
    private String updatedAtLabel;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getRelativePath() {
        return relativePath;
    }

    public void setRelativePath(String relativePath) {
        this.relativePath = relativePath;
    }

    public boolean isDirectory() {
        return directory;
    }

    public void setDirectory(boolean directory) {
        this.directory = directory;
    }

    public String getSizeLabel() {
        return sizeLabel;
    }

    public void setSizeLabel(String sizeLabel) {
        this.sizeLabel = sizeLabel;
    }

    public String getUpdatedAtLabel() {
        return updatedAtLabel;
    }

    public void setUpdatedAtLabel(String updatedAtLabel) {
        this.updatedAtLabel = updatedAtLabel;
    }
}
