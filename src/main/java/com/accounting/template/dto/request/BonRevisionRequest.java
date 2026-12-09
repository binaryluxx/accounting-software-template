package com.accounting.template.dto.request;

import java.util.ArrayList;
import java.util.List;

public class BonRevisionRequest {

    private Long diskon;
    private String keterangan;
    private List<BonRevisionDetailRequest> items = new ArrayList<>();

    public Long getDiskon() { return diskon; }
    public void setDiskon(Long diskon) { this.diskon = diskon; }
    public String getKeterangan() { return keterangan; }
    public void setKeterangan(String keterangan) { this.keterangan = keterangan; }
    public List<BonRevisionDetailRequest> getItems() { return items; }
    public void setItems(List<BonRevisionDetailRequest> items) { this.items = items; }
}
