package com.accounting.template.controller;

import com.accounting.template.service.NotifikasiService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/notifikasi")
public class NotifikasiController {

    @Autowired private NotifikasiService service;

    @PostMapping("/baca/{id}")
    public String markRead(@PathVariable String id,
                           @RequestParam(defaultValue = "/dashboard") String redirect,
                           RedirectAttributes ra) {
        service.markAsRead(id);
        return "redirect:" + redirect;
    }

    @PostMapping("/baca-semua")
    public String markAllRead(@RequestParam(defaultValue = "/dashboard") String redirect) {
        service.markAllAsRead();
        return "redirect:" + redirect;
    }
}
