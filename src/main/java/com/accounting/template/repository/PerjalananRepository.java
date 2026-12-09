package com.accounting.template.repository;

import com.accounting.template.model.Perjalanan;
import org.springframework.data.domain.*;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;
import java.time.LocalDate;
import java.util.List;

@Repository
public interface PerjalananRepository extends MongoRepository<Perjalanan, String> {

    @Query("{ $or: [{'no_perjalanan':{$regex:?0,$options:'i'}},{'moda_transportasi':{$regex:?0,$options:'i'}}] }")
    Page<Perjalanan> findByKeyword(String keyword, Pageable pageable);

    List<Perjalanan> findByStatus(String status);

    /** Perjalanan selesai dalam rentang tanggal - untuk dashboard stok keluar */
    @Query("{'status':'SELESAI','tanggal_berangkat':{$gte:?0,$lte:?1}}")
    List<Perjalanan> findSelesaiByTanggalRange(LocalDate from, LocalDate to);

    boolean existsByNoPerjalanan(String noPerjalanan);
}
