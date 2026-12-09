package com.accounting.template.controller;

import org.springframework.beans.factory.annotation.Autowired;
import com.accounting.template.dto.request.GantiPasswordRequest;
import com.accounting.template.model.Pengguna;
import com.accounting.template.repository.PenggunaRepository;
import com.accounting.template.service.ProfilService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Optional;

@Controller
@RequestMapping("/profil")
public class ProfilController {

    @Autowired
    private PenggunaRepository penggunaRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private ProfilService profilService;

    @GetMapping
    public String profil(Authentication auth, Model model) {
        profilService.populateModel(auth, model);
        return "profil/index";
    }

    @PostMapping("/ganti-password")
    public String gantiPassword(Authentication auth,
                                @Valid @ModelAttribute("req") GantiPasswordRequest req,
                                BindingResult br,
                                Model model,
                                RedirectAttributes ra) {
        String username = auth.getName();

        if (br.hasErrors()) {
            profilService.populateModel(auth, model);
            return "profil/index";
        }

        if (!req.getPasswordBaru().equals(req.getKonfirmasiPassword())) {
            model.addAttribute("errorPassword", "Password baru dan konfirmasi tidak cocok.");
            profilService.populateModel(auth, model);
            return "profil/index";
        }

        Optional<Pengguna> opt = penggunaRepository.findByUsername(username);
        if (opt.isEmpty()) {
            model.addAttribute("errorPassword", "Akun ini menggunakan password bawaan sistem dan tidak bisa diubah dari sini.");
            profilService.populateModel(auth, model);
            return "profil/index";
        }

        Pengguna pengguna = opt.get();
        if (!passwordEncoder.matches(req.getPasswordLama(), pengguna.getPassword())) {
            model.addAttribute("errorPassword", "Password lama tidak sesuai.");
            profilService.populateModel(auth, model);
            return "profil/index";
        }

        pengguna.setPassword(passwordEncoder.encode(req.getPasswordBaru()));
        penggunaRepository.save(pengguna);

        ra.addFlashAttribute("successMessage", "Password berhasil diubah. Silakan login ulang.");
        return "redirect:/profil";
    }
}
