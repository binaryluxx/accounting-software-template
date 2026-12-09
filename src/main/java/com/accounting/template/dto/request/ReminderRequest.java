package com.accounting.template.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public class ReminderRequest {

    @NotBlank(message = "Hari reminder wajib dipilih")
    private String hari;

    @NotEmpty(message = "Minimal pilih 1 mitra")
    private List<String> mitraIds;

    public String getHari() {
        return hari;
    }

    public void setHari(String hari) {
        this.hari = hari;
    }

    public List<String> getMitraIds() {
        return mitraIds;
    }

    public void setMitraIds(List<String> mitraIds) {
        this.mitraIds = mitraIds;
    }
}
