package com.accounting.template.controller;

import com.accounting.template.dto.request.MitraRequest;
import com.accounting.template.exception.DuplicateResourceException;
import com.accounting.template.model.Mitra;
import com.accounting.template.service.MitraService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/mitra")
public class MitraController {

    @Autowired private MitraService service;

    @GetMapping
    public String index(Model model,
                        @RequestParam(defaultValue = "") String keyword,
                        @RequestParam(defaultValue = "0") int page,
                        @RequestParam(defaultValue = "10") int size) {
        Page<Mitra> data = service.findAll(keyword, page, size);
        model.addAttribute("data", data);
        model.addAttribute("keyword", keyword);
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", data.getTotalPages());
        model.addAttribute("activePage", "mitra");
        return "mitra/index";
    }

    @GetMapping("/tambah")
    public String tambahForm(Model model) {
        model.addAttribute("req", new MitraRequest());
        model.addAttribute("isEdit", false);
        model.addAttribute("activePage", "mitra");
        return "mitra/form";
    }

    @PostMapping("/tambah")
    public String tambahSave(@Valid @ModelAttribute("req") MitraRequest req,
                             BindingResult br, Model model, RedirectAttributes ra) {
        if (br.hasErrors()) {
            model.addAttribute("isEdit", false);
            model.addAttribute("activePage", "mitra");
            return "mitra/form";
        }
        try {
            service.save(req);
            ra.addFlashAttribute("successMessage", "Mitra berhasil ditambahkan!");
            return "redirect:/mitra";
        } catch (DuplicateResourceException e) {
            model.addAttribute("errorMessage", e.getMessage());
            model.addAttribute("isEdit", false);
            model.addAttribute("activePage", "mitra");
            return "mitra/form";
        }
    }

    @GetMapping("/update/{id}")
    public String updateForm(@PathVariable String id, Model model) {
        Mitra m = service.findById(id);
        MitraRequest req = new MitraRequest();
        req.setNamaToko(m.getNamaToko());
        req.setKategoriToko(m.getKategoriToko());
        req.setGolongan(m.getGolongan());
        req.setContactPerson(m.getContactPerson());
        req.setAlamat(m.getAlamat());
        req.setTelepon(m.getTelepon());
        req.setLinkMaps(m.getLinkMaps());
        model.addAttribute("req", req);
        model.addAttribute("mitra", m);
        model.addAttribute("id", id);
        model.addAttribute("isEdit", true);
        model.addAttribute("activePage", "mitra");
        return "mitra/form";
    }

    @PostMapping("/update/{id}")
    public String updateSave(@PathVariable String id,
                             @Valid @ModelAttribute("req") MitraRequest req,
                             BindingResult br, Model model, RedirectAttributes ra) {
        if (br.hasErrors()) {
            Mitra m = service.findById(id);
            model.addAttribute("mitra", m);
            model.addAttribute("id", id);
            model.addAttribute("isEdit", true);
            model.addAttribute("activePage", "mitra");
            return "mitra/form";
        }
        try {
            service.update(id, req);
            ra.addFlashAttribute("successMessage", "Mitra berhasil diupdate!");
            return "redirect:/mitra";
        } catch (DuplicateResourceException e) {
            Mitra m = service.findById(id);
            model.addAttribute("errorMessage", e.getMessage());
            model.addAttribute("mitra", m);
            model.addAttribute("id", id);
            model.addAttribute("isEdit", true);
            model.addAttribute("activePage", "mitra");
            return "mitra/form";
        }
    }

    @PostMapping("/hapus/{id}")
    public String hapus(@PathVariable String id, RedirectAttributes ra) {
        try { service.delete(id); ra.addFlashAttribute("successMessage", "Mitra berhasil dihapus."); }
        catch (Exception e) { ra.addFlashAttribute("errorMessage", "Gagal: " + e.getMessage()); }
        return "redirect:/mitra";
    }
}
