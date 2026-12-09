package com.accounting.template.model;

import org.springframework.data.annotation.*;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import java.time.LocalDateTime;

@Document(collection = "log_aktivitas")
public class LogAktivitas {

    @Id
    private String id;

    private String username;
    @Indexed
    @Field("username_login")
    private String usernameLogin;
    private String modul;
    private String aksi;
    private String deskripsi;
    @Field("referensi_id")
    private String referensiId;

    @CreatedDate
    @Field("created_at")
    private LocalDateTime createdAt;

    public LogAktivitas() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getUsernameLogin() { return usernameLogin; }
    public void setUsernameLogin(String usernameLogin) { this.usernameLogin = usernameLogin; }

    public String getModul() { return modul; }
    public void setModul(String modul) { this.modul = modul; }

    public String getAksi() { return aksi; }
    public void setAksi(String aksi) { this.aksi = aksi; }

    public String getDeskripsi() { return deskripsi; }
    public void setDeskripsi(String deskripsi) { this.deskripsi = deskripsi; }

    public String getReferensiId() { return referensiId; }
    public void setReferensiId(String referensiId) { this.referensiId = referensiId; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    @Override
    public String toString() {
        return "LogAktivitas{username='" + username + "', modul='" + modul + "', aksi='" + aksi + "'}";
    }
}
