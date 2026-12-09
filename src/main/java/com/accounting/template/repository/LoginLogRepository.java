package com.accounting.template.repository;

import com.accounting.template.model.LoginLog;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface LoginLogRepository extends MongoRepository<LoginLog, String> {
    List<LoginLog> findByCreatedAtBeforeOrderByCreatedAtAsc(LocalDateTime cutoff);

    Optional<LoginLog> findTopByUsernameLoginOrderByCreatedAtDesc(String usernameLogin);

    Optional<LoginLog> findTopByUsernameOrderByCreatedAtDesc(String username);
}
