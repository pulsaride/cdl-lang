package com.cdl.sir;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

public final class SirAnalyzer {
    public Analysis analyze(SirModel model) {
        List<Diagnostic> diagnostics = new ArrayList<>();
        for (SirModel.UnsupportedConstruct item : model.getUnsupported()) {
            Severity severity = "SIR006_INVALID_REFERENCE_LIST".equals(item.getCode())
                ? Severity.ERROR : Severity.WARNING;
            diagnostics.add(new Diagnostic(item.getCode(), severity, item.getOwnerId(),
                item.getReason(), item.getProvenance()));
        }

        Map<String, SirModel.TypeDeclaration> typesById = new TreeMap<>();
        Map<String, SirModel.RuleDeclaration> rulesById = new TreeMap<>();
        Map<String, SirModel.Provenance> provenanceById = new TreeMap<>();
        Set<String> allIds = new HashSet<>();
        for (SirModel.TypeDeclaration type : model.getTypes()) {
            if (!allIds.add(type.getId())) {
                diagnostics.add(error("SIR001_DUPLICATE_ID", type.getId(),
                    "Duplicate semantic identity: " + type.getId(), type.getProvenance()));
            } else {
                typesById.put(type.getId(), type);
                provenanceById.put(type.getId(), type.getProvenance());
            }
        }
        for (SirModel.RuleDeclaration rule : model.getRules()) {
            if (!allIds.add(rule.getId())) {
                diagnostics.add(error("SIR001_DUPLICATE_ID", rule.getId(),
                    "Duplicate semantic identity: " + rule.getId(), rule.getProvenance()));
            } else {
                rulesById.put(rule.getId(), rule);
                provenanceById.put(rule.getId(), rule.getProvenance());
            }
        }

        Map<String, List<String>> dependencies = new TreeMap<>();
        for (String id : typesById.keySet()) {
            dependencies.put(id, new ArrayList<String>());
        }
        for (String id : rulesById.keySet()) {
            dependencies.put(id, new ArrayList<String>());
        }

        for (SirModel.TypeDeclaration type : model.getTypes()) {
            if (!typesById.containsKey(type.getId()) || typesById.get(type.getId()) != type) {
                continue;
            }
            Set<String> fieldIds = new HashSet<>();
            for (SirModel.FieldDeclaration field : type.getFields()) {
                if (!fieldIds.add(field.getId()) || !allIds.add(field.getId())) {
                    diagnostics.add(error("SIR001_DUPLICATE_ID", field.getId(),
                        "Duplicate semantic identity: " + field.getId(), field.getProvenance()));
                    continue;
                }
                dependencies.put(field.getId(), new ArrayList<String>());
                provenanceById.put(field.getId(), field.getProvenance());
                dependencies.get(type.getId()).add(field.getId());

                SirModel.TypeReference reference = field.getType();
                if (SirModel.isBuiltinType(reference.getName())) {
                    dependencies.putIfAbsent(reference.getId(), new ArrayList<String>());
                    dependencies.get(field.getId()).add(reference.getId());
                } else if (typesById.containsKey(reference.getId())) {
                    dependencies.get(field.getId()).add(reference.getId());
                } else {
                    diagnostics.add(error("SIR003_UNKNOWN_TYPE", field.getId(),
                        "Type '" + reference.getName() + "' is not declared in the supported CDL type set.",
                        field.getProvenance()));
                }
            }
        }

        for (SirModel.RuleDeclaration rule : model.getRules()) {
            if (!rulesById.containsKey(rule.getId()) || rulesById.get(rule.getId()) != rule) {
                continue;
            }
            Set<String> targets = new HashSet<>();
            for (SirModel.SemanticReference reference : rule.getReferences()) {
                if (!targets.add(reference.getTargetId())) {
                    diagnostics.add(error("SIR008_DUPLICATE_REFERENCE", rule.getId(),
                        "Duplicate rule dependency: " + reference.getTargetId(), reference.getProvenance()));
                } else if (!rulesById.containsKey(reference.getTargetId())) {
                    diagnostics.add(error("SIR002_UNRESOLVED_REFERENCE", rule.getId(),
                        "Rule reference '" + reference.getTargetId() + "' cannot be resolved.",
                        reference.getProvenance()));
                } else {
                    dependencies.get(rule.getId()).add(reference.getTargetId());
                }
            }
        }

        sortDependencies(dependencies);
        findCycles(dependencies, provenanceById, diagnostics);
        diagnostics.sort(Comparator
            .comparing((Diagnostic diagnostic) -> diagnostic.provenance.getSource())
            .thenComparingInt(diagnostic -> diagnostic.provenance.getLine())
            .thenComparingInt(diagnostic -> diagnostic.provenance.getColumn())
            .thenComparing(Diagnostic::getCode)
            .thenComparing(Diagnostic::getNodeId)
            .thenComparing(Diagnostic::getMessage));

        return new Analysis(model, dependencies, diagnostics);
    }

    private Diagnostic error(String code, String nodeId, String message, SirModel.Provenance provenance) {
        return new Diagnostic(code, Severity.ERROR, nodeId, message, provenance);
    }

    private void sortDependencies(Map<String, List<String>> dependencies) {
        for (Map.Entry<String, List<String>> entry : dependencies.entrySet()) {
            Collections.sort(entry.getValue());
        }
    }

    private void findCycles(Map<String, List<String>> dependencies,
                            Map<String, SirModel.Provenance> provenanceById,
                            List<Diagnostic> diagnostics) {
        Map<String, Integer> colors = new HashMap<>();
        List<String> path = new ArrayList<>();
        for (String node : dependencies.keySet()) {
            if (!colors.containsKey(node)) {
                visit(node, dependencies, colors, provenanceById, path, diagnostics);
            }
        }
    }

    private void visit(String node, Map<String, List<String>> dependencies, Map<String, Integer> colors,
                       Map<String, SirModel.Provenance> provenanceById, List<String> path,
                       List<Diagnostic> diagnostics) {
        colors.put(node, 1);
        path.add(node);
        for (String target : dependencies.getOrDefault(node, Collections.<String>emptyList())) {
            if (!dependencies.containsKey(target)) {
                continue;
            }
            Integer targetColor = colors.get(target);
            if (targetColor == null) {
                visit(target, dependencies, colors, provenanceById, path, diagnostics);
            } else if (targetColor == 1) {
                int start = path.indexOf(target);
                List<String> cycle = new ArrayList<>(path.subList(start, path.size()));
                cycle.add(target);
                diagnostics.add(error("SIR005_PROHIBITED_CYCLE", node,
                    "Prohibited dependency cycle: " + String.join(" -> ", cycle),
                    provenanceById.get(node)));
            }
        }
        path.remove(path.size() - 1);
        colors.put(node, 2);
    }

    public enum Severity {
        ERROR,
        WARNING
    }

    public static final class Diagnostic {
        private final String code;
        private final Severity severity;
        private final String nodeId;
        private final String message;
        private final SirModel.Provenance provenance;

        Diagnostic(String code, Severity severity, String nodeId, String message,
                   SirModel.Provenance provenance) {
            this.code = code;
            this.severity = severity;
            this.nodeId = nodeId;
            this.message = message;
            this.provenance = provenance;
        }

        public String getCode() { return code; }
        public Severity getSeverity() { return severity; }
        public String getNodeId() { return nodeId; }
        public String getMessage() { return message; }
        public SirModel.Provenance getProvenance() { return provenance; }
    }

    public static final class Analysis {
        private final SirModel model;
        private final Map<String, List<String>> dependencies;
        private final List<Diagnostic> diagnostics;

        Analysis(SirModel model, Map<String, List<String>> dependencies, List<Diagnostic> diagnostics) {
            this.model = model;
            Map<String, List<String>> graphCopy = new LinkedHashMap<>();
            for (Map.Entry<String, List<String>> entry : dependencies.entrySet()) {
                graphCopy.put(entry.getKey(), Collections.unmodifiableList(new ArrayList<>(entry.getValue())));
            }
            this.dependencies = Collections.unmodifiableMap(graphCopy);
            this.diagnostics = Collections.unmodifiableList(new ArrayList<>(diagnostics));
        }

        public SirModel getModel() { return model; }
        public Map<String, List<String>> getDependencies() { return dependencies; }
        public List<Diagnostic> getDiagnostics() { return diagnostics; }

        public boolean hasErrors() {
            for (Diagnostic diagnostic : diagnostics) {
                if (diagnostic.severity == Severity.ERROR) {
                    return true;
                }
            }
            return false;
        }

        public String toCanonicalJson() {
            StringBuilder json = new StringBuilder();
            json.append("{\"model\":").append(model.toCanonicalJson());
            json.append(",\"dependencies\":{");
            int index = 0;
            for (Map.Entry<String, List<String>> entry : dependencies.entrySet()) {
                if (index++ > 0) {
                    json.append(',');
                }
                json.append(SirModel.quote(entry.getKey())).append(":[");
                for (int i = 0; i < entry.getValue().size(); i++) {
                    if (i > 0) {
                        json.append(',');
                    }
                    json.append(SirModel.quote(entry.getValue().get(i)));
                }
                json.append(']');
            }
            json.append("},\"diagnostics\":[");
            for (int i = 0; i < diagnostics.size(); i++) {
                if (i > 0) {
                    json.append(',');
                }
                Diagnostic diagnostic = diagnostics.get(i);
                json.append("{\"code\":").append(SirModel.quote(diagnostic.code));
                json.append(",\"severity\":").append(SirModel.quote(diagnostic.severity.name()));
                json.append(",\"nodeId\":").append(SirModel.quote(diagnostic.nodeId));
                json.append(",\"message\":").append(SirModel.quote(diagnostic.message));
                json.append(",\"provenance\":{")
                    .append("\"source\":").append(SirModel.quote(diagnostic.provenance.getSource()))
                    .append(",\"line\":").append(diagnostic.provenance.getLine())
                    .append(",\"column\":").append(diagnostic.provenance.getColumn()).append("}}");
            }
            return json.append("]}").toString();
        }
    }
}
