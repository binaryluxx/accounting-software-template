package com.accounting.template.config;

import com.accounting.template.model.Pengguna;
import com.accounting.template.repository.PenggunaRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Membuat akun SUPER_ADMIN pertama saat database masih kosong.
 * Setelah itu, akun dikelola sepenuhnya dari menu User di aplikasi.
 * Kredensial awal bisa diatur lewat APP_ADMIN_USERNAME / APP_ADMIN_PASSWORD.
 */
@Component
public class DataInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final PenggunaRepository penggunaRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.admin.username:admin}")
    private String adminUsername;

    @Value("${app.admin.password:admin123}")
    private String adminPassword;

    public DataInitializer(PenggunaRepository penggunaRepository, PasswordEncoder passwordEncoder) {
        this.penggunaRepository = penggunaRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (penggunaRepository.count() > 0) {
            return;
        }

        Pengguna admin = new Pengguna();
        admin.setNamaLengkap("Super Admin");
        admin.setUsername(adminUsername);
        admin.setPassword(passwordEncoder.encode(adminPassword));
        admin.setRole("SUPER_ADMIN");
        admin.setStatus("AKTIF");
        penggunaRepository.save(admin);

        log.warn("Akun admin pertama dibuat (username: {}). Segera ganti password default!", adminUsername);
    }
}
