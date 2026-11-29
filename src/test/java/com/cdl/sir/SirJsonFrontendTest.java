package com.cdl.sir;

import com.cdl.Compiler;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;

public class SirJsonFrontendTest {
    private static final String JSON_BASELINE = "examples" + File.separator + "finance" + File.separator
        + "transfer-baseline.json";
    private static final String JSON_CURRENT = "examples" + File.separator + "finance" + File.separator
        + "transfer-current.json";
    private static final String CDL_BASELINE = "examples" + File.separator + "finance" + File.separator
        + "transfer-baseline.cdl";
    private static final String CDL_CURRENT = "examples" + File.separator + "finance" + File.separator
        + "transfer-current.cdl";

    @Test
    public void nativeCdlAndStructuredJsonProduceEquivalentSupportedSemantics() throws Exception {
        SirAnalyzer.Analysis cdl = Compiler.compile(CDL_CURRENT).sirAnalysis;
        SirAnalyzer.Analysis json = analyzeJson(JSON_CURRENT);

        assertTrue(cdl.getModel().semanticallyEquals(json.getModel()));
        assertEquals(cdl.getDependencies(), json.getDependencies());
        assertEquals(diagnosticSummary(cdl), diagnosticSummary(json));
    }

    @Test
    public void semanticChangeAndImpactMatchAcrossFrontends() throws Exception {
        SirEvolution.Report cdl = new SirEvolution().compare(
            Compiler.compile(CDL_BASELINE).sirAnalysis, Compiler.compile(CDL_CURRENT).sirAnalysis);
        SirEvolution.Report json = new SirEvolution().compare(
            analyzeJson(JSON_BASELINE), analyzeJson(JSON_CURRENT));

        assertEquals(cdl.getAdded(), json.getAdded());
        assertEquals(cdl.getRemoved(), json.getRemoved());
        assertEquals(cdl.getChanged(), json.getChanged());
        assertEquals(cdl.getImpact().getDirect(), json.getImpact().getDirect());
        assertEquals(cdl.getImpact().getTransitive(), json.getImpact().getTransitive());
    }

    @Test
    public void canonicalSerializationRoundTripsWithProvenance() throws Exception {
        SirModel model = parseJson(JSON_CURRENT);
        String canonical = model.toCanonicalJson();
        SirModel restored = new SirJsonFrontend().parse(canonical, "ignored-on-import.json");

        assertEquals(model, restored);
        assertEquals(canonical, restored.toCanonicalJson());
        assertTrue(model.semanticallyEquals(restored));
    }

    @Test
    public void sourceChangesAffectFullSerializationButNotSemanticProjection() throws Exception {
        SirModel model = parseJson(JSON_CURRENT);
        String json = new String(Files.readAllBytes(new File(JSON_CURRENT).toPath()), StandardCharsets.UTF_8);
        SirModel otherSource = new SirJsonFrontend().parse(json, "renamed-source.json");

        assertNotEquals(model.toCanonicalJson(), otherSource.toCanonicalJson());
        assertEquals(model.toSemanticCanonicalJson(), otherSource.toSemanticCanonicalJson());
    }

    @Test
    public void provenanceWithoutExplicitRangeUsesTheActualJsonObjectRange() throws Exception {
        SirModel model = new SirJsonFrontend().parse(
            "{\"schemaVersion\":\"0.2-experimental\",\"types\":[{\"name\":\"ACCOUNT\",\"fields\":[]}],"
                + "\"rules\":[]}", "memory.json");
        SirModel.SourceRange range = model.getTypes().get(0).getProvenance().getOrigins().get(0).getRange();

        assertEquals("json", model.getTypes().get(0).getProvenance().getOrigins().get(0).getFrontend());
        assertNotNull(range);
        assertEquals(1, range.getStart().getLine());
        assertTrue(range.getEnd().getColumn() > range.getStart().getColumn());
    }

    @Test
    public void preservesMultipleOriginsAndExplicitlyUnavailableRanges() {
        String json = "{\"schemaVersion\":\"0.2-experimental\",\"types\":[{\"name\":\"ACCOUNT\","
            + "\"fields\":[],\"provenance\":["
            + "{\"frontend\":\"json\",\"source\":\"b.json\",\"sourceRepresentation\":\"structured-json\","
            + "\"declarationReference\":\"types/ACCOUNT\",\"range\":null},"
            + "{\"frontend\":\"json\",\"source\":\"a.json\",\"sourceRepresentation\":\"structured-json\","
            + "\"declarationReference\":\"types/ACCOUNT\",\"range\":null}]}],\"rules\":[]}";
        SirModel model = new SirJsonFrontend().parse(json, "combined.json");
        SirModel.Provenance provenance = model.getTypes().get(0).getProvenance();

        assertEquals(2, provenance.getOrigins().size());
        assertEquals("a.json", provenance.getOrigins().get(0).getSource());
        assertNull(provenance.getOrigins().get(0).getRange());
        assertEquals(model, new SirJsonFrontend().parse(model.toCanonicalJson(), "ignored.json"));
    }

    @Test
    public void semanticCanonicalizationIgnoresDeclarationOrderAndFormatting() {
        SirJsonFrontend frontend = new SirJsonFrontend();
        SirModel ordered = frontend.parse("{\"schemaVersion\":\"0.2-experimental\","
            + "\"types\":[{\"name\":\"ACCOUNT\",\"fields\":[]},{\"name\":\"MONEY\",\"fields\":[]}],"
            + "\"rules\":[]}", "ordered.json");
        SirModel reordered = frontend.parse("{\n \"schemaVersion\":\"0.2-experimental\","
            + "\"types\":[ {\"name\":\"MONEY\",\"fields\":[]}, {\"name\":\"ACCOUNT\",\"fields\":[]} ],"
            + "\"rules\":[]}", "reordered.json");

        assertEquals(ordered.toSemanticCanonicalJson(), reordered.toSemanticCanonicalJson());
    }

    @Test
    public void rejectsUnknownFieldsDuplicatePropertiesWrongIdsAndUnsupportedVersions() {
        assertJsonError("{\"schemaVersion\":\"0.2-experimental\",\"types\":[],\"rules\":[],\"extra\":1}",
            "SIRJSON008_UNKNOWN_PROPERTY");
        assertJsonError("{\"schemaVersion\":\"0.2-experimental\",\"schemaVersion\":\"0.2-experimental\","
            + "\"types\":[],\"rules\":[]}", "SIRJSON003_DUPLICATE_PROPERTY");
        assertJsonError("{\"schemaVersion\":\"0.2-experimental\",\"types\":[{\"id\":\"type/OTHER\","
            + "\"name\":\"ACCOUNT\",\"fields\":[]}],\"rules\":[]}", "SIRJSON006_INVALID_ID");
        assertJsonError("{\"schemaVersion\":\"0.1-experimental\",\"types\":[],\"rules\":[]}",
            "SIRJSON002_UNSUPPORTED_VERSION");
        assertJsonError("{\"schemaVersion\":\"0.2-experimental\",\"types\":[],\"rules\":[]",
            "SIRJSON001_INVALID_JSON");
    }

    private SirAnalyzer.Analysis analyzeJson(String path) throws Exception {
        return new SirAnalyzer().analyze(parseJson(path));
    }

    private SirModel parseJson(String path) throws Exception {
        String json = new String(Files.readAllBytes(new File(path).toPath()), StandardCharsets.UTF_8);
        return new SirJsonFrontend().parse(json, path);
    }

    private List<String> diagnosticSummary(SirAnalyzer.Analysis analysis) {
        List<String> result = new ArrayList<>();
        for (SirAnalyzer.Diagnostic diagnostic : analysis.getDiagnostics()) {
            result.add(diagnostic.getCode() + "|" + diagnostic.getNodeId() + "|" + diagnostic.getMessage());
        }
        return result;
    }

    private void assertJsonError(String json, String expectedCode) {
        try {
            new SirJsonFrontend().parse(json, "test.json");
            fail("Expected " + expectedCode);
        } catch (SirJsonFrontend.SirJsonException exception) {
            assertEquals(expectedCode, exception.getCode());
        }
    }
}
