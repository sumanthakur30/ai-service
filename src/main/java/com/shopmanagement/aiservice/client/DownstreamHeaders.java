package com.shopmanagement.aiservice.client;

import org.springframework.http.HttpHeaders;

import com.shopmanagement.aiservice.security.RequestIdFilter;

public final class DownstreamHeaders {

    private DownstreamHeaders() {}

    public static HttpHeaders fromContext() {
        HttpHeaders h = new HttpHeaders();
        Long tenant = RequestIdFilter.requireTenantId();
        h.add(RequestIdFilter.TENANT_ID_HEADER, String.valueOf(tenant));
        h.add(RequestIdFilter.SHOP_ID_HEADER, RequestIdFilter.requireShopId());
        if (RequestIdFilter.getRole() != null) {
            h.add(RequestIdFilter.AUTH_ROLE_HEADER, RequestIdFilter.getRole());
        }
        if (RequestIdFilter.getUsername() != null) {
            h.add(RequestIdFilter.AUTH_USER_HEADER, RequestIdFilter.getUsername());
        }
        if (RequestIdFilter.getAuthorization() != null) {
            h.add(HttpHeaders.AUTHORIZATION, RequestIdFilter.getAuthorization());
        }
        return h;
    }
}
