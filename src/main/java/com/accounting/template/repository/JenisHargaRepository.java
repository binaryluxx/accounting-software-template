package com.accounting.template.repository;

import com.accounting.template.model.JenisHarga;
import org.springframework.data.domain.*;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface JenisHargaRepository extends MongoRepository<JenisHarga, String> {
    Optional<JenisHarga> findByKodeJenisHarga(String kode);
    boolean existsByKodeJenisHarga(String kode);
    boolean existsByKodeJenisHargaAndIdNot(String kode, String id);
    @Query("{ $or: [{'kode_jenis_harga':{$regex:?0,$options:'i'}},{'nama_jenis_harga':{$regex:?0,$options:'i'}}] }")
    Page<JenisHarga> findByKeyword(String keyword, Pageable pageable);
}
