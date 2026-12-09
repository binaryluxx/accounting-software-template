package com.accounting.template.constant;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Jenis/kategori barang yang bisa dipakai lintas jenis usaha.
 * Ubah daftar ini (atau isi dari database) sesuai kebutuhan bisnis Anda.
 */
public enum JenisBarang {
    UMUM("umum", "Umum"),
    MAKANAN("makanan", "Makanan"),
    MINUMAN("minuman", "Minuman"),
    ELEKTRONIK("elektronik", "Elektronik"),
    PAKAIAN("pakaian", "Pakaian"),
    LAINNYA("lainnya", "Lainnya");

    private final String id;
    private final String nama;

    JenisBarang(String id, String nama) {
        this.id = id;
        this.nama = nama;
    }

    public String getId() { return id; }
    public String getNama() { return nama; }

    public static List<JenisBarang> getAll() { return Arrays.asList(values()); }

    public static List<Map<String, String>> getAllAsMap() {
        return Arrays.stream(values())
                .map(j -> Map.of("id", j.getId(), "nama", j.getNama()))
                .collect(Collectors.toList());
    }
}
