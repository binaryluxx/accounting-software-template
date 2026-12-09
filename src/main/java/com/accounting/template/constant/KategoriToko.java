package com.accounting.template.constant;

import java.util.Arrays;
import java.util.List;

public enum KategoriToko {
    GROSIR("grosir",        "Grosir",              "GSR"),
    ECERAN("eceran",        "Eceran",              "ECR"),
    RESELLER("reseller",    "Reseller",            "RSL"),
    SUPERMARKET("supermarket","Supermarket",        "SPM"),
    RESTORAN("restoran",    "Restoran / Horeka",   "RST"),
    PASAR("pasar",          "Pasar Tradisional",   "PSR"),
    ONLINE("online",        "Toko Online",         "ONL");

    private final String id;
    private final String nama;
    private final String prefix; // prefix kode otomatis

    KategoriToko(String id, String nama, String prefix) {
        this.id = id;
        this.nama = nama;
        this.prefix = prefix;
    }

    public String getId() { return id; }
    public String getNama() { return nama; }
    public String getPrefix() { return prefix; }

    public static List<KategoriToko> getAll() { return Arrays.asList(values()); }

    public static KategoriToko fromId(String id) {
        if (id == null) return GROSIR;
        for (KategoriToko k : values()) {
            if (k.id.equalsIgnoreCase(id)) return k;
        }
        return GROSIR;
    }
}
