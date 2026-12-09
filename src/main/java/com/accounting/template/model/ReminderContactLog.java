package com.accounting.template.model;

import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Document(collection = "reminder_contact_log")
@CompoundIndex(name = "uniq_tanggal_mitra", def = "{'tanggal': 1, 'mitra_id': 1}", unique = true)
public class ReminderContactLog {

    @Id
    private String id;

    private LocalDate tanggal;

    @Field("mitra_id")
    private String mitraId;

    @Field("sudah_dihubungi")
    private Boolean sudahDihubungi;

    @Field("checked_by")
    private String checkedBy;

    @Field("checked_at")
    private LocalDateTime checkedAt;

    @CreatedDate
    @Field("created_at")
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Field("updated_at")
    private LocalDateTime updatedAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public LocalDate getTanggal() { return tanggal; }
    public void setTanggal(LocalDate tanggal) { this.tanggal = tanggal; }
    public String getMitraId() { return mitraId; }
    public void setMitraId(String mitraId) { this.mitraId = mitraId; }
    public Boolean getSudahDihubungi() { return sudahDihubungi; }
    public void setSudahDihubungi(Boolean sudahDihubungi) { this.sudahDihubungi = sudahDihubungi; }
    public String getCheckedBy() { return checkedBy; }
    public void setCheckedBy(String checkedBy) { this.checkedBy = checkedBy; }
    public LocalDateTime getCheckedAt() { return checkedAt; }
    public void setCheckedAt(LocalDateTime checkedAt) { this.checkedAt = checkedAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
