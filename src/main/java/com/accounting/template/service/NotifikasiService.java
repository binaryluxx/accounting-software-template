package com.accounting.template.service;

import com.accounting.template.model.Notifikasi;
import com.accounting.template.repository.NotifikasiRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class NotifikasiService {

    @Autowired
    private NotifikasiRepository repo;

    public List<Notifikasi> getUnread() {
        return repo.findBySudahDibacaFalseOrderByCreatedAtDesc();
    }

    public long countUnread() {
        return repo.countBySudahDibacaFalse();
    }

    public void markAsRead(String id) {
        repo.findById(id).ifPresent(n -> {
            n.setSudahDibaca(true);
            repo.save(n);
        });
    }

    public void markAllAsRead() {
        List<Notifikasi> unread = repo.findBySudahDibacaFalseOrderByCreatedAtDesc();
        for (Notifikasi n : unread) {
            n.setSudahDibaca(true);
        }
        repo.saveAll(unread);
    }

    public boolean existsForReferensi(String referensiId, String tipe) {
        return repo.existsByReferensiIdAndTipe(referensiId, tipe);
    }

    public void deleteByReferensiId(String referensiId) {
        if (referensiId == null || referensiId.isBlank()) {
            return;
        }
        repo.deleteByReferensiId(referensiId);
    }

    public void deleteByReferensiIdAndTipe(String referensiId, String tipe) {
        if (referensiId == null || referensiId.isBlank() || tipe == null || tipe.isBlank()) {
            return;
        }
        repo.deleteByReferensiIdAndTipe(referensiId, tipe);
    }

    public Notifikasi save(Notifikasi n) {
        return repo.save(n);
    }
}
