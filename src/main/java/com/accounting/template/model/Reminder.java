package com.accounting.template.model;

import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Document(collection = "reminder")
public class Reminder {

    @Id
    private String id;

    @Indexed(unique = true)
    private String hari;

    @Field("mitra_ids")
    private List<String> mitraIds = new ArrayList<>();

    @Field("mitra_nama_list")
    private List<String> mitraNamaList = new ArrayList<>();

    @CreatedDate
    @Field("created_at")
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Field("updated_at")
    private LocalDateTime updatedAt;

    @CreatedBy
    @Field("created_by")
    private String createdBy;

    @LastModifiedBy
    @Field("last_modified_by")
    private String lastModifiedBy;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getHari() { return hari; }
    public void setHari(String hari) { this.hari = hari; }
    public List<String> getMitraIds() { return mitraIds; }
    public void setMitraIds(List<String> mitraIds) { this.mitraIds = mitraIds; }
    public List<String> getMitraNamaList() { return mitraNamaList; }
    public void setMitraNamaList(List<String> mitraNamaList) { this.mitraNamaList = mitraNamaList; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }
    public String getLastModifiedBy() { return lastModifiedBy; }
    public void setLastModifiedBy(String lastModifiedBy) { this.lastModifiedBy = lastModifiedBy; }
}
