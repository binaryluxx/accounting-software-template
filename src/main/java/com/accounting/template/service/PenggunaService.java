package com.accounting.template.service;

import com.accounting.template.dto.request.PenggunaRequest;
import com.accounting.template.exception.DuplicateResourceException;
import com.accounting.template.exception.ResourceNotFoundException;
import com.accounting.template.model.Pengguna;
import com.accounting.template.repository.PenggunaRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * PERUBAHAN: tambah setEmail di save dan update.
 * Ganti service/PenggunaService.java yang lama dengan ini.
 */
@Service
public class PenggunaService {

    @Autowired private PenggunaRepository repo;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private LogAktivitasService logService;

    public Page<Pengguna> findAll(String keyword, int page, int size) {
        Pageable p = PageRequest.of(page, size, Sort.by("namaLengkap").ascending());
        if (keyword != null && !keyword.isBlank()) return repo.findByKeyword(keyword.trim(), p);
        return repo.findAll(p);
    }

    public Pengguna findById(String id) {
        return repo.findById(id).orElseThrow(() -> new ResourceNotFoundException("Pengguna tidak ditemukan"));
    }

    public Pengguna save(PenggunaRequest req) {
        if (repo.existsByUsername(req.getUsername()))
            throw new DuplicateResourceException("Username '" + req.getUsername() + "' sudah digunakan");
        Pengguna p = new Pengguna();
        p.setNamaLengkap(req.getNamaLengkap());
        p.setEmail(req.getEmail());
        p.setUsername(req.getUsername());
        p.setPassword(passwordEncoder.encode(req.getPassword()));
        p.setRole(req.getRole());
        p.setStatus(req.getStatus() != null ? req.getStatus() : "AKTIF");
        p.setNoHp(req.getNoHp());
        Pengguna saved = repo.save(p);
        logService.catat("PENGGUNA", "TAMBAH", "Tambah pengguna " + saved.getUsername(), saved.getId());
        return saved;
    }

    public Pengguna update(String id, PenggunaRequest req) {
        Pengguna p = findById(id);
        if (repo.existsByUsernameAndIdNot(req.getUsername(), id))
            throw new DuplicateResourceException("Username '" + req.getUsername() + "' sudah digunakan");
        p.setNamaLengkap(req.getNamaLengkap());
        p.setEmail(req.getEmail());
        p.setUsername(req.getUsername());
        p.setRole(req.getRole());
        p.setStatus(req.getStatus());
        p.setNoHp(req.getNoHp());
        Pengguna saved = repo.save(p);
        logService.catat("PENGGUNA", "EDIT", "Edit pengguna " + saved.getUsername(), saved.getId());
        return saved;
    }

    public void resetPassword(String id, String passwordBaru) {
        Pengguna pengguna = findById(id);
        pengguna.setPassword(passwordEncoder.encode(passwordBaru));
        repo.save(pengguna);
        logService.catat("PENGGUNA", "RESET_PASSWORD", "Reset password pengguna " + pengguna.getUsername(), pengguna.getId());
    }

    public void delete(String id) {
        Pengguna p = findById(id);
        logService.catat("PENGGUNA", "HAPUS", "Hapus pengguna " + p.getUsername(), id);
        repo.delete(p);
    }

    /** Dipanggil setelah login sukses: catat waktu login & kehadiran. */
    public void markLogin(String username) {
        repo.findByUsername(username).ifPresent(p -> {
            LocalDateTime now = LocalDateTime.now();
            p.setLastLoginAt(now);
            p.setLastSeenAt(now);
            repo.save(p);
        });
    }

    /**
     * Heartbeat dari browser. Hanya menulis bila kehadiran terakhir
     * sudah lebih dari 60 detik agar tidak membebani database.
     */
    public void touchLastSeen(String username) {
        repo.findByUsername(username).ifPresent(p -> {
            LocalDateTime now = LocalDateTime.now();
            if (p.getLastSeenAt() == null || p.getLastSeenAt().isBefore(now.minusSeconds(60))) {
                p.setLastSeenAt(now);
                repo.save(p);
            }
        });
    }

    /** Dipanggil setiap user melakukan input data (dari LogAktivitasService). */
    public void markInput(String username) {
        repo.findByUsername(username).ifPresent(p -> {
            p.setLastInputAt(LocalDateTime.now());
            repo.save(p);
        });
    }

    public boolean isOnline(Pengguna p) {
        return p.getLastSeenAt() != null && p.getLastSeenAt().isAfter(LocalDateTime.now().minusMinutes(5));
    }
}
