package com.accounting.template.dto.request;

public class VerifikasiRequest {

    private String alasan;
    private String alasanRevisi;

    public VerifikasiRequest() {}

    public String getAlasan() { return alasan; }
    public void setAlasan(String alasan) { this.alasan = alasan; }
    public String getAlasanRevisi() { return alasanRevisi; }
    public void setAlasanRevisi(String alasanRevisi) { this.alasanRevisi = alasanRevisi; }

    @Override
    public String toString() { return "VerifikasiRequest{alasan='" + alasan + "', alasanRevisi='" + alasanRevisi + "'}"; }
}
