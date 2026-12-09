package com.accounting.template.rbac;

import org.springframework.beans.factory.annotation.Autowired;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class PermissionInterceptor implements HandlerInterceptor {

    @Autowired
    private PermissionEvaluator perm;

    /**
     * Mapping URL pattern → Permission yang dibutuhkan.
     * Urutan penting: lebih spesifik di atas.
     */
    private static final Map<String, Permission> ROUTE_PERMISSIONS = new LinkedHashMap<>();

    static {
        // Gudang
        ROUTE_PERMISSIONS.put("/gudang/export", Permission.GUDANG_EXPORT);
        ROUTE_PERMISSIONS.put("/gudang/verifikasi", Permission.GUDANG_DETAIL_VIEW);
        ROUTE_PERMISSIONS.put("/gudang/tambah", Permission.GUDANG_CREATE);
        ROUTE_PERMISSIONS.put("/gudang/hapus", Permission.GUDANG_DELETE);
        ROUTE_PERMISSIONS.put("/gudang", Permission.GUDANG_VIEW);

        // Transaksi
        ROUTE_PERMISSIONS.put("/tagihan-bon/export", Permission.TRANSAKSI_EXPORT);
        ROUTE_PERMISSIONS.put("/tagihan-bon/invoice/bulk", Permission.TRANSAKSI_EXPORT);
        ROUTE_PERMISSIONS.put("/tagihan-bon/invoice/bulk-compact", Permission.TRANSAKSI_EXPORT);
        ROUTE_PERMISSIONS.put("/tagihan-bon/invoice/bulk-zip", Permission.TRANSAKSI_EXPORT);
        ROUTE_PERMISSIONS.put("/tagihan-bon/tambah", Permission.TRANSAKSI_CREATE);
        ROUTE_PERMISSIONS.put("/tagihan-bon/edit", Permission.TRANSAKSI_EDIT);
        ROUTE_PERMISSIONS.put("/tagihan-bon/hapus", Permission.TRANSAKSI_DELETE);
        ROUTE_PERMISSIONS.put("/tagihan-bon/revisi", Permission.TRANSAKSI_SUBMIT_REVISION);
        ROUTE_PERMISSIONS.put("/tagihan-bon/pembayaran", Permission.TRANSAKSI_UPDATE_PAYMENT);
        ROUTE_PERMISSIONS.put("/tagihan-bon/pelunasan/bulk-terima", Permission.TRANSAKSI_VERIFY_PELUNASAN);
        ROUTE_PERMISSIONS.put("/tagihan-bon", Permission.TRANSAKSI_VIEW);

        // Perjalanan
        ROUTE_PERMISSIONS.put("/perjalanan/export", Permission.PERJALANAN_EXPORT);
        ROUTE_PERMISSIONS.put("/perjalanan/verifikasi", Permission.PERJALANAN_VERIFY);
        ROUTE_PERMISSIONS.put("/perjalanan/info", Permission.PERJALANAN_SUBMIT_REVISION);
        ROUTE_PERMISSIONS.put("/perjalanan/tambah", Permission.PERJALANAN_CREATE);
        ROUTE_PERMISSIONS.put("/perjalanan/update", Permission.PERJALANAN_EDIT);
        ROUTE_PERMISSIONS.put("/perjalanan/hapus", Permission.PERJALANAN_DELETE);
        ROUTE_PERMISSIONS.put("/perjalanan", Permission.PERJALANAN_VIEW);

        // Rute (laporan + perencanaan rute)
        ROUTE_PERMISSIONS.put("/rute/export", Permission.RUTE_EXPORT);
        ROUTE_PERMISSIONS.put("/rute/rencana", Permission.RUTE_VIEW);
        ROUTE_PERMISSIONS.put("/rute", Permission.RUTE_VIEW);

        // Mitra
        ROUTE_PERMISSIONS.put("/mitra/tambah", Permission.MITRA_CREATE);
        ROUTE_PERMISSIONS.put("/mitra/update", Permission.MITRA_EDIT);
        ROUTE_PERMISSIONS.put("/mitra/hapus", Permission.MITRA_DELETE);
        ROUTE_PERMISSIONS.put("/mitra", Permission.MITRA_VIEW);

        // Customer Care (masukan pelanggan)
        ROUTE_PERMISSIONS.put("/customer-care/export", Permission.CUSTOMER_CARE_VIEW);
        ROUTE_PERMISSIONS.put("/customer-care/tambah", Permission.CUSTOMER_CARE_CREATE);
        ROUTE_PERMISSIONS.put("/customer-care/update", Permission.CUSTOMER_CARE_EDIT);
        ROUTE_PERMISSIONS.put("/customer-care/hapus", Permission.CUSTOMER_CARE_DELETE);
        ROUTE_PERMISSIONS.put("/customer-care", Permission.CUSTOMER_CARE_VIEW);

        // Laporan Keuangan
        ROUTE_PERMISSIONS.put("/laporan-keuangan/kas", Permission.LAPORAN_KEUANGAN_POST);
        ROUTE_PERMISSIONS.put("/laporan-keuangan/export", Permission.LAPORAN_KEUANGAN_EXPORT);
        ROUTE_PERMISSIONS.put("/laporan-keuangan", Permission.LAPORAN_KEUANGAN_VIEW);

        // Reminder
        ROUTE_PERMISSIONS.put("/reminder/tambah", Permission.REMINDER_CREATE);
        ROUTE_PERMISSIONS.put("/reminder/update", Permission.REMINDER_EDIT);
        ROUTE_PERMISSIONS.put("/reminder/hapus", Permission.REMINDER_DELETE);
        ROUTE_PERMISSIONS.put("/reminder/toggle-hubungi", Permission.REMINDER_EDIT);
        ROUTE_PERMISSIONS.put("/reminder", Permission.REMINDER_VIEW);

        // Role
        ROUTE_PERMISSIONS.put("/pengaturan/role/tambah", Permission.ROLE_CREATE);
        ROUTE_PERMISSIONS.put("/pengaturan/role/update", Permission.ROLE_EDIT);
        ROUTE_PERMISSIONS.put("/pengaturan/role/hapus", Permission.ROLE_DELETE);
        ROUTE_PERMISSIONS.put("/pengaturan/role", Permission.ROLE_VIEW);

        // Backup Arsip
        ROUTE_PERMISSIONS.put("/backup-arsip/uploads/preview", Permission.UPLOAD_STORAGE_VIEW);
        ROUTE_PERMISSIONS.put("/backup-arsip/uploads/delete", Permission.UPLOAD_STORAGE_DELETE);
        ROUTE_PERMISSIONS.put("/backup-arsip/uploads/download-file", Permission.UPLOAD_STORAGE_DOWNLOAD);
        ROUTE_PERMISSIONS.put("/backup-arsip/uploads/download-folder", Permission.UPLOAD_STORAGE_DOWNLOAD);
        ROUTE_PERMISSIONS.put("/backup-arsip/uploads/download-selected", Permission.UPLOAD_STORAGE_DOWNLOAD);
        ROUTE_PERMISSIONS.put("/backup-arsip/download", Permission.BACKUP_DOWNLOAD);
        ROUTE_PERMISSIONS.put("/backup-arsip", Permission.BACKUP_VIEW);
        ROUTE_PERMISSIONS.put("/tracking-barang/export", Permission.TRACKING_BARANG_EXPORT);
        ROUTE_PERMISSIONS.put("/tracking-barang", Permission.TRACKING_BARANG_VIEW);

        // Jenis Harga
        ROUTE_PERMISSIONS.put("/pengaturan/jenis-harga/tambah", Permission.JENIS_HARGA_CREATE);
        ROUTE_PERMISSIONS.put("/pengaturan/jenis-harga/update", Permission.JENIS_HARGA_EDIT);
        ROUTE_PERMISSIONS.put("/pengaturan/jenis-harga/hapus", Permission.JENIS_HARGA_DELETE);
        ROUTE_PERMISSIONS.put("/pengaturan/jenis-harga", Permission.JENIS_HARGA_VIEW);

        // User (sebelumnya "Pengguna"; /pengguna hanya untuk redirect)
        ROUTE_PERMISSIONS.put("/user/tambah", Permission.PENGGUNA_CREATE);
        ROUTE_PERMISSIONS.put("/user/update", Permission.PENGGUNA_EDIT);
        ROUTE_PERMISSIONS.put("/user/hapus", Permission.PENGGUNA_DELETE);
        ROUTE_PERMISSIONS.put("/user/reset-password", Permission.PENGGUNA_EDIT);
        ROUTE_PERMISSIONS.put("/user", Permission.PENGGUNA_VIEW);
        ROUTE_PERMISSIONS.put("/pengguna", Permission.PENGGUNA_VIEW);

        // Log
        ROUTE_PERMISSIONS.put("/log-cron", Permission.CRON_LOG_VIEW);
        ROUTE_PERMISSIONS.put("/log-login", Permission.LOGIN_LOG_VIEW);
        ROUTE_PERMISSIONS.put("/log", Permission.LOG_VIEW);
    }

    @Override
    public boolean preHandle(HttpServletRequest request,
                             HttpServletResponse response,
                             Object handler) throws Exception {

        String path = request.getRequestURI();

        // Skip static resources & auth
        if (path.startsWith("/css") || path.startsWith("/js") ||
            path.startsWith("/images") || path.equals("/login") ||
            path.equals("/logout") || path.startsWith("/profil") ||
            path.equals("/user/heartbeat")) {
            return true;
        }

        if (path.startsWith("/dashboard") || "/".equals(path)) {
            if (!perm.hasAny(
                Permission.DASHBOARD_VIEW,
                Permission.DASHBOARD_SUMMARY_VIEW,
                Permission.DASHBOARD_PAYMENT_SUMMARY_VIEW,
                Permission.DASHBOARD_DUE_SOON_VIEW,
                Permission.DASHBOARD_TRIP_ACTION_VIEW,
                Permission.DASHBOARD_REMINDER_VIEW,
                Permission.DASHBOARD_ACTIVITY_VIEW
            )) {
                response.sendRedirect("/akses-ditolak");
                return false;
            }
            return true;
        }

        if ("/gudang".equals(path) || path.startsWith("/gudang?")) {
            if (!perm.hasAny(Permission.GUDANG_VIEW, Permission.GUDANG_STOCK_OVERVIEW)) {
                response.sendRedirect("/akses-ditolak");
                return false;
            }
            return true;
        }

        if ("/backup-arsip".equals(path) || path.startsWith("/backup-arsip?")) {
            if (!perm.hasAny(Permission.BACKUP_VIEW, Permission.UPLOAD_STORAGE_VIEW)) {
                response.sendRedirect("/akses-ditolak");
                return false;
            }
            return true;
        }

        if (path.matches("^/gudang/verifikasi/[^/]+/(terima|tolak)$")) {
            if (!perm.has(Permission.GUDANG_VERIFY)) {
                response.sendRedirect("/akses-ditolak");
                return false;
            }
            return true;
        }

        if (path.matches("^/perjalanan/verifikasi/[^/]+/selesai$")) {
            if (!perm.has(Permission.PERJALANAN_COMPLETE)) {
                response.sendRedirect("/akses-ditolak");
                return false;
            }
            return true;
        }

        if (path.matches("^/tagihan-bon/revisi/[^/]+/(terima|tolak)$")) {
            if (!perm.has(Permission.TRANSAKSI_VERIFY)) {
                response.sendRedirect("/akses-ditolak");
                return false;
            }
            return true;
        }

        if (path.matches("^/tagihan-bon/pelunasan/[^/]+/download$")) {
            if (!perm.has(Permission.TRANSAKSI_VIEW)) {
                response.sendRedirect("/akses-ditolak");
                return false;
            }
            return true;
        }

        if (path.matches("^/tagihan-bon/pelunasan/[^/]+/preview/[^/]+$")) {
            if (!perm.has(Permission.TRANSAKSI_VERIFY_PELUNASAN)) {
                response.sendRedirect("/akses-ditolak");
                return false;
            }
            return true;
        }

        if (path.matches("^/tagihan-bon/pelunasan/[^/]+/preview-data/[^/]+$")) {
            if (!perm.has(Permission.TRANSAKSI_VERIFY_PELUNASAN)) {
                response.sendRedirect("/akses-ditolak");
                return false;
            }
            return true;
        }

        if (path.matches("^/tagihan-bon/pelunasan/[^/]+/(verifikasi|terima|tolak)$")) {
            if (!perm.has(Permission.TRANSAKSI_VERIFY_PELUNASAN)) {
                response.sendRedirect("/akses-ditolak");
                return false;
            }
            return true;
        }

        if (path.matches("^/tagihan-bon/revisi/[^/]+/ajukan$")) {
            if (!perm.has(Permission.TRANSAKSI_SUBMIT_REVISION)) {
                response.sendRedirect("/akses-ditolak");
                return false;
            }
            return true;
        }

        // Cek permission berdasarkan prefix URL (spesifik ke general)
        for (Map.Entry<String, Permission> entry : ROUTE_PERMISSIONS.entrySet()) {
            if (path.startsWith(entry.getKey())) {
                if (!perm.has(entry.getValue())) {
                    response.sendRedirect("/akses-ditolak");
                    return false;
                }
                break;
            }
        }
        return true;
    }
}
