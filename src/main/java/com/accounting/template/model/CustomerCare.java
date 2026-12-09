package com.accounting.template.model;

import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Masukan / saran pelanggan yang dicatat manual oleh admin.
 * Rating: BAIK | SEDANG | BURUK | TIDAK_ADA.
 */
@Document(collection = "customer_care")
public class CustomerCare {

    @Id
    private String id;

    @Field("mitra_id")
    private String mitraId;

    @Field("mitra_nama")
    private String mitraNama;

    @Field("mitra_kode")
    private String mitraKode;

    private LocalDate tanggal;

    private String rating;

    private String catatan;

    @Field("dicatat_oleh")
    private String dicatatOleh;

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

    public CustomerCare() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getMitraId() { return mitraId; }
    public void setMitraId(String mitraId) { this.mitraId = mitraId; }

    public String getMitraNama() { return mitraNama; }
    public void setMitraNama(String mitraNama) { this.mitraNama = mitraNama; }

    public String getMitraKode() { return mitraKode; }
    public void setMitraKode(String mitraKode) { this.mitraKode = mitraKode; }

    public LocalDate getTanggal() { return tanggal; }
    public void setTanggal(LocalDate tanggal) { this.tanggal = tanggal; }

    public String getRating() { return rating; }
    public void setRating(String rating) { this.rating = rating; }

    public String getCatatan() { return catatan; }
    public void setCatatan(String catatan) { this.catatan = catatan; }

    public String getDicatatOleh() { return dicatatOleh; }
    public void setDicatatOleh(String dicatatOleh) { this.dicatatOleh = dicatatOleh; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }

    public String getLastModifiedBy() { return lastModifiedBy; }
    public void setLastModifiedBy(String lastModifiedBy) { this.lastModifiedBy = lastModifiedBy; }

    @Override
    public String toString() {
        return "CustomerCare{id='" + id + "', mitraNama='" + mitraNama + "', rating='" + rating + "'}";
    }
}
