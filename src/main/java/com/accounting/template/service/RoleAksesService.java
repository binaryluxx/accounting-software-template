package com.accounting.template.service;

import com.accounting.template.dto.request.RoleAksesRequest;
import com.accounting.template.exception.DuplicateResourceException;
import com.accounting.template.exception.ResourceNotFoundException;
import com.accounting.template.model.RoleAkses;
import com.accounting.template.rbac.AppRole;
import com.accounting.template.rbac.Permission;
import com.accounting.template.repository.PenggunaRepository;
import com.accounting.template.repository.RoleAksesRepository;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@Service
public class RoleAksesService {

    @Autowired private RoleAksesRepository repo;
    @Autowired private PenggunaRepository penggunaRepository;

    @PostConstruct
    public void seedDefaultRoles() {
        cleanupLegacyStaffGudangRole();
        for (AppRole appRole : AppRole.values()) {
            Optional<RoleAkses> existing = repo.findByKodeRole(appRole.name());
            if (existing.isPresent()) {
                RoleAkses role = existing.get();
                role.setNamaRole(appRole.getDisplayName());
                role.setDeskripsi(appRole.getDescription());
                role.setBuiltIn(true);
                if (appRole == AppRole.SUPER_ADMIN) {
                    role.setPermissions(new ArrayList<>(appRole.getPermissionNames()));
                } else {
                    // Role bawaan: tambahkan permission baru yang belum ada,
                    // tanpa menghapus permission yang sudah dimiliki.
                    List<String> current = role.getPermissions() != null
                        ? new ArrayList<>(role.getPermissions())
                        : new ArrayList<>();
                    for (String permName : appRole.getPermissionNames()) {
                        if (!current.contains(permName)) {
                            current.add(permName);
                        }
                    }
                    role.setPermissions(current);
                }
                repo.save(role);
                continue;
            }
            RoleAkses role = new RoleAkses();
            role.setKodeRole(appRole.name());
            role.setNamaRole(appRole.getDisplayName());
            role.setDeskripsi(appRole.getDescription());
            role.setPermissions(new ArrayList<>(appRole.getPermissionNames()));
            role.setBuiltIn(true);
            repo.save(role);
        }
    }

    public Page<RoleAkses> findAll(String keyword, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("nama_role").ascending());
        if (keyword != null && !keyword.isBlank()) {
            return repo.findByKeyword(keyword.trim(), pageable);
        }
        return repo.findAll(pageable);
    }

    public List<RoleAkses> findAllActiveOptions() {
        return repo.findAll(Sort.by("nama_role").ascending());
    }

    public List<RoleAkses> findAssignableOptions() {
        return findAssignableOptions(null);
    }

    public List<RoleAkses> findAssignableOptions(String currentRoleCode) {
        String normalizedCurrentRole = normalizeKodeRole(currentRoleCode);
        return repo.findAll(Sort.by("nama_role").ascending()).stream()
            .filter(role -> !AppRole.SUPER_ADMIN.name().equals(role.getKodeRole())
                || AppRole.SUPER_ADMIN.name().equals(normalizedCurrentRole))
            .toList();
    }

    public RoleAkses findById(String id) {
        return repo.findById(id).orElseThrow(() -> new ResourceNotFoundException("Role tidak ditemukan"));
    }

    public Optional<RoleAkses> findByKodeRole(String kodeRole) {
        if (kodeRole == null || kodeRole.isBlank()) {
            return Optional.empty();
        }
        return repo.findByKodeRole(normalizeKodeRole(kodeRole));
    }

    public String getDisplayName(String kodeRole) {
        Optional<RoleAkses> role = findByKodeRole(kodeRole);
        if (role.isPresent()) {
            return role.get().getNamaRole();
        }
        AppRole staticRole = AppRole.fromStringOrNull(kodeRole);
        if (staticRole != null) {
            return staticRole.getDisplayName();
        }
        return kodeRole == null || kodeRole.isBlank() ? "-" : normalizeKodeRole(kodeRole);
    }

    public Set<String> getPermissionNames(String kodeRole) {
        Optional<RoleAkses> role = findByKodeRole(kodeRole);
        if (role.isPresent()) {
            return new LinkedHashSet<>(role.get().getPermissions());
        }
        AppRole staticRole = AppRole.fromStringOrNull(kodeRole);
        return staticRole != null ? staticRole.getPermissionNames() : Set.of();
    }

    public RoleAkses save(RoleAksesRequest req) {
        String kodeRole = normalizeKodeRole(req.getKodeRole());
        if (repo.existsByKodeRole(kodeRole)) {
            throw new DuplicateResourceException("Kode role '" + kodeRole + "' sudah digunakan");
        }
        RoleAkses role = new RoleAkses();
        applyRequest(role, req);
        return repo.save(role);
    }

    public RoleAkses update(String id, RoleAksesRequest req) {
        RoleAkses role = findById(id);
        String kodeRole = normalizeKodeRole(req.getKodeRole());
        if (repo.existsByKodeRoleAndIdNot(kodeRole, id)) {
            throw new DuplicateResourceException("Kode role '" + kodeRole + "' sudah digunakan");
        }
        applyRequest(role, req);
        return repo.save(role);
    }

    public void delete(String id) {
        RoleAkses role = findById(id);
        if (penggunaRepository.existsByRole(role.getKodeRole())) {
            throw new IllegalStateException("Role masih digunakan oleh pengguna dan tidak bisa dihapus");
        }
        repo.delete(role);
    }

    public Map<String, List<Permission>> getPermissionGroups() {
        Map<String, List<Permission>> groups = new LinkedHashMap<>();
        groups.put("Dashboard", List.of(
            Permission.DASHBOARD_SUMMARY_VIEW,
            Permission.DASHBOARD_PAYMENT_SUMMARY_VIEW,
            Permission.DASHBOARD_DUE_SOON_VIEW,
            Permission.DASHBOARD_TRIP_ACTION_VIEW,
            Permission.DASHBOARD_REMINDER_VIEW,
            Permission.DASHBOARD_ACTIVITY_VIEW
        ));
        groups.put("Gudang", List.of(
            Permission.GUDANG_VIEW, Permission.GUDANG_STOCK_OVERVIEW, Permission.GUDANG_DETAIL_VIEW, Permission.GUDANG_CREATE, Permission.GUDANG_EDIT, Permission.GUDANG_DELETE, Permission.GUDANG_VERIFY, Permission.GUDANG_SUBMIT_REVISION, Permission.GUDANG_EXPORT
        ));
        groups.put("Perjalanan", List.of(
            Permission.PERJALANAN_VIEW, Permission.PERJALANAN_CREATE, Permission.PERJALANAN_EDIT, Permission.PERJALANAN_DELETE, Permission.PERJALANAN_VERIFY, Permission.PERJALANAN_COMPLETE, Permission.PERJALANAN_SUBMIT_REVISION, Permission.PERJALANAN_EXPORT
        ));
        groups.put("Rute", List.of(
            Permission.RUTE_VIEW, Permission.RUTE_EXPORT
        ));
        groups.put("Tagihan Bon", List.of(
            Permission.TRANSAKSI_VIEW, Permission.TRANSAKSI_CREATE, Permission.TRANSAKSI_EDIT, Permission.TRANSAKSI_DELETE, Permission.TRANSAKSI_UPDATE_PAYMENT, Permission.TRANSAKSI_SUBMIT_REVISION, Permission.TRANSAKSI_VERIFY, Permission.TRANSAKSI_VERIFY_PELUNASAN, Permission.TRANSAKSI_EXPORT
        ));
        groups.put("Mitra", List.of(
            Permission.MITRA_VIEW, Permission.MITRA_CREATE, Permission.MITRA_EDIT, Permission.MITRA_DELETE
        ));
        groups.put("Customer Care", List.of(
            Permission.CUSTOMER_CARE_VIEW, Permission.CUSTOMER_CARE_CREATE, Permission.CUSTOMER_CARE_EDIT, Permission.CUSTOMER_CARE_DELETE
        ));
        groups.put("Laporan Keuangan", List.of(
            Permission.LAPORAN_KEUANGAN_VIEW, Permission.LAPORAN_KEUANGAN_POST,
            Permission.LAPORAN_KEUANGAN_MODAL_VIEW, Permission.LAPORAN_KEUANGAN_EXPORT
        ));
        groups.put("Reminder", List.of(
            Permission.REMINDER_VIEW, Permission.REMINDER_CREATE, Permission.REMINDER_EDIT, Permission.REMINDER_DELETE
        ));
        groups.put("Jenis Harga", List.of(
            Permission.JENIS_HARGA_VIEW, Permission.JENIS_HARGA_CREATE, Permission.JENIS_HARGA_EDIT, Permission.JENIS_HARGA_DELETE
        ));
        groups.put("User", List.of(
            Permission.PENGGUNA_VIEW, Permission.PENGGUNA_CREATE, Permission.PENGGUNA_EDIT, Permission.PENGGUNA_DELETE
        ));
        groups.put("Role", List.of(
            Permission.ROLE_VIEW, Permission.ROLE_CREATE, Permission.ROLE_EDIT, Permission.ROLE_DELETE
        ));
        groups.put("Backup Arsip", List.of(
            Permission.BACKUP_VIEW, Permission.BACKUP_DOWNLOAD, Permission.UPLOAD_STORAGE_VIEW, Permission.UPLOAD_STORAGE_DOWNLOAD, Permission.UPLOAD_STORAGE_DELETE
        ));
        groups.put("Tracking Kategori Barang", List.of(
            Permission.TRACKING_BARANG_VIEW, Permission.TRACKING_BARANG_EXPORT
        ));
        groups.put("Log Aktivitas", List.of(
            Permission.LOG_VIEW
        ));
        groups.put("Log Login", List.of(
            Permission.LOGIN_LOG_VIEW
        ));
        groups.put("Log Cron Job", List.of(
            Permission.CRON_LOG_VIEW
        ));
        return groups;
    }

    public List<Map<String, String>> getPermissionOptionList() {
        List<Map<String, String>> options = new ArrayList<>();
        for (Permission permission : Permission.values()) {
            Map<String, String> row = new LinkedHashMap<>();
            row.put("name", permission.name());
            row.put("label", humanizePermission(permission));
            options.add(row);
        }
        return options;
    }

    public String humanizePermission(Permission permission) {
        return Arrays.stream(permission.name().split("_"))
            .map(part -> part.substring(0, 1) + part.substring(1).toLowerCase(Locale.ROOT))
            .reduce((a, b) -> a + " " + b)
            .orElse(permission.name());
    }

    public void applyRequest(RoleAkses role, RoleAksesRequest req) {
        role.setKodeRole(normalizeKodeRole(req.getKodeRole()));
        role.setNamaRole(req.getNamaRole() != null ? req.getNamaRole().trim() : "");
        role.setDeskripsi(req.getDeskripsi() != null ? req.getDeskripsi().trim() : "");
        List<String> sanitized = req.getPermissions() != null
            ? req.getPermissions().stream()
                .filter(value -> value != null && !value.isBlank())
                .distinct()
                .toList()
            : List.of();
        role.setPermissions(new ArrayList<>(sanitized));
    }

    public String normalizeKodeRole(String kodeRole) {
        return kodeRole == null ? "" : kodeRole.trim().toUpperCase(Locale.ROOT).replace(' ', '_');
    }

    public void cleanupLegacyStaffGudangRole() {
        repo.findByKodeRole("STAFF_GUDANG").ifPresent(role -> {
            if (!penggunaRepository.existsByRole("STAFF_GUDANG")) {
                repo.delete(role);
            }
        });
    }
}
