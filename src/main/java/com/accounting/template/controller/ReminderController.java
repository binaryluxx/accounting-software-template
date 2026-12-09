package com.accounting.template.controller;

import com.accounting.template.dto.request.ReminderRequest;
import com.accounting.template.model.Reminder;
import com.accounting.template.service.ReminderService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/reminder")
public class ReminderController {

    @Autowired private ReminderService reminderService;

    @GetMapping
    public String index(Model model,
                        @RequestParam(defaultValue = "") String keyword,
                        @RequestParam(defaultValue = "0") int page,
                        @RequestParam(defaultValue = "10") int size) {
        model.addAttribute("rows", reminderService.getWeeklyReminderRows(keyword));
        model.addAttribute("keyword", keyword);
        model.addAttribute("activePage", "reminder");
        return "reminder/index";
    }

    @GetMapping("/tambah")
    public String tambahForm(Model model,
                             @RequestParam(required = false) String hari) {
        ReminderRequest req = new ReminderRequest();
        req.setHari(hari);
        model.addAttribute("req", req);
        model.addAttribute("hariOptions", reminderService.getHariOptions());
        model.addAttribute("mitraList", reminderService.getAllMitra());
        model.addAttribute("isEdit", false);
        model.addAttribute("activePage", "reminder");
        return "reminder/form";
    }

    @PostMapping("/tambah")
    public String tambahSave(@Valid @ModelAttribute("req") ReminderRequest req,
                             BindingResult br,
                             Model model,
                             RedirectAttributes ra) {
        if (br.hasErrors()) {
            model.addAttribute("hariOptions", reminderService.getHariOptions());
            model.addAttribute("mitraList", reminderService.getAllMitra());
            model.addAttribute("isEdit", false);
            model.addAttribute("activePage", "reminder");
            return "reminder/form";
        }
        try {
            reminderService.save(req);
            ra.addFlashAttribute("successMessage", "Reminder berhasil ditambahkan.");
            return "redirect:/reminder";
        } catch (Exception e) {
            model.addAttribute("errorMessage", e.getMessage());
            model.addAttribute("hariOptions", reminderService.getHariOptions());
            model.addAttribute("mitraList", reminderService.getAllMitra());
            model.addAttribute("isEdit", false);
            model.addAttribute("activePage", "reminder");
            return "reminder/form";
        }
    }

    @GetMapping("/update/{id}")
    public String updateForm(@PathVariable String id, Model model) {
        Reminder reminder = reminderService.findById(id);
        ReminderRequest req = new ReminderRequest();
        req.setHari(reminder.getHari());
        req.setMitraIds(reminder.getMitraIds());
        model.addAttribute("req", req);
        model.addAttribute("id", id);
        model.addAttribute("reminder", reminder);
        model.addAttribute("hariOptions", reminderService.getHariOptions());
        model.addAttribute("mitraList", reminderService.getAllMitra());
        model.addAttribute("isEdit", true);
        model.addAttribute("activePage", "reminder");
        return "reminder/form";
    }

    @PostMapping("/update/{id}")
    public String updateSave(@PathVariable String id,
                             @Valid @ModelAttribute("req") ReminderRequest req,
                             BindingResult br,
                             Model model,
                             RedirectAttributes ra) {
        if (br.hasErrors()) {
            model.addAttribute("id", id);
            model.addAttribute("reminder", reminderService.findById(id));
            model.addAttribute("hariOptions", reminderService.getHariOptions());
            model.addAttribute("mitraList", reminderService.getAllMitra());
            model.addAttribute("isEdit", true);
            model.addAttribute("activePage", "reminder");
            return "reminder/form";
        }
        try {
            reminderService.update(id, req);
            ra.addFlashAttribute("successMessage", "Reminder berhasil diupdate.");
            return "redirect:/reminder";
        } catch (Exception e) {
            model.addAttribute("errorMessage", e.getMessage());
            model.addAttribute("id", id);
            model.addAttribute("reminder", reminderService.findById(id));
            model.addAttribute("hariOptions", reminderService.getHariOptions());
            model.addAttribute("mitraList", reminderService.getAllMitra());
            model.addAttribute("isEdit", true);
            model.addAttribute("activePage", "reminder");
            return "reminder/form";
        }
    }

    @PostMapping("/hapus/{id}")
    public String hapus(@PathVariable String id, RedirectAttributes ra) {
        try {
            reminderService.delete(id);
            ra.addFlashAttribute("successMessage", "Reminder berhasil dihapus.");
        } catch (Exception e) {
            ra.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/reminder";
    }

    @PostMapping("/toggle-hubungi")
    public String toggleHubungi(@RequestParam String mitraId,
                                @RequestParam(defaultValue = "false") boolean checked,
                                RedirectAttributes ra) {
        try {
            reminderService.toggleTodayContact(mitraId, checked);
            ra.addFlashAttribute("successMessage", checked ? "Mitra ditandai sudah dihubungi." : "Tanda hubungi mitra dibatalkan.");
        } catch (Exception e) {
            ra.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/dashboard";
    }
}
