# VSpec — A Language for Software Semantics

[![CI](https://github.com/pulsaride/cdl-lang/actions/workflows/ci.yml/badge.svg)](https://github.com/pulsaride/cdl-lang/actions/workflows/ci.yml)
[![CTK](https://img.shields.io/badge/CTK-10%20tests-passing)](ctk)

VSpec (formerly CDL) is a language for expressing software semantics and a Semantic Specification Compiler for Spec-Driven Development and AI-assisted software engineering.

> From specifications to structured meaning.

The VSpec identity is proposed by [ADR-001](governance/ADR-001-VSPEC-LANGUAGE-IDENTITY.md) and remains subject to naming validation and project-owner approval. See the [CDL-to-VSpec migration note](docs/CDL-TO-VSPEC-MIGRATION.md) for compatibility details.

## v0.7.0 status

v0.7.0 is the strategic foundation release. It preserves the existing ANTLR parser, AST, limited symbol/type checks, internal IR and OpenAPI golden-output behavior while documenting the SIR-first architecture and VSpec roadmap.

An experimental, non-contractual SIR 0.2 prototype normalizes the supported type/rule subset from native VSpec source (including legacy `.cdl` files) and structured JSON. It provides provenance-preserving canonical serialization, a provenance-free semantic projection, dependency analysis and graph-based semantic diff/impact analysis. It does not claim structured expression semantics, reference evaluation or behavioral verification.

## Verified capabilities

- ANTLR parsing and AST construction.
- Limited duplicate/type-name, type-cycle and string-based constraint checks.
- Internal types/intents/mappings IR.
- OpenAPI text generation covered by 10 CTK cases.
- Experimental SIR normalization and `analyze` command for supported type/rule references.
- Experimental method/path Rego placeholder.
- CLI, Gradle distribution and VS Code syntax-highlighting extension.

See [the capability matrix](docs/capabilities.md), [architecture](ARCHITECTURE.md), and [roadmap](ROADMAP.md).

## Quick start

```bash
./gradlew clean build installDist
./build/install/cdl-lang/bin/cdl-lang lint sample.vspec
./build/install/cdl-lang/bin/cdl-lang gen openapi sample.vspec /tmp/sample.openapi.yaml
```

The installed launcher is still named `cdl-lang` for compatibility. The parser currently emits diagnostics but may recover from malformed input; inspect stderr and do not treat the success banner as complete validation.

## Container status

`ghcr.io/pulsaride/cdl-lang` is the intended official namespace, but no organization-scoped image is published by this release preparation. Use the local build until publication approval and manifest verification.

See [repository migration](governance/REPOSITORY-MIGRATION.md).

## Verified CLI forms

- `cdl-lang build <input.vspec|input.cdl>`
- `cdl-lang gen openapi <input.vspec|input.cdl> <output.yaml>`
- `cdl-lang gen openapi -i <input.vspec|input.cdl> -o <output.yaml>`
- `cdl-lang lint <input.vspec|input.cdl>`
- `cdl-lang analyze <input.vspec|input.cdl|input.json> [--against <baseline.vspec|baseline.cdl|baseline.json>]` — experimental SIR JSON report; unsupported constructs remain explicit.
- `cdl-lang fmt <input.vspec|input.cdl>` — placeholder/no-op

`build` does not write an IR file. `lint` and `fmt` do not support `-i/-o` forms.

## Compatibility verification

```bash
./test_ctk.sh
```

The CTK verifies 10 generated OpenAPI golden outputs; it is not a complete language-semantic or behavioral test suite.

## Documentation

- [Published documentation](https://pulsaride.github.io/cdl-lang/)
- [VSpec Language Specification](docs/spec.md)
- [CLI and Java API](docs/api.md)
- [Examples](docs/examples.md)
- [Contributing](CONTRIBUTING.md)
- [CDL-to-VSpec migration](docs/CDL-TO-VSPEC-MIGRATION.md)
