# API Reference

## CLI Commands

### cdl build

Parse CDL to IR.

```bash
cdl build <input.cdl>
```

### cdl gen openapi

Generate OpenAPI spec.

```bash
cdl gen openapi -i <input.cdl> -o <output.yaml>
```

### cdl fmt

Format CDL file.

```bash
cdl fmt <input.cdl>
```

### cdl lint

Lint for errors.

```bash
cdl lint <input.cdl>
```

### cdl analyze (experimental)

Emit deterministic JSON for the supported SIR 0.1 prototype. With `--against`, compare the input model to a baseline and include direct and transitive impact.

```bash
cdl analyze <input.cdl> [--against <baseline.cdl>]
```

The command exits with status 2 when the supported semantic subset has errors. The model is not a public SIR v1 contract; unsupported constructs are retained and reported rather than interpreted.

## Java API

### Compiler

```java
import com.cdl.Compiler;

Compiler.Result result = Compiler.compile("file.cdl");
String openapi = result.openapi;
```

`Compiler.Result` exposes `program`, `symbolTable`, `typeChecker`, `ir`, `openapi`, `rego` and the experimental `sirAnalysis`. This remains a Java compatibility facade, not a published stable semantic API.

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
