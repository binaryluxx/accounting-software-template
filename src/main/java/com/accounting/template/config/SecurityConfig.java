package com.accounting.template.config;

import org.springframework.beans.factory.annotation.Autowired;
import com.accounting.template.model.Pengguna;
import com.accounting.template.repository.PenggunaRepository;
import com.accounting.template.service.LoginLogService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

import java.util.Optional;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Autowired
    private PenggunaRepository penggunaRepository;
    @Autowired
    private LoginLogService loginLogService;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(a -> a
                .requestMatchers("/css/**", "/js/**", "/images/**", "/favicon.ico", "/favicon.svg").permitAll()
                .requestMatchers("/login", "/error", "/akses-ditolak").permitAll()
                .anyRequest().authenticated())
            .formLogin(f -> f
                .loginPage("/login")
                .successHandler((request, response, authentication) -> {
                    loginLogService.logLoginSuccess(authentication.getName(), request);
                    response.sendRedirect("/dashboard");
                })
                .failureHandler((request, response, exception) -> {
                    loginLogService.logLoginFailure(request.getParameter("username"), request, exception.getMessage());
                    response.sendRedirect("/login?error=true");
                })
                .permitAll())
            .logout(l -> l
                .logoutUrl("/logout")
                .logoutSuccessHandler((request, response, authentication) -> {
                    loginLogService.logLogout(authentication, request);
                    response.sendRedirect("/login?logout=true");
                })
                .invalidateHttpSession(true)
                .deleteCookies("JSESSIONID")
                .permitAll());
        return http.build();
    }

    @Bean
    public UserDetailsService userDetailsService() {
        return username -> {
            Optional<Pengguna> dbUser = penggunaRepository.findByUsername(username);
            if (dbUser.isPresent()) {
                Pengguna p = dbUser.get();
                if ("NONAKTIF".equals(p.getStatus())) {
                    throw new DisabledException("Akun tidak aktif");
                }
                return User.builder()
                    .username(p.getUsername())
                    .password(p.getPassword())
                    .roles(p.getRole() != null ? p.getRole() : "ADMIN")
                    .build();
            }
            throw new UsernameNotFoundException("User tidak ditemukan: " + username);
        };
    }

    @Bean
    public PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }
}
