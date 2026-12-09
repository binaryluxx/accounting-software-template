package com.accounting.template.rbac;

import java.util.EnumSet;
import java.util.Set;

/**
 * Role statis di sistem. Tambah role baru cukup tambahkan entry di enum ini
 * beserta set permission-nya.
 *
 * 3 role:
 *  1. SUPER_ADMIN  - akses penuh ke semua modul
 *  2. ADMIN        - akses ke semua modul kecuali hapus pengguna & kelola role
 *  3. MANAJER      - bisa lihat semua, bisa edit transaksi & verifikasi
 */
public enum AppRole {

    SUPER_ADMIN(
        "Super Admin",
        "Akses penuh ke seluruh sistem",
        EnumSet.allOf(Permission.class)
    ),

    ADMIN(
        "Admin",
        "Kelola operasional harian, tidak bisa hapus",
        EnumSet.of(
            Permission.DASHBOARD_VIEW,
            Permission.DASHBOARD_SUMMARY_VIEW,
            Permission.DASHBOARD_PAYMENT_SUMMARY_VIEW,
            Permission.DASHBOARD_DUE_SOON_VIEW,
            Permission.DASHBOARD_TRIP_ACTION_VIEW,
            Permission.DASHBOARD_REMINDER_VIEW,
            Permission.DASHBOARD_ACTIVITY_VIEW,
            Permission.GUDANG_VIEW, Permission.GUDANG_STOCK_OVERVIEW, Permission.GUDANG_DETAIL_VIEW, Permission.GUDANG_CREATE, Permission.GUDANG_EDIT, Permission.GUDANG_VERIFY, Permission.GUDANG_SUBMIT_REVISION, Permission.GUDANG_EXPORT,
            Permission.TRANSAKSI_VIEW, Permission.TRANSAKSI_CREATE, Permission.TRANSAKSI_EDIT, Permission.TRANSAKSI_UPDATE_PAYMENT, Permission.TRANSAKSI_SUBMIT_REVISION, Permission.TRANSAKSI_VERIFY, Permission.TRANSAKSI_VERIFY_PELUNASAN, Permission.TRANSAKSI_EXPORT,
            Permission.PERJALANAN_VIEW, Permission.PERJALANAN_CREATE, Permission.PERJALANAN_EDIT, Permission.PERJALANAN_VERIFY, Permission.PERJALANAN_COMPLETE, Permission.PERJALANAN_SUBMIT_REVISION, Permission.PERJALANAN_EXPORT,
            Permission.RUTE_VIEW, Permission.RUTE_EXPORT,
            Permission.CUSTOMER_CARE_VIEW, Permission.CUSTOMER_CARE_CREATE, Permission.CUSTOMER_CARE_EDIT, Permission.CUSTOMER_CARE_DELETE,
            Permission.LAPORAN_KEUANGAN_VIEW, Permission.LAPORAN_KEUANGAN_POST, Permission.LAPORAN_KEUANGAN_EXPORT,
            Permission.MITRA_VIEW, Permission.MITRA_CREATE, Permission.MITRA_EDIT,
            Permission.REMINDER_VIEW, Permission.REMINDER_CREATE, Permission.REMINDER_EDIT, Permission.REMINDER_DELETE,
            Permission.JENIS_HARGA_VIEW, Permission.JENIS_HARGA_CREATE, Permission.JENIS_HARGA_EDIT,
            Permission.PENGGUNA_VIEW, Permission.PENGGUNA_CREATE, Permission.PENGGUNA_EDIT,
            Permission.ROLE_VIEW, Permission.ROLE_CREATE, Permission.ROLE_EDIT, Permission.ROLE_DELETE,
            Permission.BACKUP_VIEW, Permission.BACKUP_DOWNLOAD, Permission.UPLOAD_STORAGE_VIEW, Permission.UPLOAD_STORAGE_DOWNLOAD, Permission.UPLOAD_STORAGE_DELETE, Permission.TRACKING_BARANG_VIEW, Permission.TRACKING_BARANG_EXPORT,
            Permission.LOG_VIEW, Permission.LOGIN_LOG_VIEW, Permission.CRON_LOG_VIEW
        )
    ),

    MANAJER(
        "Manajer",
        "Lihat semua data, verifikasi gudang & perjalanan",
        EnumSet.of(
            Permission.DASHBOARD_VIEW,
            Permission.DASHBOARD_SUMMARY_VIEW,
            Permission.DASHBOARD_PAYMENT_SUMMARY_VIEW,
            Permission.DASHBOARD_DUE_SOON_VIEW,
            Permission.DASHBOARD_TRIP_ACTION_VIEW,
            Permission.DASHBOARD_REMINDER_VIEW,
            Permission.DASHBOARD_ACTIVITY_VIEW,
            Permission.GUDANG_VIEW, Permission.GUDANG_STOCK_OVERVIEW, Permission.GUDANG_DETAIL_VIEW, Permission.GUDANG_VERIFY, Permission.GUDANG_SUBMIT_REVISION, Permission.GUDANG_EXPORT,
            Permission.TRANSAKSI_VIEW, Permission.TRANSAKSI_UPDATE_PAYMENT, Permission.TRANSAKSI_SUBMIT_REVISION, Permission.TRANSAKSI_VERIFY, Permission.TRANSAKSI_VERIFY_PELUNASAN, Permission.TRANSAKSI_EXPORT,
            Permission.PERJALANAN_VIEW, Permission.PERJALANAN_VERIFY, Permission.PERJALANAN_COMPLETE, Permission.PERJALANAN_SUBMIT_REVISION, Permission.PERJALANAN_EXPORT,
            Permission.RUTE_VIEW, Permission.RUTE_EXPORT,
            Permission.CUSTOMER_CARE_VIEW, Permission.CUSTOMER_CARE_CREATE, Permission.CUSTOMER_CARE_EDIT,
            Permission.LAPORAN_KEUANGAN_VIEW, Permission.LAPORAN_KEUANGAN_EXPORT,
            Permission.MITRA_VIEW,
            Permission.REMINDER_VIEW, Permission.REMINDER_EDIT,
            Permission.JENIS_HARGA_VIEW,
            Permission.PENGGUNA_VIEW,
            Permission.BACKUP_VIEW, Permission.UPLOAD_STORAGE_VIEW, Permission.TRACKING_BARANG_VIEW, Permission.TRACKING_BARANG_EXPORT,
            Permission.LOG_VIEW, Permission.LOGIN_LOG_VIEW, Permission.CRON_LOG_VIEW
        )
    );

    private final String displayName;
    private final String description;
    private final Set<Permission> permissions;

    AppRole(String displayName, String description, Set<Permission> permissions) {
        this.displayName = displayName;
        this.description = description;
        this.permissions = permissions;
    }

    public String getDisplayName() { return displayName; }
    public String getDescription() { return description; }
    public Set<Permission> getPermissions() { return permissions; }

    public boolean hasPermission(Permission permission) {
        return permissions.contains(permission);
    }

    public Set<String> getPermissionNames() {
        return permissions.stream().map(Enum::name).collect(java.util.stream.Collectors.toCollection(java.util.LinkedHashSet::new));
    }

    public static AppRole fromStringOrNull(String name) {
        if (name == null || name.isBlank()) return null;
        try {
            return AppRole.valueOf(name.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
