package com.accounting.template.dto.request;

import jakarta.validation.constraints.*;

public class MitraRequest {

    @NotBlank(message = "Nama toko tidak boleh kosong")
    @Size(max = 100)
    private String namaToko;

    @NotBlank(message = "Kategori toko wajib dipilih")
    private String kategoriToko;

    private String golongan;

    private String contactPerson;
    private String alamat;
    private String telepon;
    private String linkMaps;

    public MitraRequest() {}

    public String getNamaToko() { return namaToko; }
    public void setNamaToko(String namaToko) { this.namaToko = namaToko; }

    public String getKategoriToko() { return kategoriToko; }
    public void setKategoriToko(String kategoriToko) { this.kategoriToko = kategoriToko; }

    public String getGolongan() { return golongan; }
    public void setGolongan(String golongan) { this.golongan = golongan; }

    public String getContactPerson() { return contactPerson; }
    public void setContactPerson(String contactPerson) { this.contactPerson = contactPerson; }

    public String getAlamat() { return alamat; }
    public void setAlamat(String alamat) { this.alamat = alamat; }

    public String getTelepon() { return telepon; }
    public void setTelepon(String telepon) { this.telepon = telepon; }

    public String getLinkMaps() { return linkMaps; }
    public void setLinkMaps(String linkMaps) { this.linkMaps = linkMaps; }

    @Override
    public String toString() {
        return "MitraRequest{namaToko='" + namaToko + "', golongan='" + golongan + "'}";
    }
}
