package com.shopmanagement.aiservice.client;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import com.shopmanagement.aiservice.matching.CatalogMatcher.CatalogItem;

@Component
public class LabCatalogClient {

    private static final Logger log = LoggerFactory.getLogger(LabCatalogClient.class);
    private final WebClient webClient;

    public LabCatalogClient(
            WebClient.Builder builder,
            @Value("${services.order.base-url:http://127.0.0.1:8083}") String base) {
        this.webClient = builder.clone().baseUrl(base).build();
    }

    public List<CatalogItem> searchTests(String q, int limit) {
        try {
            List<Map<String, Object>> rows = webClient.get()
                    .uri(uri -> uri.path("/sales-admin/lab-catalog/search")
                            .queryParam("q", q)
                            .build())
                    .headers(h -> h.addAll(DownstreamHeaders.fromContext()))
                    .retrieve()
                    .bodyToMono(new ParameterizedTypeReference<List<Map<String, Object>>>() {})
                    .block(Duration.ofSeconds(8));
            return mapItems(rows, limit);
        } catch (Exception ex) {
            log.warn("Lab catalog search failed");
            return List.of();
        }
    }

    private static List<CatalogItem> mapItems(List<Map<String, Object>> rows, int limit) {
        if (rows == null) {
            return List.of();
        }
        List<CatalogItem> out = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            String code = str(row.get("testCode") != null ? row.get("testCode") : row.get("code"));
            String name = str(row.get("name") != null ? row.get("name") : row.get("shortName"));
            List<String> aliases = new ArrayList<>();
            Object al = row.get("aliases");
            if (al instanceof List<?> list) {
                for (Object a : list) {
                    if (a != null) {
                        aliases.add(a.toString());
                    }
                }
            }
            if (row.get("shortName") != null) {
                aliases.add(row.get("shortName").toString());
            }
            out.add(new CatalogItem(null, code, name, aliases));
            if (out.size() >= limit) {
                break;
            }
        }
        return out;
    }

    private static String str(Object o) {
        return o == null ? "" : o.toString();
    }
}
