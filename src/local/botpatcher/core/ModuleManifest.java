package local.botpatcher.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * A validated {@code module.json} from a module zip.
 *
 * <p>The engine keeps no feature knowledge: names, targets, options, file
 * hashes and operations all come from the manifest. Parsing is strict on
 * purpose — unknown top-level fields, duplicate keys (rejected by
 * {@link Json}), bad hashes, paths outside {@code payload/} or {@code hooks/}
 * and malformed ids all fail before any file is touched.
 */
public final class ModuleManifest {
    public static final int SCHEMA = 1;
    public static final int ENGINE = 1;
    public static final int MAX_BYTES = 256 * 1024;
    public static final int MAX_OPERATIONS = 512;
    public static final int MAX_FILES = 2048;

    private static final Pattern ID = Pattern.compile("[a-z0-9][a-z0-9-]{0,63}");
    private static final Pattern VERSION = Pattern.compile("[0-9]{1,6}[.][0-9]{1,6}[.][0-9]{1,6}");
    private static final Pattern ENGINE_MIN = Pattern.compile(">=\\s*([0-9]{1,6})");
    private static final Pattern LOCALE = Pattern.compile("[a-z]{2,3}(?:[-_][a-z][a-z0-9]{1,7})?");
    private static final Pattern SPLIT = Pattern.compile("[a-z][a-z0-9_]{0,31}");
    private static final Pattern CERT = Pattern.compile("[a-f0-9]{64}");
    private static final Pattern HASH = Pattern.compile("sha256:([a-f0-9]{64})");
    private static final Pattern OPTION = Pattern.compile("[a-z][a-z0-9-]{0,31}");
    private static final Pattern SOURCE = Pattern.compile("(?:catalog|module|manifest):[A-Za-z0-9._-]{1,80}");
    private static final Pattern OPERATION = Pattern.compile("[a-z][a-z0-9]*[.][a-z][A-Za-z0-9]*");

    private static final Set<String> OPERATIONS = new HashSet<>();

    static {
        Collections.addAll(
                OPERATIONS,
                "asset.add",
                "asset.replace",
                "asset.remove",
                "dex.replaceSlot",
                "dex.hook",
                "manifest.version",
                "arsc.setString",
                "bot.add");
    }

    public static final class Target {
        public final String packageName;
        public final long minVersion;
        public final List<String> splits;
        public final String vendorCert;

        Target(String packageName, long minVersion, List<String> splits, String vendorCert) {
            this.packageName = packageName;
            this.minVersion = minVersion;
            this.splits = Collections.unmodifiableList(splits);
            this.vendorCert = vendorCert;
        }
    }

    public static final class Option {
        public final String key;
        /** {@code single}, {@code multi} or {@code bool}. */
        public final String type;
        /** Optional data source, e.g. {@code catalog:translations}. */
        public final String source;

        Option(String key, String type, String source) {
            this.key = key;
            this.type = type;
            this.source = source;
        }
    }

    public final int schema;
    public final String id;
    public final String version;
    public final String engine;
    public final String minimumEngine;
    public final Map<String, String> names;
    public final Map<String, String> descriptions;
    public final Target target;
    public final List<String> requires;
    public final List<String> conflicts;
    public final List<Option> options;
    public final List<Map<String, Object>> operations;
    /** Entry path in the zip to {@code sha256:…} value from the manifest. */
    public final Map<String, String> files;

    private ModuleManifest(
            int schema,
            String id,
            String version,
            String engine,
            String minimumEngine,
            Map<String, String> names,
            Map<String, String> descriptions,
            Target target,
            List<String> requires,
            List<String> conflicts,
            List<Option> options,
            List<Map<String, Object>> operations,
            Map<String, String> files) {
        this.schema = schema;
        this.id = id;
        this.version = version;
        this.engine = engine;
        this.minimumEngine = minimumEngine;
        this.names = Collections.unmodifiableMap(names);
        this.descriptions = Collections.unmodifiableMap(descriptions);
        this.target = target;
        this.requires = Collections.unmodifiableList(requires);
        this.conflicts = Collections.unmodifiableList(conflicts);
        this.options = Collections.unmodifiableList(options);
        this.operations = Collections.unmodifiableList(operations);
        this.files = Collections.unmodifiableMap(files);
    }

    public static ModuleManifest parse(String text) {
        if (text == null) throw new IllegalArgumentException("module: text");
        if (text.length() > MAX_BYTES) throw new IllegalArgumentException("module: size");
        Map<String, Object> root = Json.object(Json.parse(text), "root");
        Set<String> known = new HashSet<>();
        Collections.addAll(
                known,
                "schema",
                "id",
                "version",
                "engine",
                "name",
                "description",
                "target",
                "requires",
                "conflicts",
                "options",
                "operations",
                "files");
        for (String key : root.keySet())
            if (!known.contains(key)) throw new IllegalArgumentException("module: field " + key);

        int schema = (int) number(required(root, "schema"), "schema", 1, SCHEMA);
        if (schema != SCHEMA) throw new IllegalArgumentException("module: schema");
        String id = text(required(root, "id"), "id", ID, 64);
        String version = text(required(root, "version"), "version", VERSION, 20);
        String engine = string(required(root, "engine"), "engine", 32);
        int minimum = engineMinimum(engine);

        Map<String, String> names = localized(required(root, "name"), "name");
        Map<String, String> descriptions = localized(required(root, "description"), "description");
        Target target = target(required(root, "target"));
        List<String> requires = idList(optional(root, "requires"), "requires");
        List<String> conflicts = idList(optional(root, "conflicts"), "conflicts");
        if (requires.contains(id) || conflicts.contains(id))
            throw new IllegalArgumentException("module: self reference");
        for (String other : requires)
            if (conflicts.contains(other))
                throw new IllegalArgumentException("module: requires and conflicts " + other);
        List<Option> options = options(optional(root, "options"));
        List<Map<String, Object>> operations = operations(optional(root, "operations"));
        Map<String, String> files = files(optional(root, "files"));

        return new ModuleManifest(
                schema,
                id,
                version,
                engine,
                Integer.toString(minimum),
                names,
                descriptions,
                target,
                requires,
                conflicts,
                options,
                operations,
                files);
    }

    /** Whether this module can run on the given engine version. */
    public boolean supportsEngine(int engineVersion) {
        return engineVersion >= Integer.parseInt(minimumEngine);
    }

    public String name(String locale) {
        String value = names.get(locale);
        if (value != null) return value;
        value = names.get("en");
        if (value != null) return value;
        return names.values().iterator().next();
    }

    public String description(String locale) {
        String value = descriptions.get(locale);
        if (value != null) return value;
        value = descriptions.get("en");
        if (value != null) return value;
        return descriptions.values().iterator().next();
    }

    private static Object required(Map<String, Object> root, String key) {
        if (!root.containsKey(key)) throw new IllegalArgumentException("module: missing " + key);
        return root.get(key);
    }

    private static Object optional(Map<String, Object> root, String key) {
        return root.get(key);
    }

    private static String string(Object value, String field, int max) {
        if (!(value instanceof String)) throw new IllegalArgumentException("module: " + field);
        String result = (String) value;
        if (result.isEmpty() || result.length() > max)
            throw new IllegalArgumentException("module: " + field);
        for (int i = 0; i < result.length(); i++)
            if (Character.isISOControl(result.charAt(i)))
                throw new IllegalArgumentException("module: " + field);
        return result;
    }

    private static String text(Object value, String field, Pattern pattern, int max) {
        String result = string(value, field, max);
        if (!pattern.matcher(result).matches()) throw new IllegalArgumentException("module: " + field);
        return result;
    }

    private static long number(Object value, String field, long min, long max) {
        if (!(value instanceof Long)) throw new IllegalArgumentException("module: " + field);
        long result = (Long) value;
        if (result < min || result > max) throw new IllegalArgumentException("module: " + field);
        return result;
    }

    private static int engineMinimum(String engine) {
        java.util.regex.Matcher matcher = ENGINE_MIN.matcher(engine);
        if (!matcher.matches() || engine.length() > 32)
            throw new IllegalArgumentException("module: engine");
        try {
            int value = Integer.parseInt(matcher.group(1));
            if (value < 1) throw new IllegalArgumentException("module: engine");
            return value;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("module: engine");
        }
    }

    private static Map<String, String> localized(Object value, String field) {
        Map<String, Object> source = Json.object(value, field);
        if (source.isEmpty() || source.size() > 24)
            throw new IllegalArgumentException("module: " + field);
        Map<String, String> out = new LinkedHashMap<>();
        for (Map.Entry<String, Object> entry : source.entrySet()) {
            if (!LOCALE.matcher(entry.getKey()).matches())
                throw new IllegalArgumentException("module: " + field + " locale");
            String text = string(entry.getValue(), field, 240);
            if (text.trim().isEmpty()) throw new IllegalArgumentException("module: " + field);
            out.put(entry.getKey(), text);
        }
        return out;
    }

    private static Target target(Object value) {
        Map<String, Object> source = Json.object(value, "target");
        Set<String> known = new HashSet<>();
        Collections.addAll(known, "package", "minVersion", "splits", "vendorCert");
        for (String key : source.keySet())
            if (!known.contains(key)) throw new IllegalArgumentException("module: target field " + key);
        String packageName =
                string(required(source, "package"), "target.package", 128);
        if (!packageName.matches("[a-z][a-z0-9_]*(?:[.][a-z][a-z0-9_]*)+"))
            throw new IllegalArgumentException("module: target.package");
        long minVersion =
                number(required(source, "minVersion"), "target.minVersion", 1, 2_000_000_000L);
        List<String> splits = new ArrayList<>();
        Object list = required(source, "splits");
        for (Object item : Json.array(list, "target.splits")) {
            String split = text(item, "target.splits", SPLIT, 32);
            if (splits.contains(split)) throw new IllegalArgumentException("module: target.splits");
            splits.add(split);
        }
        if (splits.size() > 8) throw new IllegalArgumentException("module: target.splits");
        String vendorCert =
                text(required(source, "vendorCert"), "target.vendorCert", CERT, 64);
        return new Target(packageName, minVersion, splits, vendorCert);
    }

    private static List<String> idList(Object value, String field) {
        List<String> out = new ArrayList<>();
        if (value == null) return out;
        for (Object item : Json.array(value, field)) {
            String id = text(item, field, ID, 64);
            if (out.contains(id)) throw new IllegalArgumentException("module: " + field);
            out.add(id);
        }
        if (out.size() > 64) throw new IllegalArgumentException("module: " + field);
        return out;
    }

    private static List<Option> options(Object value) {
        List<Option> out = new ArrayList<>();
        if (value == null) return out;
        Set<String> keys = new HashSet<>();
        for (Object item : Json.array(value, "options")) {
            Map<String, Object> source = Json.object(item, "options");
            Set<String> known = new HashSet<>();
            Collections.addAll(known, "key", "type", "source");
            for (String key : source.keySet())
                if (!known.contains(key)) throw new IllegalArgumentException("module: option field " + key);
            String key = text(required(source, "key"), "option.key", OPTION, 32);
            String type = string(required(source, "type"), "option.type", 8);
            if (!"single".equals(type) && !"multi".equals(type) && !"bool".equals(type))
                throw new IllegalArgumentException("module: option.type");
            String dataSource = null;
            if (source.containsKey("source"))
                dataSource = text(source.get("source"), "option.source", SOURCE, 160);
            if (!keys.add(key.toLowerCase(Locale.ROOT)))
                throw new IllegalArgumentException("module: option.key");
            out.add(new Option(key, type, dataSource));
        }
        if (out.size() > 64) throw new IllegalArgumentException("module: options");
        return out;
    }

    private static List<Map<String, Object>> operations(Object value) {
        List<Map<String, Object>> out = new ArrayList<>();
        if (value == null) return out;
        for (Object item : Json.array(value, "operations")) {
            Map<String, Object> source = Json.object(item, "operations");
            String op = text(required(source, "op"), "operation.op", OPERATION, 40);
            if (!OPERATIONS.contains(op))
                throw new IllegalArgumentException("module: operation " + op);
            if (source.containsKey("onlyIf"))
                Json.object(source.get("onlyIf"), "operation.onlyIf");
            if (source.containsKey("onMissing")) {
                String mode = string(source.get("onMissing"), "operation.onMissing", 8);
                if (!"fail".equals(mode) && !"skip".equals(mode))
                    throw new IllegalArgumentException("module: operation.onMissing");
            }
            out.add(new LinkedHashMap<>(source));
        }
        if (out.size() > MAX_OPERATIONS) throw new IllegalArgumentException("module: operations");
        return out;
    }

    private static Map<String, String> files(Object value) {
        Map<String, String> out = new LinkedHashMap<>();
        if (value == null) return out;
        Map<String, Object> source = Json.object(value, "files");
        for (Map.Entry<String, Object> entry : source.entrySet()) {
            String path;
            try {
                path = FileSet.path(entry.getKey());
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("module: file path");
            }
            if (!path.startsWith("payload/") && !path.startsWith("hooks/"))
                throw new IllegalArgumentException("module: file path " + path);
            String hash = string(entry.getValue(), "files", 80);
            if (!HASH.matcher(hash).matches()) throw new IllegalArgumentException("module: file hash");
            out.put(path, hash);
        }
        if (out.size() > MAX_FILES) throw new IllegalArgumentException("module: files");
        return out;
    }
}
