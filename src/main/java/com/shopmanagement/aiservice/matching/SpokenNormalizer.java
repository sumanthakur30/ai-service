package com.shopmanagement.aiservice.matching;

import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

public final class SpokenNormalizer {

    private static final Map<String, String> WORDS = Map.ofEntries(
            Map.entry("six fifty", "650"),
            Map.entry("six hundred fifty", "650"),
            Map.entry("five hundred", "500"),
            Map.entry("pcm", "paracetamol"),
            Map.entry("dolo", "dolo"),
            Map.entry("c b c", "cbc"),
            Map.entry("complete blood count", "cbc"),
            Map.entry("blood count", "cbc"),
            Map.entry("bukhar", "fever"),
            Map.entry("teen din", "3 days"),
            Map.entry("do baar", "twice daily"),
            Map.entry("khane ke baad", "after food"));

    private static final Pattern SPACES = Pattern.compile("\\s+");

    private SpokenNormalizer() {}

    public static String normalize(String raw) {
        if (raw == null) {
            return "";
        }
        String t = raw.toLowerCase(Locale.ROOT).replace('-', ' ');
        t = SPACES.matcher(t).replaceAll(" ").trim();
        for (Map.Entry<String, String> e : WORDS.entrySet()) {
            t = t.replace(e.getKey(), e.getValue());
        }
        return SPACES.matcher(t).replaceAll(" ").trim();
    }
}
