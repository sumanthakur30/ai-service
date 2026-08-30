package com.shopmanagement.aiservice.matching;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import com.shopmanagement.aiservice.dto.PrescriptionDraftDtos.CatalogMatch;

public final class CatalogMatcher {

    private CatalogMatcher() {}

    public record CatalogItem(Long id, String code, String name, List<String> aliases) {}

    public static List<CatalogMatch> rank(String spoken, List<CatalogItem> catalog, double threshold, int limit) {
        String q = SpokenNormalizer.normalize(spoken);
        if (q.isBlank() || catalog == null) {
            return List.of();
        }
        List<CatalogMatch> scored = new ArrayList<>();
        for (CatalogItem item : catalog) {
            double best = score(q, item.name());
            if (item.aliases() != null) {
                for (String a : item.aliases()) {
                    best = Math.max(best, score(q, a));
                }
            }
            if (best <= 0) {
                continue;
            }
            CatalogMatch m = new CatalogMatch();
            m.productId = item.id();
            m.testCode = item.code();
            m.name = item.name();
            m.confidence = round(best);
            scored.add(m);
        }
        scored.sort(Comparator.comparingDouble((CatalogMatch m) -> m.confidence).reversed());
        if (scored.size() > limit) {
            return new ArrayList<>(scored.subList(0, limit));
        }
        return scored;
    }

    public static String status(List<CatalogMatch> matches, double threshold) {
        if (matches == null || matches.isEmpty()) {
            return "not_found";
        }
        if (matches.get(0).confidence >= 0.92) {
            return "exact";
        }
        if (matches.get(0).confidence >= threshold) {
            return "probable";
        }
        return "not_found";
    }

    static double score(String query, String candidate) {
        if (candidate == null) {
            return 0;
        }
        String c = SpokenNormalizer.normalize(candidate);
        if (c.isBlank()) {
            return 0;
        }
        if (c.equals(query)) {
            return 1.0;
        }
        if (c.contains(query) || query.contains(c)) {
            return 0.93;
        }
        String[] qw = query.split(" ");
        String[] cw = c.split(" ");
        int hit = 0;
        for (String w : qw) {
            if (w.length() < 2) {
                continue;
            }
            for (String x : cw) {
                if (x.equals(w) || x.startsWith(w) || w.startsWith(x)) {
                    hit++;
                    break;
                }
            }
        }
        if (hit == 0) {
            return tokenOverlap(query, c);
        }
        return Math.min(0.97, 0.55 + (0.4 * hit / Math.max(qw.length, 1)));
    }

    private static double tokenOverlap(String a, String b) {
        if (a.length() < 3 || b.length() < 3) {
            return 0;
        }
        int n = Math.min(a.length(), b.length());
        int same = 0;
        for (int i = 0; i < n; i++) {
            if (a.charAt(i) == b.charAt(i)) {
                same++;
            }
        }
        double r = (double) same / Math.max(a.length(), b.length());
        return r > 0.5 ? r * 0.7 : 0;
    }

    private static double round(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    public static String digitsHint(String spoken) {
        String n = SpokenNormalizer.normalize(spoken);
        return n.toLowerCase(Locale.ROOT);
    }
}
