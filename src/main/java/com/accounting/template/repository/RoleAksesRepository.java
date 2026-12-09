package com.accounting.template.repository;

import com.accounting.template.model.RoleAkses;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface RoleAksesRepository extends MongoRepository<RoleAkses, String> {

    Optional<RoleAkses> findByKodeRole(String kodeRole);

    boolean existsByKodeRole(String kodeRole);

    boolean existsByKodeRoleAndIdNot(String kodeRole, String id);

    @Query("{ $or: [{'kode_role':{$regex:?0,$options:'i'}},{'nama_role':{$regex:?0,$options:'i'}},{'deskripsi':{$regex:?0,$options:'i'}}] }")
    Page<RoleAkses> findByKeyword(String keyword, Pageable pageable);
}
