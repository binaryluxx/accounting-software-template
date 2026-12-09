package com.accounting.template.controller;

import org.springframework.beans.factory.annotation.Autowired;
import com.accounting.template.dto.request.JenisHargaRequest;
import com.accounting.template.exception.DuplicateResourceException;
import com.accounting.template.model.JenisHarga;
import com.accounting.template.service.JenisHargaService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/pengaturan/jenis-harga")
public class JenisHargaController {
    @Autowired
    private JenisHargaService service;

    @GetMapping
    public String index(Model model,
                        @RequestParam(defaultValue = "") String keyword,
                        @RequestParam(defaultValue = "0") int page,
                        @RequestParam(defaultValue = "10") int size) {
        Page<JenisHarga> data = service.findAll(keyword, page, size);
        model.addAttribute("data", data);
        model.addAttribute("keyword", keyword);
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", data.getTotalPages());
        model.addAttribute("activePage", "jenis-harga");
        return "jenisharga/index";
    }

    @GetMapping("/tambah")
    public String tambahForm(Model model) {
        model.addAttribute("req", new JenisHargaRequest());
        model.addAttribute("activePage", "jenis-harga");
        return "jenisharga/form";
    }

    @PostMapping("/tambah")
    public String tambahSave(@Valid @ModelAttribute("req") JenisHargaRequest req,
                             BindingResult br, Model model, RedirectAttributes ra) {
        if (br.hasErrors()) { model.addAttribute("activePage", "jenis-harga"); model.addAttribute("isEdit", false); return "jenisharga/form"; }
        try {
            service.save(req);
            ra.addFlashAttribute("successMessage", "Jenis Harga berhasil ditambahkan!");
            return "redirect:/pengaturan/jenis-harga";
        } catch (DuplicateResourceException e) {
            model.addAttribute("errorMessage", e.getMessage());
            model.addAttribute("activePage", "jenis-harga");
            model.addAttribute("isEdit", false);
            return "jenisharga/form";
        }
    }

    @GetMapping("/update/{id}")
    public String updateForm(@PathVariable String id, Model model) {
        JenisHarga d = service.findById(id);
        JenisHargaRequest req = new JenisHargaRequest();
        req.setKodeJenisHarga(d.getKodeJenisHarga());
        req.setNamaJenisHarga(d.getNamaJenisHarga());
        model.addAttribute("req", req);
        model.addAttribute("id", id);
        model.addAttribute("isEdit", true);
        model.addAttribute("activePage", "jenis-harga");
        return "jenisharga/form";
    }

    @PostMapping("/update/{id}")
    public String updateSave(@PathVariable String id,
                             @Valid @ModelAttribute("req") JenisHargaRequest req,
                             BindingResult br, Model model, RedirectAttributes ra) {
        if (br.hasErrors()) { model.addAttribute("id", id); model.addAttribute("isEdit", true); model.addAttribute("activePage", "jenis-harga"); return "jenisharga/form"; }
        try {
            service.update(id, req);
            ra.addFlashAttribute("successMessage", "Jenis Harga berhasil diupdate!");
            return "redirect:/pengaturan/jenis-harga";
        } catch (DuplicateResourceException e) {
            model.addAttribute("errorMessage", e.getMessage());
            model.addAttribute("id", id); model.addAttribute("isEdit", true);
            model.addAttribute("activePage", "jenis-harga");
            return "jenisharga/form";
        }
    }

    @PostMapping("/hapus/{id}")
    public String hapus(@PathVariable String id, RedirectAttributes ra) {
        try { service.delete(id); ra.addFlashAttribute("successMessage", "Jenis Harga berhasil dihapus!"); }
        catch (Exception e) { ra.addFlashAttribute("errorMessage", "Gagal menghapus: " + e.getMessage()); }
        return "redirect:/pengaturan/jenis-harga";
    }
}
