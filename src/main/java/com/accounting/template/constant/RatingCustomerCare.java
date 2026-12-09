package com.accounting.template.constant;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Rating masukan pelanggan (Customer Care).
 */
public enum RatingCustomerCare {
    BAIK("Baik"),
    SEDANG("Sedang"),
    BURUK("Buruk"),
    TIDAK_ADA("Tidak Ada");

    private final String nama;

    RatingCustomerCare(String nama) {
        this.nama = nama;
    }

    public String getNama() { return nama; }

    public static List<RatingCustomerCare> getAll() { return Arrays.asList(values()); }

    public static List<Map<String, String>> getAllAsMap() {
        List<Map<String, String>> result = new ArrayList<>();
        for (RatingCustomerCare item : values()) {
            Map<String, String> row = new LinkedHashMap<>();
            row.put("id", item.name());
            row.put("nama", item.nama);
            result.add(row);
        }
        return result;
    }

    public static String getNamaById(String id) {
        if (id == null || id.isBlank()) {
            return "-";
        }
        for (RatingCustomerCare item : values()) {
            if (item.name().equalsIgnoreCase(id)) {
                return item.nama;
            }
        }
        return id;
    }
}
