package io.github.akayashuu.marquetry.dom;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.MatchResult;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class Entities {
    private static final int HEXADECIMAL = 16;
    private static final Pattern WRITTEN =
            Pattern.compile("&(?:#(\\d{1,7})|#[xX]([0-9a-fA-F]{1,6})|([a-zA-Z][a-zA-Z0-9]*));");
    private static final int DECIMAL_GROUP = 1;
    private static final int HEXADECIMAL_GROUP = 2;
    private static final int NAME_GROUP = 3;
    private static final Map<String, String> NAMES = names();

    private Entities() {}

    static String read(String written) {
        return written.indexOf('&') < 0
                ? written
                : WRITTEN.matcher(written)
                        .replaceAll(found -> Matcher.quoteReplacement(character(found)));
    }

    static String write(String words) {
        return words.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    static String quoted(String words) {
        return write(words).replace("\"", "&quot;");
    }

    private static String character(MatchResult found) {
        if (found.group(NAME_GROUP) != null) {
            return NAMES.getOrDefault(found.group(NAME_GROUP), found.group());
        }
        int code =
                found.group(DECIMAL_GROUP) != null
                        ? Integer.parseInt(found.group(DECIMAL_GROUP))
                        : Integer.parseInt(found.group(HEXADECIMAL_GROUP), HEXADECIMAL);
        return code > 0 && Character.isValidCodePoint(code)
                ? Character.toString(code)
                : found.group();
    }

    private static Map<String, String> names() {
        Map<String, String> names = new HashMap<>();
        String all =
                """
                amp & lt < gt > quot " apos ' copy © reg ® trade ™ hellip … bull • middot ·
                laquo « raquo » lsaquo ‹ rsaquo › lsquo ‘ rsquo ’ ldquo “ rdquo ” sbquo ‚ bdquo „
                times × divide ÷ plusmn ± minus − deg ° micro µ para ¶ sect § euro € pound £ yen ¥
                cent ¢ larr ← uarr ↑ rarr → darr ↓ harr ↔ hearts ♥ diams ♦ spades ♠ clubs ♣ star ☆
                starf ★ check ✓ cross ✗ infin ∞ ne ≠ le ≤ ge ≥ asymp ≈ frac12 ½ frac14 ¼ frac34 ¾
                eacute é egrave è ecirc ê euml ë agrave à acirc â auml ä ccedil ç icirc î iuml ï
                ocirc ô ouml ö ugrave ù ucirc û uuml ü oelig œ aelig æ szlig ß ntilde ñ iexcl ¡
                iquest ¿ Eacute É Egrave È Ecirc Ê Agrave À Acirc Â Ccedil Ç Icirc Î Ocirc Ô
                """;
        String[] words = all.strip().split("\\s+", -1);
        for (int at = 0; at + 1 < words.length; at += 2) {
            names.put(words[at], words[at + 1]);
        }
        names.put("nbsp", "\u00a0");
        names.put("ensp", "\u2002");
        names.put("emsp", "\u2003");
        names.put("thinsp", "\u2009");
        names.put("shy", "");
        names.put("ndash", "\u2013");
        names.put("mdash", "\u2014");
        return Map.copyOf(names);
    }
}
