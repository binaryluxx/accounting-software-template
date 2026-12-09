package com.accounting.template.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class ResetPasswordPenggunaRequest {

    @NotBlank(message = "Password baru tidak boleh kosong")
    @Size(min = 6, message = "Password minimal 6 karakter")
    private String passwordBaru;

    @NotBlank(message = "Konfirmasi password tidak boleh kosong")
    private String konfirmasiPassword;

    public String getPasswordBaru() {
        return passwordBaru;
    }

    public void setPasswordBaru(String passwordBaru) {
        this.passwordBaru = passwordBaru;
    }

    public String getKonfirmasiPassword() {
        return konfirmasiPassword;
    }

    public void setKonfirmasiPassword(String konfirmasiPassword) {
        this.konfirmasiPassword = konfirmasiPassword;
    }
}
