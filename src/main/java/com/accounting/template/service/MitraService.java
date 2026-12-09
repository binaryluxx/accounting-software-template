package com.accounting.template.service;

import com.accounting.template.constant.KategoriToko;
import com.accounting.template.dto.request.MitraRequest;
import com.accounting.template.exception.DuplicateResourceException;
import com.accounting.template.exception.ResourceNotFoundException;
import com.accounting.template.model.Mitra;
import com.accounting.template.repository.MitraRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;

import java.util.Objects;

@Service
public class MitraService {

    @Autowired
    private MitraRepository repo;

    @Autowired
    private LogAktivitasService logService;

    public Page<Mitra> findAll(String keyword, int page, int size) {
        Pageable p = PageRequest.of(page, size, Sort.by("kodeToko").ascending());
        if (keyword != null && !keyword.isBlank()) return repo.findByKeyword(keyword.trim(), p);
        return repo.findAll(p);
    }

    public Mitra findById(String id) {
        return repo.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Mitra tidak ditemukan"));
    }

    /** Generate kode otomatis berdasarkan kategori toko. */
    private String generateKode(String kategoriToko) {
        KategoriToko kategori = KategoriToko.fromId(kategoriToko);
        String prefix = kategori.getPrefix();
        long count = repo.countByKategoriToko(kategori.getId()) + 1;
        return prefix + "-" + String.format("%04d", count);
    }

    private String normalizeGolongan(String golongan) {
        return golongan != null ? golongan.trim() : "";
    }

    public Mitra save(MitraRequest req) {
        KategoriToko kategori = KategoriToko.fromId(req.getKategoriToko());
        String golongan = normalizeGolongan(req.getGolongan());
        String kodeToko = generateKode(kategori.getId());

        Mitra m = new Mitra();
        m.setKodeToko(kodeToko);
        m.setNamaToko(req.getNamaToko());
        m.setKategoriToko(kategori.getId());
        m.setGolongan(golongan);
        m.setGolonganNama(kategori.getNama());
        m.setContactPerson(req.getContactPerson());
        m.setAlamat(req.getAlamat());
        m.setTelepon(req.getTelepon());
        m.setLinkMaps(req.getLinkMaps());

        Mitra saved = repo.save(m);
        logService.catat("MITRA", "TAMBAH", "Tambah mitra " + saved.getNamaToko() + " (" + kodeToko + ")", saved.getId());
        return saved;
    }

    public Mitra update(String id, MitraRequest req) {
        Mitra m = findById(id);
        KategoriToko kategori = KategoriToko.fromId(req.getKategoriToko());
        String golongan = normalizeGolongan(req.getGolongan());

        // Jika kategori berubah, generate kode baru
        if (m.getKategoriToko() == null || !kategori.getId().equals(m.getKategoriToko())) {
            m.setKodeToko(generateKode(kategori.getId()));
        }

        // Titik peta lama harus dibuang saat alamat/link maps berubah, supaya rute
        // membaca ulang link yang baru (koordinat tersimpan selalu menang atas link).
        boolean lokasiBerubah = !Objects.equals(m.getAlamat(), req.getAlamat())
            || !Objects.equals(m.getLinkMaps(), req.getLinkMaps());
        if (lokasiBerubah) {
            m.setLatitude(null);
            m.setLongitude(null);
            m.setGeocodedAt(null);
        }

        m.setNamaToko(req.getNamaToko());
        m.setKategoriToko(kategori.getId());
        m.setGolongan(golongan);
        m.setGolonganNama(kategori.getNama());
        m.setContactPerson(req.getContactPerson());
        m.setAlamat(req.getAlamat());
        m.setTelepon(req.getTelepon());
        m.setLinkMaps(req.getLinkMaps());

        Mitra saved = repo.save(m);
        logService.catat("MITRA", "EDIT", "Edit mitra " + saved.getNamaToko(), saved.getId());
        return saved;
    }

    public void delete(String id) {
        Mitra m = findById(id);
        logService.catat("MITRA", "HAPUS", "Hapus mitra " + m.getNamaToko(), id);
        repo.delete(m);
    }
}
