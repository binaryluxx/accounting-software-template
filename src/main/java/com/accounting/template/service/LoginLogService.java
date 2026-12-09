package com.accounting.template.service;

import com.accounting.template.model.LoginLog;
import com.accounting.template.model.Pengguna;
import com.accounting.template.repository.LoginLogRepository;
import com.accounting.template.repository.PenggunaRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.Optional;

@Service
public class LoginLogService {

    private static final Pattern IPV4_PATTERN = Pattern.compile("\\b((25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)(\\.)){3}(25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)\\b");

    @Autowired private LoginLogRepository repo;
    @Autowired private PenggunaRepository penggunaRepository;
    @Autowired private MongoTemplate mongoTemplate;
    @Autowired private RoleAksesService roleAksesService;

    public void logLoginSuccess(String username, HttpServletRequest request) {
        String roleCode = resolveRoleCode(username, "SUPER_ADMIN");
        catatKehadiran(username);
        save(username, resolveDisplayName(username), roleAksesService.getDisplayName(roleCode), "LOGIN_SUCCESS", request, "Login berhasil");
    }

    public void logLoginFailure(String username, HttpServletRequest request, String reason) {
        save(username, resolveDisplayName(username), "-", "LOGIN_FAILED", request, reason != null && !reason.isBlank() ? reason : "Login gagal");
    }

    public void logLogout(Authentication authentication, HttpServletRequest request) {
        String username = authentication != null ? authentication.getName() : "unknown";
        String roleCode = resolveRoleCode(username, authentication != null
            ? authentication.getAuthorities().stream().findFirst().map(a -> a.getAuthority().replace("ROLE_", "")).orElse("-")
            : "-");
        save(username, resolveDisplayName(username), roleAksesService.getDisplayName(roleCode), "LOGOUT", request, "Logout berhasil");
    }

    /** Denormalisasi waktu login & kehadiran ke dokumen pengguna. */
    private void catatKehadiran(String username) {
        if (username == null || username.isBlank()) {
            return;
        }
        penggunaRepository.findByUsername(username).ifPresent(p -> {
            java.time.LocalDateTime now = java.time.LocalDateTime.now();
            p.setLastLoginAt(now);
            p.setLastSeenAt(now);
            penggunaRepository.save(p);
        });
    }

    public Page<LoginLog> findAll(String username, String eventType, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        Query query = new Query();
        List<Criteria> criteria = new ArrayList<>();

        if (username != null && !username.isBlank()) {
            criteria.add(Criteria.where("username").regex(username.trim(), "i"));
        }
        if (eventType != null && !eventType.isBlank()) {
            criteria.add(Criteria.where("event_type").is(eventType));
        }
        if (!criteria.isEmpty()) {
            query.addCriteria(new Criteria().andOperator(criteria.toArray(new Criteria[0])));
        }

        long total = mongoTemplate.count(query, LoginLog.class);
        query.with(pageable);
        return new PageImpl<>(mongoTemplate.find(query, LoginLog.class), pageable, total);
    }

    private void save(String loginUsername, String username, String roleName, String eventType, HttpServletRequest request, String deskripsi) {
        LoginLog log = new LoginLog();
        log.setUsername(username != null && !username.isBlank() ? username : "unknown");
        log.setUsernameLogin(loginUsername != null && !loginUsername.isBlank() ? loginUsername : null);
        log.setRole(roleName != null && !roleName.isBlank() ? roleName : "-");
        log.setEventType(eventType);
        log.setIpAddress(resolveIpAddress(request));
        log.setUserAgent(request != null ? request.getHeader("User-Agent") : "-");
        log.setDeskripsi(deskripsi);
        repo.save(log);
    }

    private String resolveRoleCode(String username, String fallbackRoleCode) {
        Optional<Pengguna> pengguna = penggunaRepository.findByUsername(username);
        if (pengguna.isPresent() && pengguna.get().getRole() != null && !pengguna.get().getRole().isBlank()) {
            return pengguna.get().getRole();
        }
        return fallbackRoleCode;
    }

    private String resolveDisplayName(String username) {
        if (username == null || username.isBlank()) {
            return "unknown";
        }
        Optional<Pengguna> pengguna = penggunaRepository.findByUsername(username);
        if (pengguna.isPresent()) {
            Pengguna item = pengguna.get();
            if (item.getNamaLengkap() != null && !item.getNamaLengkap().isBlank()) {
                return item.getNamaLengkap();
            }
        }
        return username;
    }

    private String resolveIpAddress(HttpServletRequest request) {
        if (request == null) {
            return "-";
        }

        List<String> candidates = Arrays.asList(
            request.getHeader("X-Forwarded-For"),
            request.getHeader("X-Real-IP"),
            request.getRemoteAddr()
        );

        for (String candidate : candidates) {
            String ipv4 = extractIpv4(candidate);
            if (ipv4 != null) {
                return ipv4;
            }
        }

        String remoteAddr = normalizeLoopbackIpv4(request.getRemoteAddr());
        return remoteAddr != null ? remoteAddr : "-";
    }

    private String extractIpv4(String rawValue) {
        if (rawValue == null || rawValue.isBlank()) {
            return null;
        }
        Matcher matcher = IPV4_PATTERN.matcher(rawValue);
        return matcher.find() ? matcher.group() : null;
    }

    private String normalizeLoopbackIpv4(String rawValue) {
        if (rawValue == null || rawValue.isBlank()) {
            return null;
        }
        if ("0:0:0:0:0:0:0:1".equals(rawValue) || "::1".equals(rawValue)) {
            return "127.0.0.1";
        }
        return extractIpv4(rawValue);
    }
}
