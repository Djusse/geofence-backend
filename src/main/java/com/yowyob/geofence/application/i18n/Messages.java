package com.yowyob.geofence.application.i18n;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Traduit à la sortie les textes produits par le backend (erreurs, alertes, plans par défaut).
 * Le code garde ses messages d'origine, en français ou en anglais ; le catalogue
 * {@code i18n/messages.tsv} donne les deux versions, avec {@code {0}}, {@code {1}}... pour les
 * parties variables. Un texte absent du catalogue, saisi par un utilisateur par exemple, est
 * rendu tel quel.
 *
 * @author Yowyob Geofence Team
 * @since 2026-12-26
 */
public final class Messages {

    public enum Lang { FR, EN }

    private static final Pattern PLACEHOLDER = Pattern.compile("\\{(\\d+)}");
    private static final Catalogue TO_ENGLISH;
    private static final Catalogue TO_FRENCH;

    static {
        List<String[]> rows = load();
        TO_ENGLISH = new Catalogue(rows, 0, 1);
        TO_FRENCH = new Catalogue(rows, 1, 0);
    }

    private Messages() {
    }

    /**
     * @param tag en-tête {@code Accept-Language} ou langue d'un compte
     * @return {@code null} sans préférence : le texte d'origine est alors conservé
     */
    public static Lang fromTag(String tag) {
        if (tag == null || tag.isBlank()) {
            return null;
        }
        return tag.trim().toLowerCase(Locale.ROOT).startsWith("en") ? Lang.EN : Lang.FR;
    }

    public static String translate(String text, Lang lang) {
        if (text == null || lang == null) {
            return text;
        }
        return (lang == Lang.EN ? TO_ENGLISH : TO_FRENCH).translate(text);
    }

    public static String pick(Lang lang, String french, String english) {
        return lang == Lang.EN ? english : french;
    }

    private static List<String[]> load() {
        try (InputStream stream = Messages.class.getResourceAsStream("/i18n/messages.tsv");
             BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            return reader.lines()
                    .filter(line -> !line.startsWith("#") && line.indexOf('\t') > 0)
                    .map(line -> line.split("\t", 2))
                    .toList();
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    private static final class Catalogue {

        private final Map<String, String> exact = new HashMap<>();
        private final List<Template> templates = new ArrayList<>();

        Catalogue(List<String[]> rows, int from, int to) {
            for (String[] row : rows) {
                if (PLACEHOLDER.matcher(row[from]).find()) {
                    templates.add(Template.of(row[from], row[to]));
                } else {
                    exact.putIfAbsent(row[from], row[to]);
                }
            }
            // Le gabarit qui a le plus de texte fixe est le plus précis : il passe en premier.
            templates.sort(Comparator.comparingInt(Template::literalLength).reversed());
        }

        String translate(String text) {
            String direct = exact.get(text);
            if (direct != null) {
                return direct;
            }
            for (Template template : templates) {
                Matcher matcher = template.source().matcher(text);
                if (matcher.matches()) {
                    return template.render(matcher);
                }
            }
            return text;
        }
    }

    private record Template(Pattern source, List<String> slots, String target, int literalLength) {

        static Template of(String from, String to) {
            StringBuilder regex = new StringBuilder();
            List<String> slots = new ArrayList<>();
            Matcher matcher = PLACEHOLDER.matcher(from);
            int end = 0;
            int literal = 0;
            while (matcher.find()) {
                String text = from.substring(end, matcher.start());
                literal += text.length();
                regex.append(Pattern.quote(text)).append("(.*?)");
                slots.add(matcher.group(1));
                end = matcher.end();
            }
            String tail = from.substring(end);
            regex.append(Pattern.quote(tail));
            return new Template(Pattern.compile(regex.toString(), Pattern.DOTALL), slots, to, literal + tail.length());
        }

        String render(Matcher match) {
            return PLACEHOLDER.matcher(target).replaceAll(placeholder -> {
                int group = slots.indexOf(placeholder.group(1)) + 1;
                return Matcher.quoteReplacement(match.group(group));
            });
        }
    }
}
