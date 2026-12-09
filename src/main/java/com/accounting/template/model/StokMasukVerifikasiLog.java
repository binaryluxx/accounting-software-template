package com.accounting.template.model;

import org.springframework.data.mongodb.core.mapping.Field;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class StokMasukVerifikasiLog {

    private String aksi;
    private String status;
    private String pesan;
    @Field("items_sebelum")
    private List<ItemStokMasuk> itemsSebelum = new ArrayList<>();
    @Field("items_sesudah")
    private List<ItemStokMasuk> itemsSesudah = new ArrayList<>();
    @Field("diproses_oleh")
    private String diprosesOleh;
    @Field("diproses_at")
    private LocalDateTime diprosesAt;

    public String getAksi() { return aksi; }
    public void setAksi(String aksi) { this.aksi = aksi; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getPesan() { return pesan; }
    public void setPesan(String pesan) { this.pesan = pesan; }

    public List<ItemStokMasuk> getItemsSebelum() { return itemsSebelum; }
    public void setItemsSebelum(List<ItemStokMasuk> itemsSebelum) { this.itemsSebelum = itemsSebelum; }

    public List<ItemStokMasuk> getItemsSesudah() { return itemsSesudah; }
    public void setItemsSesudah(List<ItemStokMasuk> itemsSesudah) { this.itemsSesudah = itemsSesudah; }

    public String getDiprosesOleh() { return diprosesOleh; }
    public void setDiprosesOleh(String diprosesOleh) { this.diprosesOleh = diprosesOleh; }

    public LocalDateTime getDiprosesAt() { return diprosesAt; }
    public void setDiprosesAt(LocalDateTime diprosesAt) { this.diprosesAt = diprosesAt; }
}
