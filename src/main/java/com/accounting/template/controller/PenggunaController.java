package com.accounting.template.controller;

import com.accounting.template.dto.request.PenggunaRequest;
import com.accounting.template.dto.request.ResetPasswordPenggunaRequest;
import com.accounting.template.exception.DuplicateResourceException;
import com.accounting.template.model.Pengguna;
import com.accounting.template.repository.LogAktivitasRepository;
import com.accounting.template.repository.LoginLogRepository;
import com.accounting.template.service.PenggunaService;
import com.accounting.template.service.RoleAksesService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * PERUBAHAN: validasi konfirmasiPassword.
 * Ganti controller/PenggunaController.java yang lama dengan ini.
 */
@Controller
@RequestMapping("/user")
public class PenggunaController {

    @Autowired private PenggunaService service;
    @Autowired private RoleAksesService roleAksesService;
    @Autowired private LoginLogRepository loginLogRepository;
    @Autowired private LogAktivitasRepository logAktivitasRepository;

    @GetMapping
    public String index(Model model,
                        @RequestParam(defaultValue = "") String keyword,
                        @RequestParam(defaultValue = "0") int page,
                        @RequestParam(defaultValue = "10") int size) {
        Page<Pengguna> data = service.findAll(keyword, page, size);
        model.addAttribute("data", data);
        model.addAttribute("keyword", keyword);
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", data.getTotalPages());
        model.addAttribute("activePage", "user");
        model.addAttribute("resetReq", new ResetPasswordPenggunaRequest());
        model.addAttribute("monitor", buildMonitorData(data));
        return "pengguna/index";
    }

    /** Status online + log online & log input terakhir per user di halaman ini. */
    private Map<String, Map<String, Object>> buildMonitorData(Page<Pengguna> data) {
        Map<String, Map<String, Object>> monitor = new LinkedHashMap<>();
        for (Pengguna p : data.getContent()) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("online", service.isOnline(p));
            row.put("lastSeenAt", p.getLastSeenAt());
            row.put("lastLoginAt", p.getLastLoginAt());
            row.put("lastInputAt", p.getLastInputAt());
            // Selalu isi key (null bila tidak ada log): template mengakses
            // monitor[id].lastLoginLog / lastInputLog, SpEL error bila key tidak ada.
            row.put("lastLoginLog", loginLogRepository.findTopByUsernameLoginOrderByCreatedAtDesc(p.getUsername())
                .or(() -> loginLogRepository.findTopByUsernameOrderByCreatedAtDesc(p.getNamaLengkap()))
                .orElse(null));
            row.put("lastInputLog", logAktivitasRepository.findTopByUsernameLoginOrderByCreatedAtDesc(p.getUsername())
                .or(() -> logAktivitasRepository.findTopByUsernameOrderByCreatedAtDesc(p.getNamaLengkap()))
                .orElse(null));
            monitor.put(p.getId(), row);
        }
        return monitor;
    }

    @GetMapping("/heartbeat")
    @ResponseBody
    public ResponseEntity<Void> heartbeat(Principal principal) {
        if (principal != null) {
            service.touchLastSeen(principal.getName());
        }
        return ResponseEntity.ok().build();
    }

    @GetMapping("/tambah")
    public String tambahForm(Model model) {
        model.addAttribute("req", new PenggunaRequest());
        model.addAttribute("roleList", roleAksesService.findAssignableOptions());
        model.addAttribute("isEdit", false);
        model.addAttribute("activePage", "user");
        return "pengguna/form";
    }

    @PostMapping("/tambah")
    public String tambahSave(@Valid @ModelAttribute("req") PenggunaRequest req,
                             BindingResult br, Model model, RedirectAttributes ra) {
        // Validasi konfirmasi password
        if (req.getPassword() != null && !req.getPassword().isBlank()
                && !req.getPassword().equals(req.getKonfirmasiPassword())) {
            model.addAttribute("passwordError", "Password dan konfirmasi password tidak cocok.");
            model.addAttribute("roleList", roleAksesService.findAssignableOptions(req.getRole()));
            model.addAttribute("isEdit", false);
            model.addAttribute("activePage", "user");
            return "pengguna/form";
        }
        if (br.hasErrors()) {
            model.addAttribute("roleList", roleAksesService.findAssignableOptions(req.getRole()));
            model.addAttribute("isEdit", false);
            model.addAttribute("activePage", "user");
            return "pengguna/form";
        }
        try {
            service.save(req);
            ra.addFlashAttribute("successMessage", "User berhasil ditambahkan!");
            return "redirect:/user";
        } catch (DuplicateResourceException e) {
            model.addAttribute("errorMessage", e.getMessage());
            model.addAttribute("roleList", roleAksesService.findAssignableOptions(req.getRole()));
            model.addAttribute("isEdit", false);
            model.addAttribute("activePage", "user");
            return "pengguna/form";
        }
    }

    @GetMapping("/update/{id}")
    public String updateForm(@PathVariable String id, Model model) {
        Pengguna d = service.findById(id);
        PenggunaRequest req = new PenggunaRequest();
        req.setNamaLengkap(d.getNamaLengkap());
        req.setEmail(d.getEmail());
        req.setUsername(d.getUsername());
        req.setRole(d.getRole());
        req.setStatus(d.getStatus());
        req.setNoHp(d.getNoHp());
        model.addAttribute("req", req);
        model.addAttribute("roleList", roleAksesService.findAssignableOptions(d.getRole()));
        model.addAttribute("id", id);
        model.addAttribute("isEdit", true);
        model.addAttribute("activePage", "user");
        return "pengguna/form";
    }

    @PostMapping("/update/{id}")
    public String updateSave(@PathVariable String id,
                             @Valid @ModelAttribute("req") PenggunaRequest req,
                             BindingResult br, Model model, RedirectAttributes ra) {
        if (br.hasErrors()) {
            model.addAttribute("roleList", roleAksesService.findAssignableOptions(req.getRole()));
            model.addAttribute("id", id);
            model.addAttribute("isEdit", true);
            model.addAttribute("activePage", "user");
            return "pengguna/form";
        }
        try {
            service.update(id, req);
            ra.addFlashAttribute("successMessage", "User berhasil diupdate!");
            return "redirect:/user";
        } catch (DuplicateResourceException e) {
            model.addAttribute("errorMessage", e.getMessage());
            model.addAttribute("roleList", roleAksesService.findAssignableOptions(req.getRole()));
            model.addAttribute("id", id);
            model.addAttribute("isEdit", true);
            model.addAttribute("activePage", "user");
            return "pengguna/form";
        }
    }

    @PostMapping("/reset-password/{id}")
    public String resetPassword(@PathVariable String id,
                                @Valid @ModelAttribute("resetReq") ResetPasswordPenggunaRequest req,
                                BindingResult br,
                                RedirectAttributes ra) {
        if (br.hasErrors()) {
            ra.addFlashAttribute("errorMessage", br.getAllErrors().get(0).getDefaultMessage());
            return "redirect:/user";
        }
        if (!req.getPasswordBaru().equals(req.getKonfirmasiPassword())) {
            ra.addFlashAttribute("errorMessage", "Password baru dan konfirmasi password tidak cocok.");
            return "redirect:/user";
        }
        try {
            service.resetPassword(id, req.getPasswordBaru());
            ra.addFlashAttribute("successMessage", "Password user berhasil direset.");
        } catch (Exception e) {
            ra.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/user";
    }

    @PostMapping("/hapus/{id}")
    public String hapus(@PathVariable String id, RedirectAttributes ra) {
        try { service.delete(id); ra.addFlashAttribute("successMessage", "User berhasil dihapus!"); }
        catch (Exception e) { ra.addFlashAttribute("errorMessage", "Gagal: " + e.getMessage()); }
        return "redirect:/user";
    }
}
