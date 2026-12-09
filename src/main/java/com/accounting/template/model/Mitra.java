package com.accounting.template.model;

import org.springframework.data.annotation.*;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import java.time.LocalDateTime;

@Document(collection = "mitra")
public class Mitra {

    @Id
    private String id;

    @Field("kode_toko")
    private String kodeToko;        // auto-generated: GSR-0001
    @Field("nama_toko")
    private String namaToko;
    @Field("kategori_toko")
    private String kategoriToko;
    private String golongan;
    @Field("golongan_nama")
    private String golonganNama;    // nama kategori toko display
    @Field("contact_person")
    private String contactPerson;
    private String alamat;
    private String telepon;
    @Field("link_maps")
    private String linkMaps;        // Google Maps / Waze URL

    private Double latitude;
    private Double longitude;
    @Field("geocoded_at")
    private LocalDateTime geocodedAt;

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

    public Mitra() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getKodeToko() { return kodeToko; }
    public void setKodeToko(String kodeToko) { this.kodeToko = kodeToko; }

    public String getNamaToko() { return namaToko; }
    public void setNamaToko(String namaToko) { this.namaToko = namaToko; }

    public String getKategoriToko() { return kategoriToko; }
    public void setKategoriToko(String kategoriToko) { this.kategoriToko = kategoriToko; }

    public String getGolongan() { return golongan; }
    public void setGolongan(String golongan) { this.golongan = golongan; }

    public String getGolonganNama() { return golonganNama; }
    public void setGolonganNama(String golonganNama) { this.golonganNama = golonganNama; }

    public String getContactPerson() { return contactPerson; }
    public void setContactPerson(String contactPerson) { this.contactPerson = contactPerson; }

    public String getAlamat() { return alamat; }
    public void setAlamat(String alamat) { this.alamat = alamat; }

    public String getTelepon() { return telepon; }
    public void setTelepon(String telepon) { this.telepon = telepon; }

    public String getLinkMaps() { return linkMaps; }
    public void setLinkMaps(String linkMaps) { this.linkMaps = linkMaps; }

    public Double getLatitude() { return latitude; }
    public void setLatitude(Double latitude) { this.latitude = latitude; }

    public Double getLongitude() { return longitude; }
    public void setLongitude(Double longitude) { this.longitude = longitude; }

    public LocalDateTime getGeocodedAt() { return geocodedAt; }
    public void setGeocodedAt(LocalDateTime geocodedAt) { this.geocodedAt = geocodedAt; }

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
        return "Mitra{id='" + id + "', kodeToko='" + kodeToko + "', namaToko='" + namaToko + "', golongan='" + golongan + "'}";
    }
}
