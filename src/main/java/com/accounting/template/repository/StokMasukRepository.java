package com.accounting.template.repository;

import com.accounting.template.model.StokMasuk;
import org.springframework.data.domain.*;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;
import java.time.LocalDate;
import java.util.List;

@Repository
public interface StokMasukRepository extends MongoRepository<StokMasuk, String> {

    @Query("{ $or: [{'no_batch':{$regex:?0,$options:'i'}},{'nama_penerima':{$regex:?0,$options:'i'}}] }")
    Page<StokMasuk> findByKeyword(String keyword, Pageable pageable);

    List<StokMasuk> findByStatus(String status);
    List<StokMasuk> findByStatusOrderByCreatedAtDesc(String status);

    @Query("{'status':'DIVERIFIKASI','tanggal_masuk':{$gte:?0,$lte:?1}}")
    List<StokMasuk> findVerifikasiByTanggalRange(LocalDate from, LocalDate to);
}
