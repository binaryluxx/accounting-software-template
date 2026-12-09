package com.accounting.template.repository;

import com.accounting.template.model.LogAktivitas;
import org.springframework.data.domain.*;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface LogAktivitasRepository extends MongoRepository<LogAktivitas, String> {

    Page<LogAktivitas> findAllByOrderByCreatedAtDesc(Pageable pageable);

    /** 10 aktivitas terbaru untuk dashboard */
    List<LogAktivitas> findTop10ByOrderByCreatedAtDesc();

    List<LogAktivitas> findByCreatedAtBeforeOrderByCreatedAtAsc(LocalDateTime cutoff);

    Optional<LogAktivitas> findTopByUsernameLoginOrderByCreatedAtDesc(String usernameLogin);

    Optional<LogAktivitas> findTopByUsernameOrderByCreatedAtDesc(String username);
}
