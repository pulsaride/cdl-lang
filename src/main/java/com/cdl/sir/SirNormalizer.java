package com.cdl.sir;

import com.cdl.ast.Field;
import com.cdl.ast.Parameter;
import com.cdl.ast.Program;
import com.cdl.ast.Rule;
import com.cdl.ast.Statement;
import com.cdl.ast.TypeDefinition;
import com.cdl.ast.TypeReference;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

public final class SirNormalizer {
    private static final Pattern RULE_IDENTIFIER = Pattern.compile("[A-Z_][A-Z0-9_]*");

    public SirModel normalize(Program program, String sourceName) {
        List<SirModel.TypeDeclaration> types = new ArrayList<>();
        List<SirModel.RuleDeclaration> rules = new ArrayList<>();
        List<SirModel.UnsupportedConstruct> unsupported = new ArrayList<>();

        for (Statement statement : program.getStatements()) {
            if (statement instanceof TypeDefinition) {
                TypeDefinition definition = (TypeDefinition) statement;
                SirModel.Provenance provenance = provenance(sourceName, "types/" + definition.getId(),
                    statement.getSourceLine(), statement.getSourceColumn(),
                    statement.getSourceEndLine(), statement.getSourceEndColumn());
                List<SirModel.FieldDeclaration> fields = new ArrayList<>();
                for (Field field : definition.getFields()) {
                    SirModel.Provenance fieldProvenance = provenance(sourceName,
                        "types/" + definition.getId() + "/fields/" + field.getName(),
                        field.getSourceLine(), field.getSourceColumn(),
                        field.getSourceEndLine(), field.getSourceEndColumn());
                    SirModel.TypeReference type = normalizeTypeReference(field.getTypeRef());
                    String constraint = field.getConstraint() == null
                        ? null : field.getConstraint().getExpression();
                    fields.add(new SirModel.FieldDeclaration(definition.getId(), field.getName(), type,
                        constraint, fieldProvenance));

                    if (type.isParameterized()) {
                        unsupported.add(new SirModel.UnsupportedConstruct("SIR007_UNSUPPORTED",
                            SirModel.fieldId(definition.getId(), field.getName()), "parameterized_type",
                            renderTypeReference(field.getTypeRef()),
                            "Parameterized type semantics are preserved but not interpreted by this SIR increment.",
                            fieldProvenance));
                    }
                    if (constraint != null) {
                        unsupported.add(new SirModel.UnsupportedConstruct("SIR007_UNSUPPORTED",
                            SirModel.fieldId(definition.getId(), field.getName()), "constraint_expression",
                            constraint, "Constraint expressions are preserved but are not typed by this SIR increment.",
                            fieldProvenance));
                    }
                }
                types.add(new SirModel.TypeDeclaration(definition.getId(), fields, provenance));
            } else if (statement instanceof Rule) {
                Rule rule = (Rule) statement;
                SirModel.Provenance provenance = provenance(sourceName, "rules/" + rule.getId(),
                    statement.getSourceLine(), statement.getSourceColumn(),
                    statement.getSourceEndLine(), statement.getSourceEndColumn());
                List<SirModel.SemanticReference> references = new ArrayList<>();
                Map<String, Object> metadata = rule.getMeta();
                Object rawDependencies = metadata.get("depends_on");
                if (rawDependencies != null) {
                    DependencyParseResult parsed = parseDependencies(String.valueOf(rawDependencies));
                    if (parsed.valid) {
                        for (String targetName : parsed.names) {
                            references.add(new SirModel.SemanticReference(
                                SirModel.ruleId(targetName), provenance(sourceName,
                                    "rules/" + rule.getId() + "/dependsOn/" + targetName,
                                    statement.getSourceLine(), statement.getSourceColumn(),
                                    statement.getSourceEndLine(), statement.getSourceEndColumn())));
                        }
                    } else {
                        unsupported.add(new SirModel.UnsupportedConstruct("SIR006_INVALID_REFERENCE_LIST",
                            SirModel.ruleId(rule.getId()), "depends_on",
                            String.valueOf(rawDependencies),
                            "Expected a bracketed list of VSpec rule identifiers, for example [RULE_A, RULE_B].",
                            provenance));
                    }
                }

                List<String> metadataKeys = new ArrayList<>(metadata.keySet());
                Collections.sort(metadataKeys);
                for (String key : metadataKeys) {
                    if (!"depends_on".equals(key)) {
                        unsupported.add(new SirModel.UnsupportedConstruct("SIR007_UNSUPPORTED",
                            SirModel.ruleId(rule.getId()), "rule_metadata:" + key,
                            String.valueOf(metadata.get(key)),
                            "Rule metadata is preserved but is not part of the supported semantic subset.",
                            provenance));
                    }
                }
                rules.add(new SirModel.RuleDeclaration(rule.getId(), references, provenance));
            } else {
                SirModel.Provenance provenance = provenance(sourceName,
                    "statements/" + statement.getId(), statement.getSourceLine(), statement.getSourceColumn(),
                    statement.getSourceEndLine(), statement.getSourceEndColumn());
                String rawSource = statement.getRawSource() == null ? "" : statement.getRawSource();
                unsupported.add(new SirModel.UnsupportedConstruct("SIR007_UNSUPPORTED",
                    statement.getClass().getSimpleName().toLowerCase() + "/" + statement.getId(),
                    statement.getClass().getSimpleName(), rawSource,
                    "This source construct is preserved but is not normalized by the SIR experiment.",
                    provenance));
            }
        }

        return new SirModel(types, rules, unsupported);
    }

    private SirModel.TypeReference normalizeTypeReference(TypeReference typeReference) {
        String name = typeReference.getName();
        String id = SirModel.isBuiltinType(name) ? SirModel.builtinId(name) : SirModel.typeId(name);
        List<String> arguments = new ArrayList<>();
        if (typeReference.isParameterized()) {
            for (Parameter parameter : typeReference.getParameters()) {
                arguments.add(parameter.getName() + ":" + renderTypeReference(parameter.getTypeRef()));
            }
        }
        return new SirModel.TypeReference(id, name, arguments);
    }

    private String renderTypeReference(TypeReference typeReference) {
        StringBuilder rendered = new StringBuilder(typeReference.getName());
        if (typeReference.isParameterized()) {
            rendered.append('(');
            for (int i = 0; i < typeReference.getParameters().size(); i++) {
                if (i > 0) {
                    rendered.append(',');
                }
                Parameter parameter = typeReference.getParameters().get(i);
                rendered.append(parameter.getName()).append(':')
                    .append(renderTypeReference(parameter.getTypeRef()));
            }
            rendered.append(')');
        }
        return rendered.toString();
    }

    private SirModel.Provenance provenance(String sourceName, String declarationReference,
                                           int line, int column, int endLine, int endColumn) {
        SirModel.SourceRange range = line > 0 && endLine > 0
            ? new SirModel.SourceRange(new SirModel.Position(line, column),
                new SirModel.Position(endLine, endColumn))
            : null;
        SirModel.SourceOrigin origin = new SirModel.SourceOrigin("cdl",
            sourceName == null ? "" : sourceName, "native-cdl",
            declarationReference, range);
        return new SirModel.Provenance(Collections.singletonList(origin));
    }

    private DependencyParseResult parseDependencies(String rawValue) {
        String value = rawValue.trim();
        if (value.length() < 2 || value.charAt(0) != '[' || value.charAt(value.length() - 1) != ']') {
            return DependencyParseResult.invalid();
        }

        String contents = value.substring(1, value.length() - 1).trim();
        if (contents.isEmpty()) {
            return DependencyParseResult.valid(Collections.<String>emptyList());
        }

        List<String> names = new ArrayList<>();
        for (String item : contents.split(",", -1)) {
            String name = item.trim();
            if (name.length() >= 2 && name.charAt(0) == '"' && name.charAt(name.length() - 1) == '"') {
                name = name.substring(1, name.length() - 1);
            }
            if (!RULE_IDENTIFIER.matcher(name).matches()) {
                return DependencyParseResult.invalid();
            }
            names.add(name);
        }
        return DependencyParseResult.valid(names);
    }

    private static final class DependencyParseResult {
        private final boolean valid;
        private final List<String> names;

        private DependencyParseResult(boolean valid, List<String> names) {
            this.valid = valid;
            this.names = names;
        }

        private static DependencyParseResult valid(List<String> names) {
            return new DependencyParseResult(true, names);
        }

        private static DependencyParseResult invalid() {
            return new DependencyParseResult(false, Collections.<String>emptyList());
        }
    }
}
