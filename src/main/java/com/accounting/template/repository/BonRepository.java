package com.accounting.template.repository;

import com.accounting.template.model.Bon;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BonRepository extends MongoRepository<Bon, String> {

    @Query("{ $or: ["
        + "{'no_bon':{$regex:?0,$options:'i'}},"
        + "{'no_perjalanan':{$regex:?0,$options:'i'}},"
        + "{'mitra_nama':{$regex:?0,$options:'i'}}"
        + "] }")
    Page<Bon> findByKeyword(String keyword, Pageable pageable);

    /** Proyeksi ringan: tanpa items/draft/riwayat (untuk daftar & agregasi). */
    @Query(value = "{}", fields = "{'items':0,'draft_items':0,'riwayat_revisi':0}")
    List<Bon> findAllRingkas(Sort sort);

    @Query(value = "{}", fields = "{'items':0,'draft_items':0,'riwayat_revisi':0}")
    List<Bon> findAllRingkas();

    @Query(value = "{ $or: ["
        + "{'no_bon':{$regex:?0,$options:'i'}},"
        + "{'no_perjalanan':{$regex:?0,$options:'i'}},"
        + "{'mitra_nama':{$regex:?0,$options:'i'}}"
        + "] }", fields = "{'items':0,'draft_items':0,'riwayat_revisi':0}")
    Page<Bon> findByKeywordRingkas(String keyword, Pageable pageable);

    @Query(value = "{'perjalanan_id': {$in: ?0}}", fields = "{'items':0,'draft_items':0,'riwayat_revisi':0}")
    List<Bon> findByPerjalananIdInRingkas(List<String> perjalananIds);

    List<Bon> findByPerjalananIdOrderByCreatedAtAsc(String perjalananId);

    void deleteByPerjalananId(String perjalananId);

    List<Bon> findByPerjalananStatus(String perjalananStatus);
}
