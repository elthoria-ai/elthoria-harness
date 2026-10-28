package ai.elthoria.worldsim.engine.lore;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/** Conservative deterministic matcher for lore names, ids, titles, and short aliases. */
public final class LoreNameMatcher {

    private static final Set<String> GENERIC_TOKENS = Set.of(
            "the", "of", "and", "a", "an",
            "house", "duke", "duchess", "lord", "lady", "sir", "dame",
            "queen", "king", "prince", "princess", "archmage", "high", "priest", "priestess",
            "duchy", "kingdom", "empire", "province", "march", "region",
            "temple", "cult", "order", "guild", "clan", "court", "church", "academy", "legion", "company",
            "city", "town", "village", "keep", "fortress", "port", "ward", "enclave",
            "god", "goddess", "deity", "artifact", "relic", "crown", "blade", "sword");

    public static boolean matches(String requiredName, String actualName, String actualId) {
        String required = compact(requiredName);
        if (required.isBlank()) {
            return false;
        }
        if (required.equals(compact(actualName)) || required.equals(compact(actualId))) {
            return true;
        }
        Set<String> requiredTokens = distinctiveTokens(requiredName);
        if (requiredTokens.isEmpty()) {
            return false;
        }
        return tokenMatch(requiredTokens, distinctiveTokens(actualName))
                || tokenMatch(requiredTokens, distinctiveTokens(idToLabel(actualId)));
    }

    public static String compact(String value) {
        return value == null ? "" : value.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "")
                .trim();
    }

    private static boolean tokenMatch(Set<String> requiredTokens, Set<String> actualTokens) {
        if (actualTokens.isEmpty()) {
            return false;
        }
        return actualTokens.containsAll(requiredTokens) || requiredTokens.containsAll(actualTokens);
    }

    private static Set<String> distinctiveTokens(String value) {
        if (value == null || value.isBlank()) {
            return Set.of();
        }
        Set<String> tokens = Arrays.stream(value.toLowerCase(Locale.ROOT)
                        .replaceAll("[^a-z0-9]+", " ")
                        .trim()
                        .split("\\s+"))
                .filter(token -> token.length() >= 3)
                .filter(token -> !GENERIC_TOKENS.contains(token))
                .collect(Collectors.toCollection(LinkedHashSet::new));
        if (!tokens.isEmpty()) {
            return tokens;
        }
        return Arrays.stream(value.toLowerCase(Locale.ROOT)
                        .replaceAll("[^a-z0-9]+", " ")
                        .trim()
                        .split("\\s+"))
                .filter(token -> token.length() >= 4)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private static String idToLabel(String id) {
        if (id == null) {
            return "";
        }
        int dot = id.indexOf('.');
        String tail = dot >= 0 && dot + 1 < id.length() ? id.substring(dot + 1) : id;
        return tail.replace('_', ' ');
    }

    private LoreNameMatcher() {
    }
}
