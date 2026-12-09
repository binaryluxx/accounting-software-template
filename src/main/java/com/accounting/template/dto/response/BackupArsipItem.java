package com.accounting.template.dto.response;

public class BackupArsipItem {

    private String relativePath;
    private String folderBulan;
    private String namaFile;
    private String ukuranLabel;
    private String updatedAtLabel;

    public String getRelativePath() {
        return relativePath;
    }

    public void setRelativePath(String relativePath) {
        this.relativePath = relativePath;
    }

    public String getFolderBulan() {
        return folderBulan;
    }

    public void setFolderBulan(String folderBulan) {
        this.folderBulan = folderBulan;
    }

    public String getNamaFile() {
        return namaFile;
    }

    public void setNamaFile(String namaFile) {
        this.namaFile = namaFile;
    }

    public String getUkuranLabel() {
        return ukuranLabel;
    }

    public void setUkuranLabel(String ukuranLabel) {
        this.ukuranLabel = ukuranLabel;
    }

    public String getUpdatedAtLabel() {
        return updatedAtLabel;
    }

    public void setUpdatedAtLabel(String updatedAtLabel) {
        this.updatedAtLabel = updatedAtLabel;
    }
}
