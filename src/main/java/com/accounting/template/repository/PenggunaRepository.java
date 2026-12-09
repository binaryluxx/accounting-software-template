package com.accounting.template.repository;

import com.accounting.template.model.Pengguna;
import org.springframework.data.domain.*;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface PenggunaRepository extends MongoRepository<Pengguna, String> {
    Optional<Pengguna> findByUsername(String username);
    boolean existsByUsername(String username);
    boolean existsByUsernameAndIdNot(String username, String id);
    boolean existsByRole(String role);
    @Query("{ $or: [{'nama_lengkap':{$regex:?0,$options:'i'}},{'username':{$regex:?0,$options:'i'}}] }")
    Page<Pengguna> findByKeyword(String keyword, Pageable pageable);
}
