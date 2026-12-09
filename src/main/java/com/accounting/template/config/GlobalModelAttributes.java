package com.accounting.template.config;

import com.accounting.template.constant.JenisBarang;
import com.accounting.template.constant.KategoriToko;
import com.accounting.template.constant.UkuranBarang;
import com.accounting.template.model.Notifikasi;
import com.accounting.template.rbac.PermissionEvaluator;
import com.accounting.template.service.NotifikasiService;
import com.accounting.template.service.RequestDataCache;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.util.List;

/**
 * PERUBAHAN: tambah inject notifikasiList dan notifCount ke semua template.
 * Ganti file config/GlobalModelAttributes.java yang lama dengan ini.
 */
@ControllerAdvice
public class GlobalModelAttributes {

    @Autowired private PermissionEvaluator permissionEvaluator;
    @Autowired private NotifikasiService notifikasiService;
    @Autowired private RequestDataCache dataCache;

    @ModelAttribute("perm")
    public PermissionEvaluator permissionEvaluator() { return permissionEvaluator; }

    @ModelAttribute("jenisBarangList")
    public List<JenisBarang> jenisBarangList() { return JenisBarang.getAll(); }

    @ModelAttribute("ukuranBarangList")
    public List<UkuranBarang> ukuranBarangList() { return UkuranBarang.getAll(); }

    @ModelAttribute("kategoriTokoList")
    public List<KategoriToko> kategoriTokoList() { return KategoriToko.getAll(); }

    /** Satu query per request; count diturunkan dari list yang sama. */
    private List<Notifikasi> unreadNotifications() {
        return dataCache.get("notif.unread", notifikasiService::getUnread);
    }

    /** Notifikasi belum dibaca untuk topbar bell icon */
    @ModelAttribute("notifikasiList")
    public Object notifikasiList() {
        try { return unreadNotifications(); }
        catch (Exception e) { return java.util.Collections.emptyList(); }
    }

    @ModelAttribute("notifCount")
    public long notifCount() {
        try { return unreadNotifications().size(); }
        catch (Exception e) { return 0L; }
    }

    @ModelAttribute("currentRequestUri")
    public String currentRequestUri(HttpServletRequest request) {
        return request != null ? request.getRequestURI() : "/dashboard";
    }
}
