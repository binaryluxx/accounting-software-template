package com.accounting.template.constant;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Ukuran/kemasan barang generik. Semua ukuran tersedia untuk setiap jenis barang,
 * sehingga template tetap fleksibel untuk berbagai jenis usaha.
 */
public enum UkuranBarang {
    KECIL("kecil", "Kecil"),
    SEDANG("sedang", "Sedang"),
    BESAR("besar", "Besar"),
    JUMBO("jumbo", "Jumbo"),
    XSMALL("xsmall", "X-Small"),
    XXLARGE("xxlarge", "XX-Large");

    private final String id;
    private final String nama;

    UkuranBarang(String id, String nama) {
        this.id = id;
        this.nama = nama;
    }

    public String getId() { return id; }
    public String getNama() { return nama; }

    public static List<UkuranBarang> getAll() { return Arrays.asList(values()); }

    /** Semua ukuran berlaku untuk semua jenis barang. */
    public static List<UkuranBarang> getByJenis(String jenisBarangId) {
        return getAll();
    }

    /** Map<jenisBarangId, List<{id,nama}>> untuk konsumsi JavaScript. */
    public static Map<String, List<Map<String, String>>> getByJenisAsMap() {
        List<Map<String, String>> all = Arrays.stream(values())
                .map(u -> Map.of("id", u.getId(), "nama", u.getNama()))
                .collect(Collectors.toList());
        Map<String, List<Map<String, String>>> result = new LinkedHashMap<>();
        for (JenisBarang jenis : JenisBarang.values()) {
            result.put(jenis.getId(), all);
        }
        result.put("all", all);
        return result;
    }

    public static UkuranBarang fromId(String id) {
        for (UkuranBarang u : values()) {
            if (u.id.equals(id)) return u;
        }
        return KECIL;
    }
}
