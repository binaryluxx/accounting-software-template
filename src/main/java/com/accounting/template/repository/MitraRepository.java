package com.accounting.template.repository;

import com.accounting.template.model.Mitra;
import org.springframework.data.domain.*;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

@Repository
public interface MitraRepository extends MongoRepository<Mitra, String> {

    boolean existsByKodeToko(String kode);
    boolean existsByKodeTokoAndIdNot(String kode, String id);

    long countByKategoriToko(String kategoriToko);

    @Query("{ $or: [{'kode_toko':{$regex:?0,$options:'i'}},{'nama_toko':{$regex:?0,$options:'i'}},{'golongan_nama':{$regex:?0,$options:'i'}}] }")
    Page<Mitra> findByKeyword(String keyword, Pageable pageable);
}
