package com.cdl.sir;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

public final class SirEvolution {
    public Report compare(SirAnalyzer.Analysis before, SirAnalyzer.Analysis after) {
        Map<String, String> beforeSemantics = semanticObjects(before.getModel());
        Map<String, String> afterSemantics = semanticObjects(after.getModel());
        Set<String> allIds = new TreeSet<>();
        allIds.addAll(beforeSemantics.keySet());
        allIds.addAll(afterSemantics.keySet());

        List<String> added = new ArrayList<>();
        List<String> removed = new ArrayList<>();
        List<String> changed = new ArrayList<>();
        Set<String> changedIds = new TreeSet<>();
        for (String id : allIds) {
            if (!beforeSemantics.containsKey(id)) {
                added.add(id);
                changedIds.add(id);
            } else if (!afterSemantics.containsKey(id)) {
                removed.add(id);
                changedIds.add(id);
            } else if (!beforeSemantics.get(id).equals(afterSemantics.get(id))) {
                changed.add(id);
                changedIds.add(id);
            }
        }

        Impact impact = analyzeImpact(before.getDependencies(), after.getDependencies(), changedIds);
        return new Report(after, before.getDiagnostics(), added, removed, changed, impact);
    }

    private Map<String, String> semanticObjects(SirModel model) {
        Map<String, String> objects = new TreeMap<>();
        for (SirModel.TypeDeclaration type : model.getTypes()) {
            StringBuilder typeSignature = new StringBuilder("type:");
            for (SirModel.FieldDeclaration field : type.getFields()) {
                typeSignature.append(field.getId()).append('=')
                    .append(field.getType().getId()).append(';');
                objects.put(field.getId(), "field:" + field.getType().getId());
            }
            objects.put(type.getId(), typeSignature.toString());
        }
        for (SirModel.RuleDeclaration rule : model.getRules()) {
            List<String> targets = new ArrayList<>();
            for (SirModel.SemanticReference reference : rule.getReferences()) {
                targets.add(reference.getTargetId());
            }
            Collections.sort(targets);
            objects.put(rule.getId(), "rule:" + String.join(",", targets));
        }
        return objects;
    }

    private Impact analyzeImpact(Map<String, List<String>> before, Map<String, List<String>> after,
                                 Set<String> changedIds) {
        Map<String, Set<String>> reverseDependencies = new TreeMap<>();
        addReverseDependencies(before, reverseDependencies);
        addReverseDependencies(after, reverseDependencies);

        Set<String> direct = new TreeSet<>();
        for (String changedId : changedIds) {
            direct.addAll(reverseDependencies.getOrDefault(changedId, Collections.<String>emptySet()));
        }
        direct.removeAll(changedIds);

        Set<String> transitive = new TreeSet<>();
        Deque<String> pending = new ArrayDeque<>(direct);
        Set<String> visited = new TreeSet<>(direct);
        while (!pending.isEmpty()) {
            String current = pending.removeFirst();
            for (String dependent : reverseDependencies.getOrDefault(current, Collections.<String>emptySet())) {
                if (!changedIds.contains(dependent) && visited.add(dependent)) {
                    transitive.add(dependent);
                    pending.addLast(dependent);
                }
            }
        }
        transitive.removeAll(direct);
        return new Impact(new ArrayList<>(direct), new ArrayList<>(transitive));
    }

    private void addReverseDependencies(Map<String, List<String>> dependencies,
                                        Map<String, Set<String>> reverseDependencies) {
        for (Map.Entry<String, List<String>> entry : dependencies.entrySet()) {
            for (String target : entry.getValue()) {
                reverseDependencies.computeIfAbsent(target, key -> new TreeSet<>()).add(entry.getKey());
            }
        }
    }

    public static final class Report {
        private final SirAnalyzer.Analysis analysis;
        private final List<SirAnalyzer.Diagnostic> baselineDiagnostics;
        private final List<String> added;
        private final List<String> removed;
        private final List<String> changed;
        private final Impact impact;

        Report(SirAnalyzer.Analysis analysis, List<SirAnalyzer.Diagnostic> baselineDiagnostics,
               List<String> added, List<String> removed, List<String> changed, Impact impact) {
            this.analysis = analysis;
            this.baselineDiagnostics = Collections.unmodifiableList(new ArrayList<>(baselineDiagnostics));
            this.added = Collections.unmodifiableList(new ArrayList<>(added));
            this.removed = Collections.unmodifiableList(new ArrayList<>(removed));
            this.changed = Collections.unmodifiableList(new ArrayList<>(changed));
            this.impact = impact;
        }

        public SirAnalyzer.Analysis getAnalysis() { return analysis; }
        public List<SirAnalyzer.Diagnostic> getBaselineDiagnostics() { return baselineDiagnostics; }
        public List<String> getAdded() { return added; }
        public List<String> getRemoved() { return removed; }
        public List<String> getChanged() { return changed; }
        public Impact getImpact() { return impact; }

        public String toCanonicalJson() {
            StringBuilder json = new StringBuilder("{\"analysis\":");
            json.append(analysis.toCanonicalJson());
            json.append(",\"baselineDiagnostics\":[");
            for (int i = 0; i < baselineDiagnostics.size(); i++) {
                if (i > 0) {
                    json.append(',');
                }
                SirAnalyzer.Diagnostic diagnostic = baselineDiagnostics.get(i);
                json.append("{\"code\":").append(SirModel.quote(diagnostic.getCode()));
                json.append(",\"severity\":").append(SirModel.quote(diagnostic.getSeverity().name()));
                json.append(",\"nodeId\":").append(SirModel.quote(diagnostic.getNodeId()));
                json.append(",\"message\":").append(SirModel.quote(diagnostic.getMessage()));
                json.append(",\"provenance\":{")
                    .append("\"source\":").append(SirModel.quote(diagnostic.getProvenance().getSource()))
                    .append(",\"line\":").append(diagnostic.getProvenance().getLine())
                    .append(",\"column\":").append(diagnostic.getProvenance().getColumn()).append("}}");
            }
            json.append(']');
            json.append(",\"diff\":{\"added\":");
            appendStrings(json, added);
            json.append(",\"removed\":");
            appendStrings(json, removed);
            json.append(",\"changed\":");
            appendStrings(json, changed);
            json.append("},\"impact\":{\"direct\":");
            appendStrings(json, impact.direct);
            json.append(",\"transitive\":");
            appendStrings(json, impact.transitive);
            return json.append("}}").toString();
        }

        private void appendStrings(StringBuilder json, List<String> values) {
            json.append('[');
            for (int i = 0; i < values.size(); i++) {
                if (i > 0) {
                    json.append(',');
                }
                json.append(SirModel.quote(values.get(i)));
            }
            json.append(']');
        }
    }

    public static final class Impact {
        private final List<String> direct;
        private final List<String> transitive;

        Impact(List<String> direct, List<String> transitive) {
            this.direct = Collections.unmodifiableList(new ArrayList<>(direct));
            this.transitive = Collections.unmodifiableList(new ArrayList<>(transitive));
        }

        public List<String> getDirect() { return direct; }
        public List<String> getTransitive() { return transitive; }
    }
}
