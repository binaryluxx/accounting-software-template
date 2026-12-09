package com.accounting.template.service;

import com.accounting.template.model.LogAktivitas;
import com.accounting.template.model.Pengguna;
import com.accounting.template.repository.LogAktivitasRepository;
import com.accounting.template.repository.PenggunaRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class LogAktivitasService {

    @Autowired private LogAktivitasRepository repo;
    @Autowired private PenggunaRepository penggunaRepository;

    public void catat(String modul, String aksi, String deskripsi, String referensiId) {
        String actorName = "system";
        String actorLogin = null;
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getPrincipal())) {
            actorLogin = auth.getName();
            actorName = resolveDisplayName(actorLogin);
        }
        LogAktivitas log = new LogAktivitas();
        log.setUsername(actorName);
        log.setUsernameLogin(actorLogin);
        log.setModul(modul);
        log.setAksi(aksi);
        log.setDeskripsi(deskripsi);
        log.setReferensiId(referensiId);
        repo.save(log);
        catatWaktuInput(actorLogin);
    }

    /** Denormalisasi waktu input terakhir ke dokumen pengguna. */
    private void catatWaktuInput(String username) {
        if (username == null || username.isBlank()) {
            return;
        }
        penggunaRepository.findByUsername(username).ifPresent(p -> {
            p.setLastInputAt(java.time.LocalDateTime.now());
            penggunaRepository.save(p);
        });
    }

    public List<LogAktivitas> findRecent10() {
        return repo.findTop10ByOrderByCreatedAtDesc();
    }

    public Page<LogAktivitas> findAll(int page, int size) {
        return repo.findAllByOrderByCreatedAtDesc(PageRequest.of(page, size));
    }

    private String resolveDisplayName(String username) {
        if (username == null || username.isBlank()) {
            return "system";
        }
        Optional<Pengguna> pengguna = penggunaRepository.findByUsername(username);
        if (pengguna.isPresent()) {
            Pengguna item = pengguna.get();
            if (item.getNamaLengkap() != null && !item.getNamaLengkap().isBlank()) {
                return item.getNamaLengkap();
            }
        }
        return username;
    }
}
