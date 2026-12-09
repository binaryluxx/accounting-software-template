package com.accounting.template.repository;

import com.accounting.template.model.ReminderContactLog;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface ReminderContactLogRepository extends MongoRepository<ReminderContactLog, String> {

    List<ReminderContactLog> findByTanggal(LocalDate tanggal);

    Optional<ReminderContactLog> findByTanggalAndMitraId(LocalDate tanggal, String mitraId);
}
