package com.accounting.template.repository;

import com.accounting.template.model.Notifikasi;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface NotifikasiRepository extends MongoRepository<Notifikasi, String> {

    /** Semua notif belum dibaca, terbaru duluan */
    List<Notifikasi> findBySudahDibacaFalseOrderByCreatedAtDesc();

    /** Hitung notif belum dibaca */
    long countBySudahDibacaFalse();

    /** Cek apakah sudah ada notif untuk perjalanan ini hari ini (cegah duplikat) */
    boolean existsByReferensiIdAndTipe(String referensiId, String tipe);

    void deleteByReferensiId(String referensiId);

    void deleteByReferensiIdAndTipe(String referensiId, String tipe);
}
