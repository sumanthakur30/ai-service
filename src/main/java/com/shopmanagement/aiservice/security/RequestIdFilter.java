package com.shopmanagement.aiservice.security;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class RequestIdFilter extends OncePerRequestFilter {

    public static final String TENANT_ID_HEADER = "X-Tenant-Id";
    public static final String SHOP_ID_HEADER = "X-Shop-Id";
    public static final String AUTH_ROLE_HEADER = "X-Auth-Role";
    public static final String AUTH_USER_HEADER = "X-Auth-User";
    public static final String AUTH_PERMISSIONS_HEADER = "X-Auth-Permissions";

    private static final ThreadLocal<Long> tenantId = new ThreadLocal<>();
    private static final ThreadLocal<String> shopId = new ThreadLocal<>();
    private static final ThreadLocal<String> role = new ThreadLocal<>();
    private static final ThreadLocal<String> username = new ThreadLocal<>();
    private static final ThreadLocal<List<String>> permissions = new ThreadLocal<>();
    private static final ThreadLocal<String> authorization = new ThreadLocal<>();

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String requestId = request.getHeader("X-Request-Id");
        if (requestId == null || requestId.isBlank()) {
            requestId = UUID.randomUUID().toString();
        }
        MDC.put("requestId", requestId);
        response.setHeader("X-Request-Id", requestId);
        try {
            String path = request.getRequestURI() != null ? request.getRequestURI() : "";
            boolean skipTenant = "OPTIONS".equalsIgnoreCase(request.getMethod())
                    || path.startsWith("/actuator")
                    || path.endsWith("/ai/health")
                    || path.endsWith("/health");
            if (!skipTenant) {
                String tid = request.getHeader(TENANT_ID_HEADER);
                String sid = request.getHeader(SHOP_ID_HEADER);
                if (tid == null || tid.isBlank() || sid == null || sid.isBlank()) {
                    response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                    response.setContentType("application/json");
                    response.getWriter().write("{\"error\":\"AI_PERMISSION_DENIED\",\"message\":\"Tenant context required\"}");
                    return;
                }
                try {
                    tenantId.set(Long.valueOf(tid));
                } catch (NumberFormatException ex) {
                    response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                    response.setContentType("application/json");
                    response.getWriter().write("{\"error\":\"AI_PERMISSION_DENIED\",\"message\":\"Invalid X-Tenant-Id\"}");
                    return;
                }
                shopId.set(sid.trim());
                role.set(blankToNull(request.getHeader(AUTH_ROLE_HEADER)));
                username.set(blankToNull(request.getHeader(AUTH_USER_HEADER)));
                permissions.set(parsePerms(request.getHeader(AUTH_PERMISSIONS_HEADER)));
                authorization.set(blankToNull(request.getHeader("Authorization")));
            }
            chain.doFilter(request, response);
        } finally {
            MDC.remove("requestId");
            tenantId.remove();
            shopId.remove();
            role.remove();
            username.remove();
            permissions.remove();
            authorization.remove();
        }
    }

    public static Long requireTenantId() {
        Long id = tenantId.get();
        if (id == null) {
            throw new IllegalStateException("Missing tenant context");
        }
        return id;
    }

    public static String requireShopId() {
        String id = shopId.get();
        if (id == null || id.isBlank()) {
            throw new IllegalStateException("Missing shop context");
        }
        return id;
    }

    public static String getShopId() { return shopId.get(); }
    public static String getRole() { return role.get(); }
    public static String getUsername() { return username.get(); }
    public static List<String> getPermissions() {
        return permissions.get() == null ? List.of() : permissions.get();
    }
    public static String getAuthorization() { return authorization.get(); }

    public static boolean isPrivileged() {
        String r = role.get();
        if (r == null) {
            return false;
        }
        String n = r.toUpperCase(Locale.ROOT);
        return n.contains("OWNER") || n.contains("SUPER_ADMIN") || n.contains("ADMIN");
    }

    private static String blankToNull(String v) {
        return v == null || v.isBlank() ? null : v.trim();
    }

    private static List<String> parsePerms(String raw) {
        if (raw == null || raw.isBlank()) {
            return List.of();
        }
        return Arrays.stream(raw.split("[, ]+")).map(String::trim).filter(s -> !s.isEmpty()).toList();
    }
}
