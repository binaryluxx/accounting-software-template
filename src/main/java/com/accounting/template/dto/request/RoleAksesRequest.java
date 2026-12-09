package com.accounting.template.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.ArrayList;
import java.util.List;

public class RoleAksesRequest {

    @NotBlank(message = "Kode role tidak boleh kosong")
    @Size(max = 50, message = "Kode role maksimal 50 karakter")
    private String kodeRole;

    @NotBlank(message = "Nama role tidak boleh kosong")
    @Size(max = 100, message = "Nama role maksimal 100 karakter")
    private String namaRole;

    @Size(max = 255, message = "Deskripsi maksimal 255 karakter")
    private String deskripsi;

    private List<String> permissions = new ArrayList<>();

    public String getKodeRole() { return kodeRole; }
    public void setKodeRole(String kodeRole) { this.kodeRole = kodeRole; }
    public String getNamaRole() { return namaRole; }
    public void setNamaRole(String namaRole) { this.namaRole = namaRole; }
    public String getDeskripsi() { return deskripsi; }
    public void setDeskripsi(String deskripsi) { this.deskripsi = deskripsi; }
    public List<String> getPermissions() { return permissions; }
    public void setPermissions(List<String> permissions) { this.permissions = permissions; }
}
