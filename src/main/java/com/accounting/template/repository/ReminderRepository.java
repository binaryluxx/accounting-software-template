package com.accounting.template.repository;

import com.accounting.template.model.Reminder;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ReminderRepository extends MongoRepository<Reminder, String> {

    @Query("{ $or: [ {'hari': {$regex: ?0, $options:'i'}}, {'mitra_nama_list': {$regex: ?0, $options:'i'}} ] }")
    Page<Reminder> findByKeyword(String keyword, Pageable pageable);

    List<Reminder> findByHari(String hari);

    java.util.Optional<Reminder> findByHariIgnoreCase(String hari);
}
