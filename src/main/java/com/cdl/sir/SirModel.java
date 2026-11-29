package com.cdl.sir;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class SirModel {
    public static final String SCHEMA_VERSION = "0.2-experimental";
    private static final Set<String> BUILTIN_TYPE_NAMES = Collections.unmodifiableSet(new HashSet<>(Arrays.asList(
        "string", "int", "decimal", "bool", "date", "datetime", "Email", "Money")));

    private final List<TypeDeclaration> types;
    private final List<RuleDeclaration> rules;
    private final List<UnsupportedConstruct> unsupported;

    SirModel(List<TypeDeclaration> types, List<RuleDeclaration> rules, List<UnsupportedConstruct> unsupported) {
        this.types = sortedCopy(types, Comparator.comparing(TypeDeclaration::getId)
            .thenComparing(type -> type.provenance.sortKey())
            .thenComparing(type -> canonicalKey(SirModel::appendType, type)));
        this.rules = sortedCopy(rules, Comparator.comparing(RuleDeclaration::getId)
            .thenComparing(rule -> rule.provenance.sortKey())
            .thenComparing(rule -> canonicalKey(SirModel::appendRule, rule)));
        this.unsupported = sortedCopy(unsupported, Comparator
            .comparing(UnsupportedConstruct::getOwnerId)
            .thenComparing(UnsupportedConstruct::getKind)
            .thenComparing(UnsupportedConstruct::getRawValue)
            .thenComparing(UnsupportedConstruct::getCode)
            .thenComparing(UnsupportedConstruct::getReason)
            .thenComparing(item -> item.provenance.sortKey()));
    }

    public List<TypeDeclaration> getTypes() {
        return types;
    }

    public List<RuleDeclaration> getRules() {
        return rules;
    }

    public List<UnsupportedConstruct> getUnsupported() {
        return unsupported;
    }

    public String toCanonicalJson() {
        StringBuilder json = new StringBuilder();
        json.append("{\"schemaVersion\":").append(quote(SCHEMA_VERSION));
        json.append(",\"types\":[");
        appendSeparated(json, types, (out, type) -> appendType(out, type));
        json.append("],\"rules\":[");
        appendSeparated(json, rules, (out, rule) -> appendRule(out, rule));
        json.append("],\"unsupported\":[");
        appendSeparated(json, unsupported, (out, item) -> appendUnsupported(out, item));
        return json.append("]}").toString();
    }

    public String toSemanticCanonicalJson() {
        StringBuilder json = new StringBuilder("{\"schemaVersion\":").append(quote(SCHEMA_VERSION));
        json.append(",\"types\":[");
        for (int i = 0; i < types.size(); i++) {
            if (i > 0) {
                json.append(',');
            }
            TypeDeclaration type = types.get(i);
            json.append("{\"id\":").append(quote(type.id));
            json.append(",\"name\":").append(quote(type.name));
            json.append(",\"fields\":[");
            for (int j = 0; j < type.fields.size(); j++) {
                if (j > 0) {
                    json.append(',');
                }
                FieldDeclaration field = type.fields.get(j);
                json.append("{\"id\":").append(quote(field.id));
                json.append(",\"name\":").append(quote(field.name));
                json.append(",\"typeId\":").append(quote(field.type.id)).append('}');
            }
            json.append("]}");
        }
        json.append("],\"rules\":[");
        for (int i = 0; i < rules.size(); i++) {
            if (i > 0) {
                json.append(',');
            }
            RuleDeclaration rule = rules.get(i);
            json.append("{\"id\":").append(quote(rule.id));
            json.append(",\"name\":").append(quote(rule.name));
            json.append(",\"dependsOn\":[");
            appendSeparated(json, rule.references,
                (out, reference) -> out.append(quote(reference.targetId)));
            json.append("]}");
        }
        return json.append("]}").toString();
    }

    public boolean semanticallyEquals(SirModel other) {
        return other != null && toSemanticCanonicalJson().equals(other.toSemanticCanonicalJson());
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof SirModel)) {
            return false;
        }
        return toCanonicalJson().equals(((SirModel) other).toCanonicalJson());
    }

    @Override
    public int hashCode() {
        return toCanonicalJson().hashCode();
    }

    static String typeId(String name) {
        return "type/" + name;
    }

    static String ruleId(String name) {
        return "rule/" + name;
    }

    static String fieldId(String typeName, String fieldName) {
        return typeId(typeName) + "/field/" + fieldName;
    }

    static String builtinId(String name) {
        return "builtin/" + name;
    }

    static boolean isBuiltinType(String name) {
        return BUILTIN_TYPE_NAMES.contains(name);
    }

    static String quote(String value) {
        StringBuilder escaped = new StringBuilder("\"");
        for (int i = 0; i < value.length(); i++) {
            char character = value.charAt(i);
            switch (character) {
                case '"': escaped.append("\\\""); break;
                case '\\': escaped.append("\\\\"); break;
                case '\b': escaped.append("\\b"); break;
                case '\f': escaped.append("\\f"); break;
                case '\n': escaped.append("\\n"); break;
                case '\r': escaped.append("\\r"); break;
                case '\t': escaped.append("\\t"); break;
                default:
                    if (character < 0x20) {
                        escaped.append(String.format(Locale.ROOT, "\\u%04x", (int) character));
                    } else {
                        escaped.append(character);
                    }
            }
        }
        return escaped.append('"').toString();
    }

    private static void appendType(StringBuilder json, TypeDeclaration type) {
        json.append("{\"id\":").append(quote(type.id));
        json.append(",\"name\":").append(quote(type.name));
        json.append(",\"fields\":[");
        appendSeparated(json, type.fields, (out, field) -> appendField(out, field));
        json.append("],\"provenance\":");
        appendProvenance(json, type.provenance);
        json.append('}');
    }

    private static void appendField(StringBuilder json, FieldDeclaration field) {
        json.append("{\"id\":").append(quote(field.id));
        json.append(",\"name\":").append(quote(field.name));
        json.append(",\"type\":{\"id\":").append(quote(field.type.id));
        json.append(",\"name\":").append(quote(field.type.name));
        json.append(",\"arguments\":[");
        appendSeparated(json, field.type.arguments, (out, argument) -> out.append(quote(argument)));
        json.append("]}");
        json.append(",\"constraint\":");
        if (field.constraint == null) {
            json.append("null");
        } else {
            json.append(quote(field.constraint));
        }
        json.append(",\"provenance\":");
        appendProvenance(json, field.provenance);
        json.append('}');
    }

    private static void appendRule(StringBuilder json, RuleDeclaration rule) {
        json.append("{\"id\":").append(quote(rule.id));
        json.append(",\"name\":").append(quote(rule.name));
        json.append(",\"dependsOn\":[");
        appendSeparated(json, rule.references, (out, reference) -> {
            out.append("{\"targetId\":").append(quote(reference.targetId));
            out.append(",\"provenance\":");
            appendProvenance(out, reference.provenance);
            out.append('}');
        });
        json.append("],\"provenance\":");
        appendProvenance(json, rule.provenance);
        json.append('}');
    }

    private static void appendUnsupported(StringBuilder json, UnsupportedConstruct item) {
        json.append("{\"code\":").append(quote(item.code));
        json.append(",\"ownerId\":").append(quote(item.ownerId));
        json.append(",\"kind\":").append(quote(item.kind));
        json.append(",\"rawValue\":").append(quote(item.rawValue));
        json.append(",\"reason\":").append(quote(item.reason));
        json.append(",\"provenance\":");
        appendProvenance(json, item.provenance);
        json.append('}');
    }

    static void appendProvenance(StringBuilder json, Provenance provenance) {
        json.append('[');
        appendSeparated(json, provenance.origins, (out, origin) -> {
            out.append("{\"frontend\":").append(quote(origin.frontend));
            out.append(",\"source\":").append(quote(origin.source));
            out.append(",\"sourceRepresentation\":").append(quote(origin.sourceRepresentation));
            out.append(",\"declarationReference\":").append(quote(origin.declarationReference));
            out.append(",\"range\":");
            if (origin.range == null) {
                out.append("null");
            } else {
                out.append("{\"start\":");
                appendPosition(out, origin.range.start);
                out.append(",\"end\":");
                appendPosition(out, origin.range.end);
                out.append('}');
            }
            out.append('}');
        });
        json.append(']');
    }

    static void appendPosition(StringBuilder json, Position position) {
        json.append("{\"line\":").append(position.line);
        json.append(",\"column\":").append(position.column).append('}');
    }

    private static <T> void appendSeparated(StringBuilder json, List<T> values, JsonAppender<T> appender) {
        for (int i = 0; i < values.size(); i++) {
            if (i > 0) {
                json.append(',');
            }
            appender.append(json, values.get(i));
        }
    }

    private static <T> List<T> sortedCopy(List<T> values, Comparator<T> comparator) {
        List<T> copy = new ArrayList<>(values);
        copy.sort(comparator);
        return Collections.unmodifiableList(copy);
    }

    private static <T> String canonicalKey(JsonAppender<T> appender, T value) {
        StringBuilder json = new StringBuilder();
        appender.append(json, value);
        return json.toString();
    }

    interface JsonAppender<T> {
        void append(StringBuilder json, T value);
    }

    public static final class Provenance {
        private final List<SourceOrigin> origins;

        Provenance(List<SourceOrigin> origins) {
            List<SourceOrigin> sorted = new ArrayList<>(origins);
            sorted.sort(Comparator.comparing(SourceOrigin::sortKey));
            List<SourceOrigin> unique = new ArrayList<>();
            String previous = null;
            for (SourceOrigin origin : sorted) {
                String key = origin.sortKey();
                if (!key.equals(previous)) {
                    unique.add(origin);
                    previous = key;
                }
            }
            this.origins = Collections.unmodifiableList(unique);
        }

        public List<SourceOrigin> getOrigins() { return origins; }
        public String getSource() { return origins.isEmpty() ? "" : origins.get(0).source; }

        @Deprecated
        public int getLine() {
            return origins.isEmpty() || origins.get(0).range == null
                ? 0 : origins.get(0).range.start.line;
        }

        @Deprecated
        public int getColumn() {
            return origins.isEmpty() || origins.get(0).range == null
                ? 0 : origins.get(0).range.start.column;
        }

        String sortKey() {
            StringBuilder key = new StringBuilder();
            for (SourceOrigin origin : origins) {
                key.append(origin.sortKey()).append('\u0001');
            }
            return key.toString();
        }

        int getSortLine() {
            return origins.isEmpty() || origins.get(0).range == null
                ? Integer.MAX_VALUE : origins.get(0).range.start.line;
        }

        int getSortColumn() {
            return origins.isEmpty() || origins.get(0).range == null
                ? Integer.MAX_VALUE : origins.get(0).range.start.column;
        }
    }

    public static final class SourceOrigin {
        private final String frontend;
        private final String source;
        private final String sourceRepresentation;
        private final String declarationReference;
        private final SourceRange range;

        SourceOrigin(String frontend, String source, String sourceRepresentation,
                     String declarationReference, SourceRange range) {
            this.frontend = frontend;
            this.source = source;
            this.sourceRepresentation = sourceRepresentation;
            this.declarationReference = declarationReference;
            this.range = range;
        }

        public String getFrontend() { return frontend; }
        public String getSource() { return source; }
        public String getSourceRepresentation() { return sourceRepresentation; }
        public String getDeclarationReference() { return declarationReference; }
        public SourceRange getRange() { return range; }

        private String sortKey() {
            return frontend + "\u0000" + source + "\u0000" + sourceRepresentation + "\u0000"
                + declarationReference + "\u0000" + (range == null ? "" : range.sortKey());
        }
    }

    public static final class SourceRange {
        private final Position start;
        private final Position end;

        SourceRange(Position start, Position end) {
            this.start = start;
            this.end = end;
        }

        public Position getStart() { return start; }
        public Position getEnd() { return end; }

        private String sortKey() {
            return start.sortKey() + "\u0000" + end.sortKey();
        }
    }

    public static final class Position {
        private final int line;
        private final int column;

        Position(int line, int column) {
            this.line = line;
            this.column = column;
        }

        public int getLine() { return line; }
        public int getColumn() { return column; }

        private String sortKey() {
            return String.format(Locale.ROOT, "%010d:%010d", line, column);
        }
    }

    public static final class TypeDeclaration {
        private final String id;
        private final String name;
        private final List<FieldDeclaration> fields;
        private final Provenance provenance;

        TypeDeclaration(String name, List<FieldDeclaration> fields, Provenance provenance) {
            this.id = typeId(name);
            this.name = name;
            this.fields = sortedCopy(fields, Comparator.comparing(FieldDeclaration::getId)
                .thenComparing(field -> field.provenance.sortKey())
                .thenComparing(field -> canonicalKey(SirModel::appendField, field)));
            this.provenance = provenance;
        }

        public String getId() { return id; }
        public String getName() { return name; }
        public List<FieldDeclaration> getFields() { return fields; }
        public Provenance getProvenance() { return provenance; }
    }

    public static final class FieldDeclaration {
        private final String id;
        private final String name;
        private final TypeReference type;
        private final String constraint;
        private final Provenance provenance;

        FieldDeclaration(String typeName, String name, TypeReference type, String constraint, Provenance provenance) {
            this.id = fieldId(typeName, name);
            this.name = name;
            this.type = type;
            this.constraint = constraint;
            this.provenance = provenance;
        }

        public String getId() { return id; }
        public String getName() { return name; }
        public TypeReference getType() { return type; }
        public String getConstraint() { return constraint; }
        public Provenance getProvenance() { return provenance; }
    }

    public static final class TypeReference {
        private final String id;
        private final String name;
        private final List<String> arguments;

        TypeReference(String id, String name, List<String> arguments) {
            this.id = id;
            this.name = name;
            this.arguments = Collections.unmodifiableList(new ArrayList<>(arguments));
        }

        public String getId() { return id; }
        public String getName() { return name; }
        public List<String> getArguments() { return arguments; }
        public boolean isParameterized() { return !arguments.isEmpty(); }
    }

    public static final class SemanticReference {
        private final String targetId;
        private final Provenance provenance;

        SemanticReference(String targetId, Provenance provenance) {
            this.targetId = targetId;
            this.provenance = provenance;
        }

        public String getTargetId() { return targetId; }
        public Provenance getProvenance() { return provenance; }
    }

    public static final class RuleDeclaration {
        private final String id;
        private final String name;
        private final List<SemanticReference> references;
        private final Provenance provenance;

        RuleDeclaration(String name, List<SemanticReference> references, Provenance provenance) {
            this.id = ruleId(name);
            this.name = name;
            this.references = sortedCopy(references, Comparator.comparing(SemanticReference::getTargetId)
                .thenComparing(reference -> reference.provenance.sortKey())
                .thenComparing(reference -> canonicalKey((json, item) -> {
                    json.append("{\"targetId\":").append(quote(item.targetId));
                    json.append(",\"provenance\":");
                    appendProvenance(json, item.provenance);
                    json.append('}');
                }, reference)));
            this.provenance = provenance;
        }

        public String getId() { return id; }
        public String getName() { return name; }
        public List<SemanticReference> getReferences() { return references; }
        public Provenance getProvenance() { return provenance; }
    }

    public static final class UnsupportedConstruct {
        private final String code;
        private final String ownerId;
        private final String kind;
        private final String rawValue;
        private final String reason;
        private final Provenance provenance;

        UnsupportedConstruct(String code, String ownerId, String kind, String rawValue, String reason,
                             Provenance provenance) {
            this.code = code;
            this.ownerId = ownerId;
            this.kind = kind;
            this.rawValue = rawValue == null ? "" : rawValue;
            this.reason = reason;
            this.provenance = provenance;
        }

        public String getCode() { return code; }
        public String getOwnerId() { return ownerId; }
        public String getKind() { return kind; }
        public String getRawValue() { return rawValue; }
        public String getReason() { return reason; }
        public Provenance getProvenance() { return provenance; }
    }
}
