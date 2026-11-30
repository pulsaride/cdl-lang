# Compiler Architecture

## Verified v0.6 pipeline

```mermaid
flowchart LR
    S[VSpec source] --> P[ANTLR parser]
    P --> A[AST builder]
    A --> Y[Symbol table]
    A --> T[Limited type checker]
    A --> I[Internal IR]
    I --> O[OpenAPI text]
    I --> R[Placeholder Rego]
```

The current implementation is intentionally small:

- `Compiler.java` parses, builds an AST, runs the symbol and type components, creates an internal IR, then renders OpenAPI and Rego strings.
- `SymbolTable` stores top-level statements by identifier.
- `TypeChecker` performs limited field, parameter, constraint and type-cycle checks.
- `IR.java` contains types, intents and mappings only; rules, policies, flows and most provenance are not retained.
- Parser diagnostics are not reliably promoted to a failing compilation result.

## VSpec target architecture

The architecture proposal places a versioned Semantic Intermediate Representation (SIR) at the center:

```mermaid
flowchart LR
    C[Native VSpec source] --> A[Source adapter]
    S[Structured JSON/YAML] --> A
    M[Explicit Markdown VSpec blocks] --> A
    A --> SIR[Semantic IR]
    SIR --> V[Deterministic validation]
    SIR --> D[Dependencies and impact]
    SIR --> X[Verification obligations]
    SIR --> G[Artifact generators]
```

YAML/Markdown adapters and reference evaluation remain planned. An experimental, non-contractual SIR 0.2 implementation normalizes the bounded type/rule subset from native VSpec source (including `.cdl` compatibility inputs) and strict structured JSON, preserves provenance, builds a deterministic graph, reports supported reference/type/cycle diagnostics, and computes semantic diff and impact. It runs beside the legacy IR; it does not define public SIR v1 or interpret constraints.

See the repository [architecture proposal](https://github.com/pulsaride/cdl-lang/blob/master/ARCHITECTURE.md) and [strategic delta](https://github.com/pulsaride/cdl-lang/blob/master/governance/STRATEGIC-DELTA.md).
