package com.accounting.template.repository;

import com.accounting.template.model.CustomerCare;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CustomerCareRepository extends MongoRepository<CustomerCare, String> {

    List<CustomerCare> findAllByOrderByTanggalDescCreatedAtDesc();

    List<CustomerCare> findByMitraIdOrderByTanggalDescCreatedAtDesc(String mitraId);
}
