package com.accounting.template.constant;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public enum PengantaranVia {
    AVANZA("avanza", "Avanza"),
    BECAK("becak", "Becak"),
    GUDANG("gudang", "Gudang"),
    GRANDMAX("grandmax", "Grandmax"),
    PICKUP("pickup", "Pickup");

    private final String id;
    private final String nama;

    PengantaranVia(String id, String nama) {
        this.id = id;
        this.nama = nama;
    }

    public String getId() { return id; }
    public String getNama() { return nama; }

    public static List<PengantaranVia> getAll() { return Arrays.asList(values()); }

    public static List<Map<String, String>> getAllAsMap() {
        return Arrays.stream(values())
            .map(item -> Map.of(
                "id", item.getId(),
                "nama", item.getNama()
            ))
            .collect(Collectors.toList());
    }

    public static String getNamaById(String id) {
        if (id == null) return null;
        return Arrays.stream(values())
            .filter(item -> item.id.equalsIgnoreCase(id))
            .map(PengantaranVia::getNama)
            .findFirst()
            .orElse(id);
    }

    public static String getIdByNama(String nama) {
        if (nama == null) return null;
        return Arrays.stream(values())
            .filter(item -> item.nama.equalsIgnoreCase(nama) || item.id.equalsIgnoreCase(nama))
            .map(PengantaranVia::getId)
            .findFirst()
            .orElse(nama);
    }
}
