package com.cdl.sir;

import com.cdl.Compiler;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import org.junit.Test;
import static org.junit.Assert.*;

public class SirVerticalSliceTest {
    private static final String BASELINE = "examples" + File.separator + "finance" + File.separator
        + "transfer-baseline.cdl";
    private static final String CURRENT = "examples" + File.separator + "finance" + File.separator
        + "transfer-current.cdl";

    @Test
    public void normalizesStableIdsTypedFieldsAndSourceProvenance() throws Exception {
        SirModel model = compile(CURRENT).sirAnalysis.getModel();

        assertEquals("0.2-experimental", SirModel.SCHEMA_VERSION);
        assertEquals("type/TRANSFER_REQUEST", findType(model, "TRANSFER_REQUEST").getId());
        SirModel.FieldDeclaration account = findField(model, "TRANSFER_REQUEST", "account");
        assertEquals("type/ACCOUNT", account.getType().getId());
        assertEquals(CURRENT, account.getProvenance().getSource());
        SirModel.SourceRange range = account.getProvenance().getOrigins().get(0).getRange();
        assertNotNull(range);
        assertTrue(range.getStart().getLine() > 0);
        assertTrue(range.getEnd().getLine() > 0);
    }

    @Test
    public void resolvesReferencesAndBuildsSemanticDependencies() throws Exception {
        SirAnalyzer.Analysis analysis = compile(CURRENT).sirAnalysis;

        assertEquals(Arrays.asList("type/TRANSFER_REQUEST/field/account",
            "type/TRANSFER_REQUEST/field/amount"), analysis.getDependencies()
            .get("type/TRANSFER_REQUEST"));
        assertEquals(Arrays.asList("type/ACCOUNT"), analysis.getDependencies()
            .get("type/TRANSFER_REQUEST/field/account"));
        assertEquals(Arrays.asList("rule/CHECK_ACCOUNT", "rule/CHECK_DAILY_LIMIT"),
            analysis.getDependencies().get("rule/CHECK_TRANSFER_LIMIT"));
    }

    @Test
    public void reportsUnresolvedReferencesUnknownTypesAndUnsupportedExpressions() throws Exception {
        SirAnalyzer.Analysis analysis = compile(CURRENT).sirAnalysis;
        Set<String> codes = diagnosticCodes(analysis);

        assertTrue(codes.contains("SIR002_UNRESOLVED_REFERENCE"));
        assertTrue(codes.contains("SIR003_UNKNOWN_TYPE"));
        assertTrue(codes.contains("SIR007_UNSUPPORTED"));
        assertTrue(analysis.hasErrors());
    }

    @Test
    public void detectsChangedRuleAndDirectAndTransitiveImpact() throws Exception {
        SirAnalyzer.Analysis before = compile(BASELINE).sirAnalysis;
        SirAnalyzer.Analysis after = compile(CURRENT).sirAnalysis;
        SirEvolution.Report report = new SirEvolution().compare(before, after);

        assertEquals(Arrays.asList("rule/CHECK_TRANSFER_LIMIT"), report.getChanged());
        assertEquals(Arrays.asList("rule/APPROVE_TRANSFER"), report.getImpact().getDirect());
        assertEquals(Arrays.asList("rule/EXECUTE_TRANSFER", "rule/RECORD_TRANSFER"),
            report.getImpact().getTransitive());
        assertFalse(report.getBaselineDiagnostics().isEmpty());
    }

    @Test
    public void detectsProhibitedCyclesAndMalformedReferenceLists() throws Exception {
        SirAnalyzer.Analysis cycle = compileSource(
            "rule RULE_A depends_on: [RULE_B] end\n"
                + "rule RULE_B depends_on: [RULE_A] end\n");
        SirAnalyzer.Analysis malformed = compileSource("rule RULE_A depends_on: RULE_B end\n");

        assertTrue(diagnosticCodes(cycle).contains("SIR005_PROHIBITED_CYCLE"));
        assertTrue(diagnosticCodes(malformed).contains("SIR006_INVALID_REFERENCE_LIST"));
    }

    @Test
    public void canonicalOutputAndDiagnosticsAreDeterministic() throws Exception {
        SirAnalyzer.Analysis first = compile(CURRENT).sirAnalysis;
        SirAnalyzer.Analysis second = compile(CURRENT).sirAnalysis;

        assertEquals(first.toCanonicalJson(), second.toCanonicalJson());
    }

    @Test
    public void preservesButDoesNotDiffUnsupportedConstraintTextAsSemantics() throws Exception {
        SirAnalyzer.Analysis before = compileSource(
            "type LIMIT end\n"
                + "type REQUEST amount: LIMIT where amount >= 1 end\n");
        SirAnalyzer.Analysis after = compileSource(
            "type LIMIT end\n"
                + "type REQUEST amount: LIMIT where amount >= 2 end\n");
        SirEvolution.Report report = new SirEvolution().compare(before, after);

        assertTrue(report.getChanged().isEmpty());
        assertTrue(report.getAnalysis().getModel().getUnsupported().stream()
            .anyMatch(item -> "constraint_expression".equals(item.getKind())));
    }

    @Test
    public void preservesParameterizedTypesAsExplicitlyUnsupported() throws Exception {
        SirAnalyzer.Analysis analysis = compileSource(
            "type CURRENCY end\n"
                + "type MONEY end\n"
                + "type REQUEST amount: MONEY(currency: CURRENCY) end\n");
        SirModel.FieldDeclaration amount = findField(analysis.getModel(), "REQUEST", "amount");

        assertTrue(amount.getType().isParameterized());
        assertTrue(analysis.getModel().getUnsupported().stream()
            .anyMatch(item -> "parameterized_type".equals(item.getKind())));
    }

    @Test
    public void semanticIdentitiesDoNotDependOnDeclarationOrder() throws Exception {
        String firstSource = "type MONEY end\n"
            + "type ALPHA value: MONEY end\n"
            + "type BETA owner: ALPHA end\n"
            + "rule RULE_A depends_on: [] end\n";
        String reorderedSource = "rule RULE_A depends_on: [] end\n"
            + "type BETA owner: ALPHA end\n"
            + "type ALPHA value: MONEY end\n"
            + "type MONEY end\n";
        SirModel first = compileSource(firstSource).getModel();
        SirModel reordered = compileSource(reorderedSource).getModel();

        assertEquals(semanticIds(first), semanticIds(reordered));
    }

    @Test
    public void semanticIdentitiesIgnoreFormattingAndSourcePath() throws Exception {
        SirModel first = compileSource("type ACCOUNT end\n"
            + "type TRANSFER_REQUEST account: ACCOUNT end\n").getModel();
        SirModel reformatted = compileSource("\n  type ACCOUNT\nend\n\n"
            + "type TRANSFER_REQUEST\n account : ACCOUNT\nend\n").getModel();

        assertEquals(semanticIds(first), semanticIds(reformatted));
    }

    @Test
    public void renameIsReportedAsRemovalAndAdditionWithoutGuessing() throws Exception {
        SirAnalyzer.Analysis before = compileSource(
            "type ACCOUNT end\n"
                + "type TRANSFER_REQUEST account: ACCOUNT end\n");
        SirAnalyzer.Analysis renamed = compileSource(
            "type CUSTOMER_ACCOUNT end\n"
                + "type TRANSFER_REQUEST account: CUSTOMER_ACCOUNT end\n"
                + "type LEGACY_ACCOUNT end\n");
        SirEvolution.Report report = new SirEvolution().compare(before, renamed);

        assertTrue(report.getRemoved().contains("type/ACCOUNT"));
        assertTrue(report.getAdded().contains("type/CUSTOMER_ACCOUNT"));
        assertTrue(report.getAdded().contains("type/LEGACY_ACCOUNT"));
        assertFalse(report.getChanged().contains("type/ACCOUNT"));
    }

    @Test
    public void duplicateIdentityIsAnErrorButDifferentKindsDoNotCollide() throws Exception {
        SirAnalyzer.Analysis duplicate = compileSource(
            "type ACCOUNT end\n"
                + "type ACCOUNT end\n");
        SirAnalyzer.Analysis differentKinds = compileSource(
            "type SHARED_NAME end\n"
                + "rule SHARED_NAME depends_on: [] end\n");
        SirAnalyzer.Analysis duplicateFields = compileSource(
            "type ACCOUNT id: ACCOUNT id: ACCOUNT end\n");

        assertTrue(diagnosticCodes(duplicate).contains("SIR001_DUPLICATE_ID"));
        assertFalse(diagnosticCodes(differentKinds).contains("SIR001_DUPLICATE_ID"));
        assertEquals("type/SHARED_NAME", differentKinds.getModel().getTypes().get(0).getId());
        assertEquals("rule/SHARED_NAME", differentKinds.getModel().getRules().get(0).getId());
        assertTrue(diagnosticCodes(duplicateFields).contains("SIR001_DUPLICATE_ID"));
    }

    @Test
    public void legacyCompilerAndAllOpenApiGoldenCasesRemainCompatible() throws Exception {
        for (int i = 1; i <= 10; i++) {
            String number = String.format("%02d", i);
            String caseDirectory = "ctk" + File.separator + "case" + number + File.separator;
            Compiler.Result result = Compiler.compile(caseDirectory + "cdl");
            String expected = new String(Files.readAllBytes(
                new File(caseDirectory + "openapi.yaml").toPath()), StandardCharsets.UTF_8);

            assertNotNull(result.program);
            assertNotNull(result.ir);
            assertNotNull(result.sirAnalysis);
            assertEquals("OpenAPI changed for CTK case " + number,
                expected.replace("\r\n", "\n"), result.openapi.replace("\r\n", "\n"));
        }
    }

    @Test
    public void vspecExtensionUsesTheExistingCompilerAndPreservesLegacyOutput() throws Exception {
        Path legacySource = Files.createTempFile("vspec-extension-", ".cdl");
        try {
            Files.write(legacySource, Files.readAllBytes(Path.of("sample.vspec")));
            Compiler.Result legacy = Compiler.compile(legacySource.toString());
            Compiler.Result vspec = Compiler.compile("sample.vspec");

            assertTrue(legacy.sirAnalysis.getModel().semanticallyEquals(vspec.sirAnalysis.getModel()));
            assertEquals(legacy.openapi, vspec.openapi);
        } finally {
            Files.deleteIfExists(legacySource);
        }
    }

    private Compiler.Result compile(String fileName) throws Exception {
        return Compiler.compile(fileName);
    }

    private SirAnalyzer.Analysis compileSource(String source) throws Exception {
        Path file = Files.createTempFile("cdl-sir-", ".cdl");
        try {
            Files.write(file, source.getBytes(StandardCharsets.UTF_8));
            return Compiler.compile(file.toString()).sirAnalysis;
        } finally {
            Files.deleteIfExists(file);
        }
    }

    private SirModel.TypeDeclaration findType(SirModel model, String name) {
        for (SirModel.TypeDeclaration type : model.getTypes()) {
            if (type.getName().equals(name)) {
                return type;
            }
        }
        fail("Missing type " + name);
        return null;
    }

    private SirModel.FieldDeclaration findField(SirModel model, String typeName, String fieldName) {
        for (SirModel.FieldDeclaration field : findType(model, typeName).getFields()) {
            if (field.getName().equals(fieldName)) {
                return field;
            }
        }
        fail("Missing field " + fieldName);
        return null;
    }

    private Set<String> diagnosticCodes(SirAnalyzer.Analysis analysis) {
        Set<String> codes = new HashSet<>();
        for (SirAnalyzer.Diagnostic diagnostic : analysis.getDiagnostics()) {
            codes.add(diagnostic.getCode());
        }
        return codes;
    }

    private Set<String> semanticIds(SirModel model) {
        Set<String> ids = new HashSet<>();
        for (SirModel.TypeDeclaration type : model.getTypes()) {
            ids.add(type.getId());
            for (SirModel.FieldDeclaration field : type.getFields()) {
                ids.add(field.getId());
            }
        }
        for (SirModel.RuleDeclaration rule : model.getRules()) {
            ids.add(rule.getId());
        }
        return ids;
    }
}
