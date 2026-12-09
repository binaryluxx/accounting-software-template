package com.accounting.template.service;

import com.accounting.template.dto.request.JenisHargaRequest;
import com.accounting.template.exception.DuplicateResourceException;
import com.accounting.template.exception.ResourceNotFoundException;
import com.accounting.template.model.JenisHarga;
import com.accounting.template.repository.JenisHargaRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;

@Service
public class JenisHargaService {

    @Autowired private JenisHargaRepository repo;
    @Autowired private LogAktivitasService logService;

    public Page<JenisHarga> findAll(String keyword, int page, int size) {
        Pageable p = PageRequest.of(page, size, Sort.by("kodeJenisHarga").ascending());
        if (keyword != null && !keyword.isBlank()) return repo.findByKeyword(keyword.trim(), p);
        return repo.findAll(p);
    }

    public JenisHarga findById(String id) {
        return repo.findById(id).orElseThrow(() -> new ResourceNotFoundException("Jenis Harga tidak ditemukan"));
    }

    public JenisHarga save(JenisHargaRequest req) {
        if (repo.existsByKodeJenisHarga(req.getKodeJenisHarga()))
            throw new DuplicateResourceException("Kode '" + req.getKodeJenisHarga() + "' sudah digunakan");
        JenisHarga jh = new JenisHarga();
        jh.setKodeJenisHarga(req.getKodeJenisHarga().toUpperCase());
        jh.setNamaJenisHarga(req.getNamaJenisHarga());
        JenisHarga saved = repo.save(jh);
        logService.catat("JENIS_HARGA", "TAMBAH", "Tambah jenis harga " + saved.getKodeJenisHarga(), saved.getId());
        return saved;
    }

    public JenisHarga update(String id, JenisHargaRequest req) {
        JenisHarga jh = findById(id);
        if (repo.existsByKodeJenisHargaAndIdNot(req.getKodeJenisHarga(), id))
            throw new DuplicateResourceException("Kode '" + req.getKodeJenisHarga() + "' sudah digunakan");
        jh.setKodeJenisHarga(req.getKodeJenisHarga().toUpperCase());
        jh.setNamaJenisHarga(req.getNamaJenisHarga());
        JenisHarga saved = repo.save(jh);
        logService.catat("JENIS_HARGA", "EDIT", "Edit jenis harga " + saved.getKodeJenisHarga(), saved.getId());
        return saved;
    }

    public void delete(String id) {
        JenisHarga jh = findById(id);
        logService.catat("JENIS_HARGA", "HAPUS", "Hapus jenis harga " + jh.getKodeJenisHarga(), id);
        repo.delete(jh);
    }
}
