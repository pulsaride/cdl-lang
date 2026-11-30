package com.cdl.sir;

import com.cdl.SirSchemaJsonLexer;
import com.cdl.SirSchemaJsonParser;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.antlr.v4.runtime.BaseErrorListener;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;
import org.antlr.v4.runtime.RecognitionException;
import org.antlr.v4.runtime.Recognizer;
import org.antlr.v4.runtime.Token;

public final class SirJsonFrontend {
    private static final Pattern TYPE_NAME = Pattern.compile("[A-Z_][A-Z0-9_]*");
    private static final Pattern FIELD_NAME = Pattern.compile("[a-z_][a-z0-9_]*");
    private static final Pattern RULE_ID = Pattern.compile("rule/[A-Z_][A-Z0-9_]*");

    public SirModel parse(String json, String sourceName) {
        if (json == null) {
            throw invalid("SIRJSON001_INVALID_JSON", "$", "JSON input must not be null.");
        }
        SirSchemaJsonLexer lexer = new SirSchemaJsonLexer(CharStreams.fromString(json));
        SirSchemaJsonParser parser = new SirSchemaJsonParser(new CommonTokenStream(lexer));
        JsonErrorListener errors = new JsonErrorListener();
        lexer.removeErrorListeners();
        parser.removeErrorListeners();
        lexer.addErrorListener(errors);
        parser.addErrorListener(errors);

        Object parsed = convert(parser.jsonDocument().value());
        JsonObject root = object(parsed, "$");
        checkKeys(root, "$", "schemaVersion", "types", "rules", "unsupported");
        if (!SirModel.SCHEMA_VERSION.equals(string(required(root, "schemaVersion", "$"), "$.schemaVersion"))) {
            throw invalid("SIRJSON002_UNSUPPORTED_VERSION", "$.schemaVersion",
                "Expected schema version " + SirModel.SCHEMA_VERSION + ".");
        }

        List<SirModel.TypeDeclaration> types = new ArrayList<>();
        List<SirModel.RuleDeclaration> rules = new ArrayList<>();
        List<SirModel.UnsupportedConstruct> unsupported = new ArrayList<>();
        List<SirModel.UnsupportedConstruct> derivedUnsupported = new ArrayList<>();
        int typeIndex = 0;
        for (Object rawType : array(required(root, "types", "$"), "$.types")) {
            String path = "$.types[" + typeIndex++ + "]";
            JsonObject type = object(rawType, path);
            checkKeys(type, path, "id", "name", "fields", "provenance");
            String name = string(required(type, "name", path), path + ".name");
            requireMatch(TYPE_NAME, name, path + ".name", "type name");
            String id = "type/" + name;
            validateOptionalId(type, id, path);
            SirModel.Provenance provenance = provenance(type, sourceName, "types/" + name, path);
            List<SirModel.FieldDeclaration> fields = new ArrayList<>();
            int fieldIndex = 0;
            for (Object rawField : array(required(type, "fields", path), path + ".fields")) {
                String fieldPath = path + ".fields[" + fieldIndex++ + "]";
                JsonObject field = object(rawField, fieldPath);
                checkKeys(field, fieldPath, "id", "name", "type", "constraint", "provenance");
                String fieldName = string(required(field, "name", fieldPath), fieldPath + ".name");
                requireMatch(FIELD_NAME, fieldName, fieldPath + ".name", "field name");
                String fieldId = SirModel.fieldId(name, fieldName);
                validateOptionalId(field, fieldId, fieldPath);

                JsonObject rawTypeReference = object(required(field, "type", fieldPath), fieldPath + ".type");
                checkKeys(rawTypeReference, fieldPath + ".type", "id", "name", "arguments");
                String typeName = string(required(rawTypeReference, "name", fieldPath + ".type"),
                    fieldPath + ".type.name");
                requireTypeName(typeName, fieldPath + ".type.name");
                String typeId = SirModel.isBuiltinType(typeName)
                    ? SirModel.builtinId(typeName) : SirModel.typeId(typeName);
                validateOptionalId(rawTypeReference, typeId, fieldPath + ".type");
                List<String> arguments = new ArrayList<>();
                if (rawTypeReference.values.containsKey("arguments")) {
                    Object rawArguments = rawTypeReference.values.get("arguments");
                    int argumentIndex = 0;
                    for (Object argument : array(rawArguments, fieldPath + ".type.arguments")) {
                        arguments.add(string(argument,
                            fieldPath + ".type.arguments[" + argumentIndex++ + "]"));
                    }
                }
                String constraint = null;
                if (field.values.containsKey("constraint") && field.values.get("constraint") != null) {
                    constraint = string(field.values.get("constraint"), fieldPath + ".constraint");
                }
                SirModel.Provenance fieldProvenance = provenance(field, sourceName,
                    "types/" + name + "/fields/" + fieldName, fieldPath);
                SirModel.TypeReference sirType =
                    new SirModel.TypeReference(typeId, typeName, arguments);
                fields.add(new SirModel.FieldDeclaration(name, fieldName, sirType,
                    constraint, fieldProvenance));
                if (!arguments.isEmpty()) {
                    derivedUnsupported.add(new SirModel.UnsupportedConstruct("SIR007_UNSUPPORTED",
                        fieldId, "parameterized_type", typeName + "(" + String.join(",", arguments) + ")",
                        "Parameterized type semantics are preserved but not interpreted by this SIR increment.",
                        fieldProvenance));
                }
                if (constraint != null) {
                    derivedUnsupported.add(new SirModel.UnsupportedConstruct("SIR007_UNSUPPORTED",
                        fieldId, "constraint_expression", constraint,
                        "Constraint expressions are preserved but are not typed by this SIR increment.",
                        fieldProvenance));
                }
            }
            types.add(new SirModel.TypeDeclaration(name, fields, provenance));
        }

        int ruleIndex = 0;
        for (Object rawRule : array(required(root, "rules", "$"), "$.rules")) {
            String path = "$.rules[" + ruleIndex++ + "]";
            JsonObject rule = object(rawRule, path);
            checkKeys(rule, path, "id", "name", "dependsOn", "provenance");
            String name = string(required(rule, "name", path), path + ".name");
            requireMatch(TYPE_NAME, name, path + ".name", "rule name");
            String id = SirModel.ruleId(name);
            validateOptionalId(rule, id, path);
            SirModel.Provenance ruleProvenance = provenance(rule, sourceName, "rules/" + name, path);
            List<SirModel.SemanticReference> references = new ArrayList<>();
            int referenceIndex = 0;
            for (Object rawReference : array(required(rule, "dependsOn", path), path + ".dependsOn")) {
                String referencePath = path + ".dependsOn[" + referenceIndex++ + "]";
                JsonObject reference = object(rawReference, referencePath);
                checkKeys(reference, referencePath, "targetId", "provenance");
                String targetId = string(required(reference, "targetId", referencePath),
                    referencePath + ".targetId");
                if (!RULE_ID.matcher(targetId).matches()) {
                    throw invalid("SIRJSON004_INVALID_REFERENCE", referencePath + ".targetId",
                        "Expected a rule identity such as rule/VERIFY_ACCOUNT.");
                }
                String targetName = targetId.substring("rule/".length());
                SirModel.Provenance referenceProvenance = provenance(reference, sourceName,
                    "rules/" + name + "/dependsOn/" + targetName, referencePath);
                references.add(new SirModel.SemanticReference(targetId, referenceProvenance));
            }
            rules.add(new SirModel.RuleDeclaration(name, references, ruleProvenance));
        }

        if (root.values.containsKey("unsupported")) {
            Object rawUnsupported = root.values.get("unsupported");
            int unsupportedIndex = 0;
            for (Object rawItem : array(rawUnsupported, "$.unsupported")) {
                String path = "$.unsupported[" + unsupportedIndex++ + "]";
                JsonObject item = object(rawItem, path);
                checkKeys(item, path, "code", "ownerId", "kind", "rawValue", "reason", "provenance");
                unsupported.add(new SirModel.UnsupportedConstruct(
                    string(required(item, "code", path), path + ".code"),
                    string(required(item, "ownerId", path), path + ".ownerId"),
                    string(required(item, "kind", path), path + ".kind"),
                    string(required(item, "rawValue", path), path + ".rawValue"),
                    string(required(item, "reason", path), path + ".reason"),
                    provenance(item, sourceName, "unsupported/" + unsupportedIndex, path)));
            }
        }
        for (SirModel.UnsupportedConstruct item : derivedUnsupported) {
            boolean alreadyPresent = false;
            for (SirModel.UnsupportedConstruct existing : unsupported) {
                if (existing.getCode().equals(item.getCode())
                    && existing.getOwnerId().equals(item.getOwnerId())
                    && existing.getKind().equals(item.getKind())
                    && existing.getRawValue().equals(item.getRawValue())) {
                    alreadyPresent = true;
                    break;
                }
            }
            if (!alreadyPresent) {
                unsupported.add(item);
            }
        }

        return new SirModel(types, rules, unsupported);
    }

    private Object convert(SirSchemaJsonParser.ValueContext value) {
        if (value.object() != null) {
            SirSchemaJsonParser.ObjectContext context = value.object();
            Map<String, Object> values = new LinkedHashMap<>();
            for (SirSchemaJsonParser.PairContext pair : context.pair()) {
                String key = decodeString(pair.STRING().getText());
                if (values.containsKey(key)) {
                    throw invalid("SIRJSON003_DUPLICATE_PROPERTY", key,
                        "JSON object contains duplicate property '" + key + "'.");
                }
                values.put(key, convert(pair.value()));
            }
            Token stop = context.getStop();
            return new JsonObject(values, context.getStart().getLine(),
                context.getStart().getCharPositionInLine(),
                stop.getLine(), stop.getCharPositionInLine() + stop.getText().length());
        }
        if (value.array() != null) {
            List<Object> values = new ArrayList<>();
            for (SirSchemaJsonParser.ValueContext item : value.array().value()) {
                values.add(convert(item));
            }
            return values;
        }
        if (value.STRING() != null) {
            return decodeString(value.STRING().getText());
        }
        if (value.NUMBER() != null) {
            return value.NUMBER().getText();
        }
        if (value.TRUE() != null) {
            return Boolean.TRUE;
        }
        if (value.FALSE() != null) {
            return Boolean.FALSE;
        }
        return null;
    }

    private String decodeString(String token) {
        StringBuilder result = new StringBuilder(token.length() - 2);
        for (int i = 1; i < token.length() - 1; i++) {
            char current = token.charAt(i);
            if (current != '\\') {
                result.append(current);
                continue;
            }
            char escaped = token.charAt(++i);
            switch (escaped) {
                case '"': result.append('"'); break;
                case '\\': result.append('\\'); break;
                case '/': result.append('/'); break;
                case 'b': result.append('\b'); break;
                case 'f': result.append('\f'); break;
                case 'n': result.append('\n'); break;
                case 'r': result.append('\r'); break;
                case 't': result.append('\t'); break;
                case 'u':
                    int codePoint = Integer.parseInt(token.substring(i + 1, i + 5), 16);
                    result.append((char) codePoint);
                    i += 4;
                    break;
                default:
                    throw invalid("SIRJSON001_INVALID_JSON", "$",
                        "Invalid escape sequence in JSON string.");
            }
        }
        return result.toString();
    }

    private SirModel.Provenance provenance(JsonObject owner, String sourceName,
                                           String declarationReference, String path) {
        if (!owner.values.containsKey("provenance")) {
            SirModel.Position start = new SirModel.Position(owner.startLine, owner.startColumn);
            SirModel.Position end = new SirModel.Position(owner.endLine, owner.endColumn);
            SirModel.SourceOrigin origin = new SirModel.SourceOrigin("json",
                sourceName == null ? "" : sourceName,
                "structured-json", declarationReference, new SirModel.SourceRange(start, end));
            return new SirModel.Provenance(Collections.singletonList(origin));
        }
        List<SirModel.SourceOrigin> origins = new ArrayList<>();
        int index = 0;
        for (Object rawOrigin : array(owner.values.get("provenance"), path + ".provenance")) {
            String originPath = path + ".provenance[" + index++ + "]";
            JsonObject origin = object(rawOrigin, originPath);
            checkKeys(origin, originPath, "frontend", "source", "sourceRepresentation",
                "declarationReference", "range");
            String frontend = string(required(origin, "frontend", originPath), originPath + ".frontend");
            String source = string(required(origin, "source", originPath), originPath + ".source");
            String representation = string(required(origin, "sourceRepresentation", originPath),
                originPath + ".sourceRepresentation");
            String reference = string(required(origin, "declarationReference", originPath),
                originPath + ".declarationReference");
            Object rawRange = required(origin, "range", originPath);
            SirModel.SourceRange range = null;
            if (rawRange != null) {
                JsonObject rangeObject = object(rawRange, originPath + ".range");
                checkKeys(rangeObject, originPath + ".range", "start", "end");
                SirModel.Position start = position(required(rangeObject, "start", originPath + ".range"),
                    originPath + ".range.start");
                SirModel.Position end = position(required(rangeObject, "end", originPath + ".range"),
                    originPath + ".range.end");
                if (end.getLine() < start.getLine()
                    || (end.getLine() == start.getLine() && end.getColumn() < start.getColumn())) {
                    throw invalid("SIRJSON005_INVALID_PROVENANCE", originPath + ".range",
                        "Source range end must not precede its start.");
                }
                range = new SirModel.SourceRange(start, end);
            }
            origins.add(new SirModel.SourceOrigin(frontend, source, representation, reference, range));
        }
        if (origins.isEmpty()) {
            throw invalid("SIRJSON005_INVALID_PROVENANCE", path + ".provenance",
                "Provenance must contain at least one source origin.");
        }
        return new SirModel.Provenance(origins);
    }

    private SirModel.Position position(Object rawPosition, String path) {
        JsonObject position = object(rawPosition, path);
        checkKeys(position, path, "line", "column");
        int line = integer(required(position, "line", path), path + ".line");
        int column = integer(required(position, "column", path), path + ".column");
        if (line < 1 || column < 0) {
            throw invalid("SIRJSON005_INVALID_PROVENANCE", path,
                "Source positions require line >= 1 and column >= 0.");
        }
        return new SirModel.Position(line, column);
    }

    private void validateOptionalId(JsonObject object, String expected, String path) {
        if (object.values.containsKey("id")
            && !expected.equals(string(object.values.get("id"), path + ".id"))) {
            throw invalid("SIRJSON006_INVALID_ID", path + ".id",
                "Identity must be derived as '" + expected + "'.");
        }
    }

    private void requireTypeName(String name, String path) {
        if (!SirModel.isBuiltinType(name) && !TYPE_NAME.matcher(name).matches()) {
            throw invalid("SIRJSON007_INVALID_NAME", path,
                "Expected a VSpec type name or supported built-in type.");
        }
    }

    private void requireMatch(Pattern pattern, String value, String path, String description) {
        if (!pattern.matcher(value).matches()) {
            throw invalid("SIRJSON007_INVALID_NAME", path, "Invalid " + description + ".");
        }
    }

    private void checkKeys(JsonObject object, String path, String... allowedKeys) {
        for (String key : object.values.keySet()) {
            boolean allowed = false;
            for (String allowedKey : allowedKeys) {
                if (allowedKey.equals(key)) {
                    allowed = true;
                    break;
                }
            }
            if (!allowed) {
                throw invalid("SIRJSON008_UNKNOWN_PROPERTY", path + "." + key,
                    "Unknown property '" + key + "'.");
            }
        }
    }

    private Object required(JsonObject object, String key, String path) {
        if (!object.values.containsKey(key)) {
            throw invalid("SIRJSON009_MISSING_PROPERTY", path + "." + key,
                "Required property '" + key + "' is missing.");
        }
        return object.values.get(key);
    }

    private JsonObject object(Object value, String path) {
        if (!(value instanceof JsonObject)) {
            throw invalid("SIRJSON010_INVALID_SHAPE", path, "Expected a JSON object.");
        }
        return (JsonObject) value;
    }

    private List<Object> array(Object value, String path) {
        if (!(value instanceof List<?>)) {
            throw invalid("SIRJSON010_INVALID_SHAPE", path, "Expected a JSON array.");
        }
        return new ArrayList<Object>((List<?>) value);
    }

    private String string(Object value, String path) {
        if (!(value instanceof String)) {
            throw invalid("SIRJSON010_INVALID_SHAPE", path, "Expected a JSON string.");
        }
        return (String) value;
    }

    private int integer(Object value, String path) {
        if (!(value instanceof String)) {
            throw invalid("SIRJSON010_INVALID_SHAPE", path, "Expected an integer.");
        }
        try {
            return Integer.parseInt((String) value);
        } catch (NumberFormatException exception) {
            throw invalid("SIRJSON010_INVALID_SHAPE", path, "Expected an integer.");
        }
    }

    private SirJsonException invalid(String code, String path, String message) {
        return new SirJsonException(code, path, message);
    }

    private static final class JsonObject {
        private final Map<String, Object> values;
        private final int startLine;
        private final int startColumn;
        private final int endLine;
        private final int endColumn;

        private JsonObject(Map<String, Object> values, int startLine, int startColumn,
                           int endLine, int endColumn) {
            this.values = values;
            this.startLine = startLine;
            this.startColumn = startColumn;
            this.endLine = endLine;
            this.endColumn = endColumn;
        }
    }

    private static final class JsonErrorListener extends BaseErrorListener {
        @Override
        public void syntaxError(Recognizer<?, ?> recognizer, Object offendingSymbol, int line,
                               int charPositionInLine, String message, RecognitionException exception) {
            String detail = "Invalid JSON at " + line + ":" + charPositionInLine + ".";
            throw new SirJsonException("SIRJSON001_INVALID_JSON", "$", detail);
        }
    }

    public static final class SirJsonException extends IllegalArgumentException {
        private final String code;
        private final String path;

        private SirJsonException(String code, String path, String message) {
            super(message);
            this.code = code;
            this.path = path;
        }

        public String getCode() { return code; }
        public String getPath() { return path; }
    }
}
