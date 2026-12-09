package com.accounting.template.model;

import org.springframework.data.annotation.*;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import java.time.LocalDateTime;

@Document(collection = "jenis_harga")
public class JenisHarga {

    @Id
    private String id;

    @Indexed(unique = true)
    @Field("kode_jenis_harga")
    private String kodeJenisHarga;

    @Field("nama_jenis_harga")
    private String namaJenisHarga;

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

    public JenisHarga() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getKodeJenisHarga() { return kodeJenisHarga; }
    public void setKodeJenisHarga(String kodeJenisHarga) { this.kodeJenisHarga = kodeJenisHarga; }

    public String getNamaJenisHarga() { return namaJenisHarga; }
    public void setNamaJenisHarga(String namaJenisHarga) { this.namaJenisHarga = namaJenisHarga; }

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
        return "JenisHarga{id='" + id + "', kode='" + kodeJenisHarga + "', nama='" + namaJenisHarga + "'}";
    }
}
