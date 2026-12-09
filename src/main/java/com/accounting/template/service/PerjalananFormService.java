package com.accounting.template.service;

import com.accounting.template.constant.JenisBarang;
import com.accounting.template.constant.PengantaranVia;
import com.accounting.template.constant.UkuranBarang;
import com.accounting.template.repository.BonRepository;
import com.accounting.template.repository.JenisHargaRepository;
import com.accounting.template.repository.MitraRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.ui.Model;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class PerjalananFormService {

    @Autowired private MitraRepository mitraRepo;
    @Autowired private JenisHargaRepository jenisHargaRepo;
    @Autowired private BonRepository bonRepo;
    @Autowired private RequestDataCache dataCache;

    private final ObjectMapper mapper;

    public PerjalananFormService() {
        this.mapper = new ObjectMapper();
        this.mapper.registerModule(new JavaTimeModule());
        this.mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    }

    public void populateFormData(Model model, String perjalananId) {
        try {
            model.addAttribute("pengantaranViaList", PengantaranVia.getAllAsMap());
            model.addAttribute("mitraListJson", mapper.writeValueAsString(getSortedMitraListRingkas()));
            model.addAttribute("jenisListJson", mapper.writeValueAsString(JenisBarang.getAllAsMap()));
            model.addAttribute("ukuranJson", mapper.writeValueAsString(UkuranBarang.getByJenisAsMap()));
            model.addAttribute("hargaListJson", mapper.writeValueAsString(getHargaListRingkas()));
            model.addAttribute("existingItemsJson", "[]");
            model.addAttribute("lockedExistingItemsJson", "[]");
            model.addAttribute("selectedLockedBonIdsJson", "[]");
            model.addAttribute("availableBonList", buildAvailableBonList(perjalananId));
            model.addAttribute("perjalananId", perjalananId != null ? perjalananId : "");
        } catch (Exception e) {
            model.addAttribute("pengantaranViaList", PengantaranVia.getAllAsMap());
            model.addAttribute("mitraListJson", "[]");
            model.addAttribute("jenisListJson", "[]");
            model.addAttribute("ukuranJson", "{}");
            model.addAttribute("hargaListJson", "[]");
            model.addAttribute("existingItemsJson", "[]");
            model.addAttribute("lockedExistingItemsJson", "[]");
            model.addAttribute("selectedLockedBonIdsJson", "[]");
            model.addAttribute("availableBonList", Collections.emptyList());
            model.addAttribute("perjalananId", perjalananId != null ? perjalananId : "");
        }
    }

    public void populateEditFormData(Model model, String perjalananId) {
        try {
            List<?> editableBons = bonRepo.findByPerjalananIdOrderByCreatedAtAsc(perjalananId).stream()
                .filter(item -> !Boolean.FALSE.equals(item.getEditableDariPerjalanan()))
                .toList();
            List<?> lockedBons = bonRepo.findByPerjalananIdOrderByCreatedAtAsc(perjalananId).stream()
                .filter(item -> Boolean.FALSE.equals(item.getEditableDariPerjalanan()))
                .toList();
            model.addAttribute("pengantaranViaList", PengantaranVia.getAllAsMap());
            model.addAttribute("mitraListJson", mapper.writeValueAsString(getSortedMitraListRingkas()));
            model.addAttribute("jenisListJson", mapper.writeValueAsString(JenisBarang.getAllAsMap()));
            model.addAttribute("ukuranJson", mapper.writeValueAsString(UkuranBarang.getByJenisAsMap()));
            model.addAttribute("hargaListJson", mapper.writeValueAsString(getHargaListRingkas()));
            model.addAttribute("existingItemsJson", mapper.writeValueAsString(editableBons));
            model.addAttribute("lockedExistingItemsJson", mapper.writeValueAsString(lockedBons));
            model.addAttribute("selectedLockedBonIdsJson", mapper.writeValueAsString(
                lockedBons.stream()
                    .map(item -> ((com.accounting.template.model.Bon) item).getId())
                    .toList()
            ));
            model.addAttribute("availableBonList", buildAvailableBonList(perjalananId));
            model.addAttribute("perjalananId", perjalananId != null ? perjalananId : "");
        } catch (Exception e) {
            populateFormData(model, perjalananId);
        }
    }

    public void populateSelectedLockedExistingItems(Model model, List<String> bonIds) {
        try {
            List<com.accounting.template.model.Bon> lockedBons = bonIds == null || bonIds.isEmpty()
                ? List.of()
                : bonRepo.findAllById(bonIds).stream()
                    .filter(item -> Boolean.FALSE.equals(item.getEditableDariPerjalanan()))
                    .toList();
            model.addAttribute("lockedExistingItemsJson", mapper.writeValueAsString(lockedBons));
            model.addAttribute("selectedLockedBonIdsJson", mapper.writeValueAsString(
                lockedBons.stream().map(com.accounting.template.model.Bon::getId).toList()
            ));
        } catch (Exception ignored) {
            model.addAttribute("lockedExistingItemsJson", "[]");
            model.addAttribute("selectedLockedBonIdsJson", "[]");
        }
    }

    public void populateExistingRequestItems(Model model, Object items) {
        try {
            model.addAttribute("existingItemsJson",
                mapper.writeValueAsString(items != null ? items : Collections.emptyList()));
        } catch (Exception ignored) {
            model.addAttribute("existingItemsJson", "[]");
        }
    }

    private List<Map<String, Object>> buildAvailableBonList(String perjalananId) {
        List<Map<String, Object>> result = new ArrayList<>();
        dataCache.get("bon.findAllRingkas", () -> bonRepo.findAllRingkas(Sort.by(Sort.Direction.DESC, "createdAt"))).forEach(bon -> {
            if (result.size() >= 300) {
                return;
            }
            if (perjalananId != null && !perjalananId.isBlank() && perjalananId.equals(bon.getPerjalananId())) {
                return;
            }
            if ("DIBATALKAN".equalsIgnoreCase(bon.getPerjalananStatus())) {
                return;
            }
            // Hanya bon yang belum lunas terverifikasi (bon hutang) yang bisa dibawa.
            boolean lunas = bon.getPembayaran() != null
                && "Lunas".equalsIgnoreCase(bon.getPembayaran().getStatusPembayaran())
                && "TERVERIFIKASI".equalsIgnoreCase(bon.getPembayaran().getStatusVerifikasiPelunasan());
            if (lunas) {
                return;
            }
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", bon.getId());
            item.put("noBon", bon.getNoBon());
            item.put("noPerjalanan", bon.getNoPerjalanan());
            item.put("mitraNama", bon.getMitraNama());
            item.put("statusBayar", bon.getPembayaran() != null && bon.getPembayaran().getStatusPembayaran() != null
                ? bon.getPembayaran().getStatusPembayaran()
                : "Belum Lunas");
            item.put("totalUnit", bon.getTotalUnit() != null ? bon.getTotalUnit() : 0);
            item.put("totalHarga", bon.getTotalHarga() != null ? bon.getTotalHarga() : 0L);
            result.add(item);
        });
        return result;
    }

    /** Data mitra ringkas untuk dropdown JS (id, nama, kode saja). */
    private List<Map<String, Object>> getSortedMitraListRingkas() {
        return mitraRepo.findAll(Sort.by(Sort.Direction.ASC, "namaToko")).stream()
            .sorted(Comparator.comparing(
                item -> item.getNamaToko() != null ? item.getNamaToko().toLowerCase() : ""
            ))
            .map(item -> {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("id", item.getId());
                row.put("namaToko", item.getNamaToko());
                row.put("kodeToko", item.getKodeToko());
                return row;
            })
            .toList();
    }

    /** Data jenis harga ringkas untuk dropdown JS (id, nama saja). */
    private List<Map<String, Object>> getHargaListRingkas() {
        return jenisHargaRepo.findAll().stream()
            .map(item -> {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("id", item.getId());
                row.put("namaJenisHarga", item.getNamaJenisHarga());
                return row;
            })
            .toList();
    }
}
