package com.yowyob.geofence.application.service.devicemanager;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Minimal JSON path, so that a superAdmin can point at a value without writing code:
 * {@code data.temp}, {@code readings[0].value}, {@code readings[type=temperature].value},
 * {@code devices[*].last}, {@code ['a.b'].c}. An empty path is the whole document.
 */
public final class JsonPathReader {

    private static final Pattern SEGMENT = Pattern.compile("\\.?(?:\\['([^']*)']|\\[([^\\]]*)]|([^.\\[\\]]+))");
    private static final Pattern SIMPLE_KEY = Pattern.compile("[^.\\[\\]'\\s{}]+");
    private static final int MAX_LEAVES = 200;
    private static final int MAX_DEPTH = 8;

    private JsonPathReader() {
    }

    /** @throws IllegalArgumentException when the path cannot be understood */
    public static void validate(String path) {
        segments(path);
    }

    /** @return the value, or {@code null} when the document has nothing at that path */
    public static Object read(Object root, String path) {
        Object current = root;
        for (Segment segment : segments(path)) {
            current = segment.apply(current);
            if (current == null) {
                return null;
            }
        }
        return current;
    }

    /** The records at that path: each item of a list, or the single value itself. */
    public static List<Object> readList(Object root, String path) {
        Object value = read(root, path);
        if (value == null) {
            return List.of();
        }
        if (value instanceof List<?> list) {
            List<Object> flat = new ArrayList<>();
            for (Object item : list) {
                if (item instanceof List<?> nested) flat.addAll(nested);
                else if (item != null) flat.add(item);
            }
            return flat;
        }
        return List.of(value);
    }

    /** Every scalar of the document with the path that reaches it, for one-click mapping. */
    public static Map<String, Object> leaves(Object root) {
        Map<String, Object> leaves = new LinkedHashMap<>();
        collect(root, "", 0, leaves);
        return leaves;
    }

    /** Paths of the lists of objects found in the document. */
    public static List<String> listPaths(Object root) {
        List<String> paths = new ArrayList<>();
        collectLists(root, "", 0, paths);
        return paths;
    }

    /** Path segment for a key that may contain dots or brackets. */
    public static String quote(String key) {
        return SIMPLE_KEY.matcher(key).matches() ? key : "['" + key + "']";
    }

    private static void collect(Object node, String path, int depth, Map<String, Object> leaves) {
        if (leaves.size() >= MAX_LEAVES || depth > MAX_DEPTH || node == null) {
            return;
        }
        if (node instanceof Map<?, ?> map) {
            map.forEach((key, value) -> collect(value, child(path, String.valueOf(key)), depth + 1, leaves));
        } else if (node instanceof List<?> list) {
            for (int i = 0; i < Math.min(list.size(), 10); i++) {
                collect(list.get(i), path + "[" + i + "]", depth + 1, leaves);
            }
        } else if (!path.isEmpty()) {
            leaves.put(path, node);
        }
    }

    private static void collectLists(Object node, String path, int depth, List<String> paths) {
        if (paths.size() >= 20 || depth > MAX_DEPTH) {
            return;
        }
        if (node instanceof Map<?, ?> map) {
            map.forEach((key, value) -> collectLists(value, child(path, String.valueOf(key)), depth + 1, paths));
        } else if (node instanceof List<?> list && !list.isEmpty() && list.get(0) instanceof Map<?, ?>) {
            if (!path.isEmpty()) {
                paths.add(path);
            }
            collectLists(list.get(0), path + "[0]", depth + 1, paths);
        }
    }

    private static String child(String path, String key) {
        String quoted = quote(key);
        return path.isEmpty() ? quoted : quoted.startsWith("[") ? path + quoted : path + "." + quoted;
    }

    private static List<Segment> segments(String path) {
        List<Segment> segments = new ArrayList<>();
        String rest = path == null ? "" : path.trim();
        if (rest.startsWith("$")) {
            rest = rest.substring(1);
        }
        Matcher matcher = SEGMENT.matcher(rest);
        int position = 0;
        while (position < rest.length()) {
            if (!matcher.find(position) || matcher.start() != position) {
                throw new IllegalArgumentException("Chemin JSON invalide : '" + path + "'.");
            }
            if (matcher.group(1) != null) {
                segments.add(new Key(matcher.group(1)));
            } else if (matcher.group(2) != null) {
                segments.add(bracket(matcher.group(2).trim(), path));
            } else {
                segments.add(new Key(matcher.group(3).trim()));
            }
            position = matcher.end();
        }
        return segments;
    }

    private static Segment bracket(String content, String path) {
        if ("*".equals(content)) {
            return new All();
        }
        if (content.matches("-?\\d{1,6}")) {
            return new Index(Integer.parseInt(content));
        }
        int equals = content.indexOf('=');
        if (equals > 0) {
            String expected = content.substring(equals + 1).trim().replaceAll("^['\"]|['\"]$", "");
            return new Match(content.substring(0, equals).trim(), expected);
        }
        throw new IllegalArgumentException("Chemin JSON invalide : '" + path + "'.");
    }

    private sealed interface Segment permits Key, Index, All, Match {
        Object apply(Object node);
    }

    private record Key(String name) implements Segment {
        @Override
        public Object apply(Object node) {
            if (node instanceof Map<?, ?> map) {
                return map.get(name);
            }
            // After [*], keep reading the same key in each item.
            if (node instanceof Spread spread) {
                Spread next = new Spread();
                for (Object item : spread) {
                    Object value = apply(item);
                    if (value instanceof List<?> list) next.addAll(list);
                    else if (value != null) next.add(value);
                }
                return next;
            }
            return null;
        }
    }

    private record Index(int position) implements Segment {
        @Override
        public Object apply(Object node) {
            if (!(node instanceof List<?> list)) {
                return null;
            }
            int index = position < 0 ? list.size() + position : position;
            return index >= 0 && index < list.size() ? list.get(index) : null;
        }
    }

    private record All() implements Segment {
        @Override
        public Object apply(Object node) {
            Spread spread = new Spread();
            if (node instanceof List<?> list) spread.addAll(list);
            else if (node instanceof Map<?, ?> map) spread.addAll(map.values());
            else return null;
            return spread;
        }
    }

    private record Match(String key, String expected) implements Segment {
        @Override
        public Object apply(Object node) {
            if (node instanceof List<?> list) {
                for (Object item : list) {
                    if (item instanceof Map<?, ?> map && expected.equals(String.valueOf(map.get(key)))) {
                        return item;
                    }
                }
            }
            return null;
        }
    }

    private static final class Spread extends ArrayList<Object> {
    }
}
