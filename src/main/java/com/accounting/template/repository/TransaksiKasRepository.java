package com.accounting.template.repository;

import com.accounting.template.model.TransaksiKas;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TransaksiKasRepository extends MongoRepository<TransaksiKas, String> {
    List<TransaksiKas> findAllByOrderByTanggalDescCreatedAtDesc();
}
