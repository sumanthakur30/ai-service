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
public class ProductCatalogClient {

    private static final Logger log = LoggerFactory.getLogger(ProductCatalogClient.class);
    private final WebClient webClient;

    public ProductCatalogClient(
            WebClient.Builder builder,
            @Value("${services.product.base-url:http://127.0.0.1:8081}") String base) {
        this.webClient = builder.clone().baseUrl(base).build();
    }

    public List<CatalogItem> searchMedicines(String q, int limit) {
        try {
            List<Map<String, Object>> rows = webClient.get()
                    .uri(uri -> uri.path("/products/medicine-search")
                            .queryParam("q", q)
                            .queryParam("limit", limit)
                            .build())
                    .headers(h -> h.addAll(DownstreamHeaders.fromContext()))
                    .retrieve()
                    .bodyToMono(new ParameterizedTypeReference<List<Map<String, Object>>>() {})
                    .block(Duration.ofSeconds(8));
            return mapItems(rows);
        } catch (Exception ex) {
            log.warn("Medicine catalog search failed");
            return List.of();
        }
    }

    private static List<CatalogItem> mapItems(List<Map<String, Object>> rows) {
        if (rows == null) {
            return List.of();
        }
        List<CatalogItem> out = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            Long id = asLong(row.get("id") != null ? row.get("id") : row.get("productId"));
            String name = str(row.get("name") != null ? row.get("name") : row.get("medicineName"));
            List<String> aliases = new ArrayList<>();
            Object alias = row.get("genericName");
            if (alias != null) {
                aliases.add(alias.toString());
            }
            out.add(new CatalogItem(id, null, name, aliases));
        }
        return out;
    }

    private static Long asLong(Object o) {
        if (o instanceof Number n) {
            return n.longValue();
        }
        try {
            return o == null ? null : Long.valueOf(o.toString());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static String str(Object o) {
        return o == null ? "" : o.toString();
    }
}
