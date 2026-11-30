# VSpec Compiler API

The installed launcher is currently `cdl-lang`; that legacy executable name remains for compatibility while the product identity transitions to VSpec. Both `.vspec` and `.cdl` source extensions are accepted by the existing compiler pipeline.

## CLI Commands

### Build and parse

```bash
cdl-lang build <input.vspec|input.cdl>
```

### Generate OpenAPI

```bash
cdl-lang gen openapi -i <input.vspec|input.cdl> -o <output.yaml>
```

### Format

```bash
cdl-lang fmt <input.vspec|input.cdl>
```

### Lint

```bash
cdl-lang lint <input.vspec|input.cdl>
```

### Analyze (experimental)

Emit deterministic JSON for the supported SIR 0.2 prototype from VSpec source or structured JSON. With `--against`, compare the input model to a baseline and include direct and transitive impact.

```bash
cdl-lang analyze <input.vspec|input.cdl|input.json> [--against <baseline.vspec|baseline.cdl|baseline.json>]
```

The command exits with status 2 when the supported semantic subset has errors. The model is not a public SIR v1 contract; unsupported constructs are retained and reported rather than interpreted. JSON documents must use schema version `0.2-experimental`; unknown properties and mismatched supplied identities are rejected.

## Java API

### Compiler

```java
import com.cdl.Compiler;

Compiler.Result result = Compiler.compile("file.vspec");
String openapi = result.openapi;
```

`Compiler.Result` exposes `program`, `symbolTable`, `typeChecker`, `ir`, `openapi`, `rego` and the experimental `sirAnalysis`. This remains a Java compatibility facade under the historical `com.cdl` package, not a published stable semantic API.

The experimental JSON frontend can be called independently:

```java
import com.cdl.sir.SirJsonFrontend;
import com.cdl.sir.SirAnalyzer;

SirJsonFrontend frontend = new SirJsonFrontend();
SirAnalyzer.Analysis analysis = new SirAnalyzer().analyze(frontend.parse(json, "model.json"));
String canonicalDocument = analysis.getModel().toCanonicalJson();
String semanticProjection = analysis.getModel().toSemanticCanonicalJson();
```

`toCanonicalJson()` retains sorted provenance; `toSemanticCanonicalJson()` excludes provenance and unsupported payloads for supported-subset equivalence. Passing the canonical document back to `SirJsonFrontend.parse` provides deserialization and round-trip behavior.

### Backends

```java
import com.cdl.backends.OpenAPIGenerator;
import com.cdl.backends.RegoGenerator;
import com.cdl.ir.IR;

String openapi = OpenAPIGenerator.generate(ir);
String rego = RegoGenerator.generate(ir);
```

- OpenAPI: limited but exercised by CTK.
- Rego: experimental method/path allow-rule placeholder.

## Error Codes

- E001: Duplicate ID
- E002: Invalid type

## Exit behavior

The CLI uses process exit codes for explicit argument, I/O and selected lint failures. Because parser recovery is not propagated consistently, callers must also inspect stderr when integrating validation into CI.

## Planned CLI

`validate`, standalone `diff`, `impact`, `dependencies`, `context`, `trace`, `verify`, `coverage`, and `evaluate` remain roadmap commands. `analyze` provides only the bounded experimental SIR report described above.

See [Diagnostics](diagnostics.md) for the current error model.
See the [CDL-to-VSpec migration note](CDL-TO-VSPEC-MIGRATION.md) for retained launcher and API identifiers.
