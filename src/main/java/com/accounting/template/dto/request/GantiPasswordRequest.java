package com.accounting.template.dto.request;

import jakarta.validation.constraints.*;

public class GantiPasswordRequest {

    @NotBlank(message = "Password lama tidak boleh kosong")
    private String passwordLama;

    @NotBlank(message = "Password baru tidak boleh kosong")
    @Size(min = 6, message = "Password baru minimal 6 karakter")
    private String passwordBaru;

    @NotBlank(message = "Konfirmasi password tidak boleh kosong")
    private String konfirmasiPassword;

    public GantiPasswordRequest() {}

    public String getPasswordLama() { return passwordLama; }
    public void setPasswordLama(String passwordLama) { this.passwordLama = passwordLama; }

    public String getPasswordBaru() { return passwordBaru; }
    public void setPasswordBaru(String passwordBaru) { this.passwordBaru = passwordBaru; }

    public String getKonfirmasiPassword() { return konfirmasiPassword; }
    public void setKonfirmasiPassword(String konfirmasiPassword) { this.konfirmasiPassword = konfirmasiPassword; }

    @Override
    public String toString() { return "GantiPasswordRequest{}"; }
}
