package com.accounting.template.dto.request;

import jakarta.validation.constraints.*;

/**
 * PERUBAHAN: tambah field email dan konfirmasiPassword
 * Ganti file dto/request/PenggunaRequest.java yang lama dengan ini.
 */
public class PenggunaRequest {

    @NotBlank(message = "Nama lengkap tidak boleh kosong")
    @Size(max = 100)
    private String namaLengkap;

    @Email(message = "Format email tidak valid")
    private String email;

    @NotBlank(message = "Username tidak boleh kosong")
    @Size(max = 50)
    private String username;

    @Size(min = 6, message = "Password minimal 6 karakter")
    private String password;

    /** Hanya divalidasi di controller (harus sama dengan password) */
    private String konfirmasiPassword;

    @NotBlank(message = "Role tidak boleh kosong")
    private String role;

    private String status = "AKTIF";

    /** Nomor HP untuk dihubungi. */
    private String noHp;

    public PenggunaRequest() {}

    public String getNamaLengkap() { return namaLengkap; }
    public void setNamaLengkap(String namaLengkap) { this.namaLengkap = namaLengkap; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getKonfirmasiPassword() { return konfirmasiPassword; }
    public void setKonfirmasiPassword(String konfirmasiPassword) { this.konfirmasiPassword = konfirmasiPassword; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getNoHp() { return noHp; }
    public void setNoHp(String noHp) { this.noHp = noHp; }

    @Override
    public String toString() {
        return "PenggunaRequest{username='" + username + "', role='" + role + "'}";
    }
}
