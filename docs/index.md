# VSpec — A language for software semantics

**VSpec (formerly CDL) is an open-source language and compiler for software semantics, Spec-Driven Development and AI-assisted software engineering.**

> **From business intent to verifiable software.**

VSpec makes software meaning explicit and analyzable. Its semantic core is independent of source notation and target programming language; native VSpec syntax, structured inputs, Markdown interfaces and agent integrations are ways to interact with it.

The VSpec identity is proposed and remains subject to project-owner approval and naming validation. See the [CDL-to-VSpec migration note](CDL-TO-VSPEC-MIGRATION.md); the existing repository, source compatibility identifiers and many `.cdl` inputs are intentionally retained.

!!! note "Current maturity"
    The compiler preserves its v0.6-era baseline and has an experimental SIR 0.2 vertical slice for native source and structured JSON. YAML normalization, Markdown-embedded VSpec and reference evaluation remain planned. See [Supported Capabilities](capabilities.md).

## Three objectives

### Semantic integrity

Validate explicit types, references, constraints and domain relationships deterministically wherever semantics are fully defined.

### Semantic evolution

Identify changed meaning, dependencies and transitive impact as specifications evolve, without requiring an AI model to reconstruct the domain.

### Behavioral conformance

Link approved specifications to independent implementation tests and observed results. Compilation and test coverage do not establish complete legacy equivalence by themselves.

## Complements Markdown SDD

VSpec does not replace existing Markdown specifications, plans or tasks. A team can progressively formalize selected business rules while retaining Markdown for rationale and communication:

```text
Markdown SDD
  -> Formalized business rules
  -> VSpec semantic compilation
  -> Implementation
  -> Independent verification
```

AI tools may help extract candidates and generate supported specifications. VSpec provides deterministic analysis after the knowledge is explicit; humans retain authority over business meaning.

## Verified today

- ANTLR parser for the existing VSpec source grammar (historically named CDL).
- AST construction and top-level symbol collection.
- Limited type-name, constraint and type-cycle checks.
- OpenAPI text generation exercised by 10 golden CTK cases.
- Experimental Rego output for method/path allow rules.
- CLI build, OpenAPI generation and lint entry points.
- VS Code syntax-highlighting extension.

The formatter command is not a complete formatter, the internal IR is lossy, and broad semantic validation is not yet available. Read the [capability matrix](capabilities.md) before choosing a feature.

## Start locally

```bash
git clone https://github.com/pulsaride/cdl-lang.git
cd cdl-lang
./gradlew clean build
./build/install/cdl-lang/bin/cdl-lang gen openapi sample.vspec /tmp/sample.openapi.yaml
```

The installed distribution and launcher retain their `cdl-lang` names for compatibility.

To create the install distribution:

```bash
./gradlew installDist
```

The organization-scoped container `ghcr.io/pulsaride/cdl-lang` has not yet been verified as published, so installation documentation does not present it as an available image. Container migration and publishing require separate approval.

## Explore the project

- [Getting Started](quickstart.md)
- [Concepts](concepts.md)
- [VSpec Language Specification](spec.md)
- [Supported Capabilities](capabilities.md)
- [Compiler Architecture](architecture.md)
- [Roadmap](roadmap.md)

## Community

- [Repository](https://github.com/pulsaride/cdl-lang)
- [Issues](https://github.com/pulsaride/cdl-lang/issues)
- [Discussions](https://github.com/pulsaride/cdl-lang/discussions)
- [Contributing](contributing.md)
- [CDL-to-VSpec Migration](CDL-TO-VSPEC-MIGRATION.md)
