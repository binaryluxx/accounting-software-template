package com.accounting.template.controller;

import com.accounting.template.dto.request.RoleAksesRequest;
import com.accounting.template.exception.DuplicateResourceException;
import com.accounting.template.model.RoleAkses;
import com.accounting.template.service.RoleAksesService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/pengaturan/role")
public class RoleAksesController {

    @Autowired private RoleAksesService service;

    @GetMapping
    public String index(Model model,
                        @RequestParam(defaultValue = "") String keyword,
                        @RequestParam(defaultValue = "0") int page,
                        @RequestParam(defaultValue = "10") int size) {
        Page<RoleAkses> data = service.findAll(keyword, page, size);
        model.addAttribute("data", data);
        model.addAttribute("keyword", keyword);
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", data.getTotalPages());
        model.addAttribute("activePage", "role");
        return "role/index";
    }

    @GetMapping("/tambah")
    public String tambahForm(Model model) {
        model.addAttribute("req", new RoleAksesRequest());
        model.addAttribute("permissionGroups", service.getPermissionGroups());
        model.addAttribute("isEdit", false);
        model.addAttribute("activePage", "role");
        return "role/form";
    }

    @PostMapping("/tambah")
    public String tambahSave(@Valid @ModelAttribute("req") RoleAksesRequest req,
                             BindingResult br,
                             Model model,
                             RedirectAttributes ra) {
        if (br.hasErrors()) {
            model.addAttribute("permissionGroups", service.getPermissionGroups());
            model.addAttribute("isEdit", false);
            model.addAttribute("activePage", "role");
            return "role/form";
        }
        try {
            service.save(req);
            ra.addFlashAttribute("successMessage", "Role berhasil ditambahkan!");
            return "redirect:/pengaturan/role";
        } catch (DuplicateResourceException | IllegalStateException e) {
            model.addAttribute("errorMessage", e.getMessage());
            model.addAttribute("permissionGroups", service.getPermissionGroups());
            model.addAttribute("isEdit", false);
            model.addAttribute("activePage", "role");
            return "role/form";
        }
    }

    @GetMapping("/update/{id}")
    public String updateForm(@PathVariable String id, Model model) {
        RoleAkses role = service.findById(id);
        RoleAksesRequest req = new RoleAksesRequest();
        req.setKodeRole(role.getKodeRole());
        req.setNamaRole(role.getNamaRole());
        req.setDeskripsi(role.getDeskripsi());
        req.setPermissions(role.getPermissions());
        model.addAttribute("req", req);
        model.addAttribute("permissionGroups", service.getPermissionGroups());
        model.addAttribute("role", role);
        model.addAttribute("id", id);
        model.addAttribute("isEdit", true);
        model.addAttribute("activePage", "role");
        return "role/form";
    }

    @PostMapping("/update/{id}")
    public String updateSave(@PathVariable String id,
                             @Valid @ModelAttribute("req") RoleAksesRequest req,
                             BindingResult br,
                             Model model,
                             RedirectAttributes ra) {
        if (br.hasErrors()) {
            model.addAttribute("role", service.findById(id));
            model.addAttribute("permissionGroups", service.getPermissionGroups());
            model.addAttribute("id", id);
            model.addAttribute("isEdit", true);
            model.addAttribute("activePage", "role");
            return "role/form";
        }
        try {
            service.update(id, req);
            ra.addFlashAttribute("successMessage", "Role berhasil diperbarui!");
            return "redirect:/pengaturan/role";
        } catch (DuplicateResourceException | IllegalStateException e) {
            model.addAttribute("errorMessage", e.getMessage());
            model.addAttribute("role", service.findById(id));
            model.addAttribute("permissionGroups", service.getPermissionGroups());
            model.addAttribute("id", id);
            model.addAttribute("isEdit", true);
            model.addAttribute("activePage", "role");
            return "role/form";
        }
    }

    @PostMapping("/hapus/{id}")
    public String hapus(@PathVariable String id, RedirectAttributes ra) {
        try {
            service.delete(id);
            ra.addFlashAttribute("successMessage", "Role berhasil dihapus!");
        } catch (Exception e) {
            ra.addFlashAttribute("errorMessage", "Gagal: " + e.getMessage());
        }
        return "redirect:/pengaturan/role";
    }
}
