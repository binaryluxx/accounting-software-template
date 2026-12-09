package com.accounting.template.service;

import com.accounting.template.dto.request.ReminderRequest;
import com.accounting.template.model.Mitra;
import com.accounting.template.model.Reminder;
import com.accounting.template.model.ReminderContactLog;
import com.accounting.template.repository.MitraRepository;
import com.accounting.template.repository.ReminderContactLogRepository;
import com.accounting.template.repository.ReminderRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ReminderService {

    private static final Locale LOCALE_ID = Locale.forLanguageTag("id-ID");

    @Autowired private ReminderRepository reminderRepo;
    @Autowired private ReminderContactLogRepository reminderContactLogRepo;
    @Autowired private MitraRepository mitraRepo;
    @Autowired private LogAktivitasService logService;

    public List<Map<String, Object>> getWeeklyReminderRows(String keyword) {
        String search = keyword != null ? keyword.trim().toLowerCase() : "";
        Map<String, Reminder> byHari = reminderRepo.findAll(Sort.by("createdAt").descending()).stream()
            .collect(Collectors.toMap(item -> item.getHari().toUpperCase(), item -> item, (a, b) -> a, LinkedHashMap::new));

        List<Map<String, Object>> rows = new ArrayList<>();
        for (Map<String, String> hariOption : getHariOptions()) {
            String hariId = hariOption.get("id");
            Reminder reminder = byHari.get(hariId);
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("hari", hariId);
            row.put("hariNama", hariOption.get("nama"));
            row.put("reminder", reminder);
            row.put("mitraCount", reminder != null && reminder.getMitraIds() != null ? reminder.getMitraIds().size() : 0);
            row.put("mitraNamaList", reminder != null ? reminder.getMitraNamaList() : List.of());
            row.put("hasData", reminder != null);
            rows.add(row);
        }

        if (search.isBlank()) return rows;
        return rows.stream().filter(row -> {
            String hariNama = String.valueOf(row.get("hariNama")).toLowerCase();
            @SuppressWarnings("unchecked")
            List<String> mitraNamaList = (List<String>) row.get("mitraNamaList");
            boolean matchHari = hariNama.contains(search);
            boolean matchMitra = mitraNamaList != null && mitraNamaList.stream().anyMatch(item -> item != null && item.toLowerCase().contains(search));
            return matchHari || matchMitra;
        }).toList();
    }

    public Reminder findById(String id) {
        return reminderRepo.findById(id).orElseThrow(() -> new RuntimeException("Reminder tidak ditemukan"));
    }

    public Reminder save(ReminderRequest req) {
        if (reminderRepo.findByHariIgnoreCase(req.getHari()).isPresent()) {
            throw new IllegalArgumentException("Reminder untuk hari tersebut sudah ada. Silakan edit record yang ada.");
        }
        Reminder reminder = new Reminder();
        applyRequest(reminder, req);
        Reminder saved = reminderRepo.save(reminder);
        logService.catat("REMINDER", "TAMBAH", "Tambah reminder hari " + saved.getHari(), saved.getId());
        return saved;
    }

    public Reminder update(String id, ReminderRequest req) {
        Reminder reminder = findById(id);
        reminderRepo.findByHariIgnoreCase(req.getHari())
            .filter(found -> !found.getId().equals(id))
            .ifPresent(found -> {
                throw new IllegalArgumentException("Reminder untuk hari tersebut sudah ada. Silakan edit record yang ada.");
            });
        applyRequest(reminder, req);
        Reminder saved = reminderRepo.save(reminder);
        logService.catat("REMINDER", "EDIT", "Update reminder hari " + saved.getHari(), saved.getId());
        return saved;
    }

    public void delete(String id) {
        Reminder reminder = findById(id);
        reminderRepo.delete(reminder);
        logService.catat("REMINDER", "HAPUS", "Hapus reminder hari " + reminder.getHari(), id);
    }

    public List<Map<String, String>> getHariOptions() {
        List<Map<String, String>> result = new ArrayList<>();
        result.add(hariOption("SENIN", "Senin"));
        result.add(hariOption("SELASA", "Selasa"));
        result.add(hariOption("RABU", "Rabu"));
        result.add(hariOption("KAMIS", "Kamis"));
        result.add(hariOption("JUMAT", "Jumat"));
        result.add(hariOption("SABTU", "Sabtu"));
        result.add(hariOption("MINGGU", "Minggu"));
        return result;
    }

    public List<Mitra> getAllMitra() {
        return mitraRepo.findAll(Sort.by("namaToko").ascending());
    }

    public Map<String, Object> getTodayReminderWidget() {
        String hariIni = getHariKey(LocalDate.now());
        List<Reminder> reminders = reminderRepo.findByHari(hariIni);
        Map<String, Map<String, Object>> byMitra = new LinkedHashMap<>();
        Map<String, ReminderContactLog> logByMitra = reminderContactLogRepo.findByTanggal(LocalDate.now()).stream()
            .collect(Collectors.toMap(ReminderContactLog::getMitraId, item -> item, (a, b) -> b, LinkedHashMap::new));

        for (Reminder reminder : reminders) {
            List<Mitra> mitras = mitraRepo.findAllById(reminder.getMitraIds());
            for (Mitra mitra : mitras) {
                byMitra.computeIfAbsent(mitra.getId(), key -> {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("mitraId", mitra.getId());
                    row.put("namaToko", mitra.getNamaToko());
                    row.put("telepon", mitra.getTelepon() != null ? mitra.getTelepon() : "-");
                    row.put("contactPerson", mitra.getContactPerson() != null ? mitra.getContactPerson() : "-");
                    ReminderContactLog log = logByMitra.get(mitra.getId());
                    row.put("sudahDihubungi", log != null && Boolean.TRUE.equals(log.getSudahDihubungi()));
                    row.put("checkedAt", log != null ? log.getCheckedAt() : null);
                    row.put("checkedBy", log != null ? log.getCheckedBy() : null);
                    return row;
                });
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("hariKey", hariIni);
        result.put("hariLabel", LocalDate.now().getDayOfWeek().getDisplayName(TextStyle.FULL, LOCALE_ID));
        result.put("items", new ArrayList<>(byMitra.values()));
        return result;
    }

    public void toggleTodayContact(String mitraId, boolean checked) {
        Mitra mitra = mitraRepo.findById(mitraId).orElseThrow(() -> new RuntimeException("Mitra reminder tidak ditemukan"));
        ReminderContactLog log = reminderContactLogRepo.findByTanggalAndMitraId(LocalDate.now(), mitraId)
            .orElseGet(ReminderContactLog::new);
        log.setTanggal(LocalDate.now());
        log.setMitraId(mitraId);
        log.setSudahDihubungi(checked);
        log.setCheckedAt(LocalDateTime.now());
        log.setCheckedBy(currentUsername());
        reminderContactLogRepo.save(log);
        logService.catat("REMINDER", checked ? "CHECK" : "UNCHECK",
            (checked ? "Sudah hubungi mitra " : "Batalkan tanda hubungi mitra ") + mitra.getNamaToko(),
            mitraId);
    }

    public String getHariKey(LocalDate date) {
        return switch (date.getDayOfWeek()) {
            case MONDAY -> "SENIN";
            case TUESDAY -> "SELASA";
            case WEDNESDAY -> "RABU";
            case THURSDAY -> "KAMIS";
            case FRIDAY -> "JUMAT";
            case SATURDAY -> "SABTU";
            case SUNDAY -> "MINGGU";
        };
    }

    private void applyRequest(Reminder reminder, ReminderRequest req) {
        String hari = req.getHari() != null ? req.getHari().trim().toUpperCase() : "";
        List<String> mitraIds = req.getMitraIds() != null
            ? req.getMitraIds().stream().filter(item -> item != null && !item.isBlank()).distinct().toList()
            : List.of();
        if (hari.isBlank()) {
            throw new IllegalArgumentException("Hari reminder wajib dipilih.");
        }
        if (mitraIds.isEmpty()) {
            throw new IllegalArgumentException("Minimal pilih 1 mitra reminder.");
        }

        List<Mitra> mitras = mitraRepo.findAllById(mitraIds);
        if (mitras.size() != mitraIds.size()) {
            throw new IllegalArgumentException("Ada mitra reminder yang tidak ditemukan.");
        }

        reminder.setHari(hari);
        reminder.setMitraIds(new ArrayList<>(mitraIds));
        reminder.setMitraNamaList(mitras.stream().map(Mitra::getNamaToko).sorted().toList());
    }

    private Map<String, String> hariOption(String id, String nama) {
        Map<String, String> item = new LinkedHashMap<>();
        item.put("id", id);
        item.put("nama", nama);
        return item;
    }

    private String currentUsername() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null ? auth.getName() : "system";
    }
}
