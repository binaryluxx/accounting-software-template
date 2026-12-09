package com.accounting.template.service;

import com.accounting.template.dto.request.GantiPasswordRequest;
import com.accounting.template.model.Pengguna;
import com.accounting.template.repository.PenggunaRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.ui.Model;

@Service
public class ProfilService {

    @Autowired private PenggunaRepository penggunaRepository;
    @Autowired private RoleAksesService roleAksesService;

    public void populateModel(Authentication auth, Model model) {
        String username = auth.getName();
        model.addAttribute("username", username);
        model.addAttribute("activePage", "profil");
        model.addAttribute("req", new GantiPasswordRequest());

        penggunaRepository.findByUsername(username).ifPresentOrElse(
            p -> populateRegisteredUser(model, p),
            () -> populateFallbackUser(auth, model, username)
        );
    }

    private void populateRegisteredUser(Model model, Pengguna pengguna) {
        model.addAttribute("namaLengkap", pengguna.getNamaLengkap());
        model.addAttribute("role", roleAksesService.getDisplayName(pengguna.getRole()));
        model.addAttribute("status", pengguna.getStatus());
    }

    private void populateFallbackUser(Authentication auth, Model model, String username) {
        model.addAttribute("namaLengkap", username);
        String springRole = auth.getAuthorities().stream()
            .map(a -> a.getAuthority().replace("ROLE_", ""))
            .findFirst().orElse("SUPER_ADMIN");
        model.addAttribute("role", roleAksesService.getDisplayName(springRole));
        model.addAttribute("status", "AKTIF");
    }
}
