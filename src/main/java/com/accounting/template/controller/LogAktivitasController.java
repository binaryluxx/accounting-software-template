package com.accounting.template.controller;

import com.accounting.template.model.LogAktivitas;
import com.accounting.template.repository.LogAktivitasRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.*;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;

/**
 * PERUBAHAN: tambah filter username, modul, aksi.
 * Ganti controller/LogAktivitasController.java yang lama dengan ini.
 */
@Controller
@RequestMapping("/log")
public class LogAktivitasController {

    @Autowired private LogAktivitasRepository repo;
    @Autowired private MongoTemplate mongoTemplate;

    @GetMapping
    public String index(Model model,
                        @RequestParam(defaultValue = "") String username,
                        @RequestParam(defaultValue = "") String modul,
                        @RequestParam(defaultValue = "") String aksi,
                        @RequestParam(defaultValue = "0") int page,
                        @RequestParam(defaultValue = "10") int size) {

        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());

        // Build query dinamis berdasarkan filter
        Query query = new Query();
        List<Criteria> criteria = new ArrayList<>();

        if (!username.isBlank()) criteria.add(Criteria.where("username").regex(username, "i"));
        if (!modul.isBlank())    criteria.add(Criteria.where("modul").is(modul));
        if (!aksi.isBlank())     criteria.add(Criteria.where("aksi").is(aksi));

        if (!criteria.isEmpty()) {
            query.addCriteria(new Criteria().andOperator(criteria.toArray(new Criteria[0])));
        }

        long total = mongoTemplate.count(query, LogAktivitas.class);
        query.with(pageable);
        List<LogAktivitas> content = mongoTemplate.find(query, LogAktivitas.class);
        Page<LogAktivitas> data = new PageImpl<>(content, pageable, total);

        model.addAttribute("data", data);
        model.addAttribute("currentPage", page);
        model.addAttribute("pageSize", size);
        model.addAttribute("filterUsername", username);
        model.addAttribute("filterModul", modul);
        model.addAttribute("filterAksi", aksi);
        model.addAttribute("activePage", "log");
        return "log/index";
    }
}
