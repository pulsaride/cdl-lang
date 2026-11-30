# ADR-001: Adopt VSpec as the Language Identity

- **Status:** Proposed
- **Date:** 2026-11-29
- **Decision:** Rename CDL to VSpec
- **Scope:** Language identity, branding, documentation and ecosystem

## Context

The project introduces a language-independent semantic representation for software engineering. It makes software meaning explicit through entities and types, behaviors and operations, relationships and dependencies, business rules and constraints, contracts, verification obligations, semantic analysis and traceability.

The language is intended to support multiple programming languages. Java is its current implementation language, not a limit on semantic scope. The name CDL is ambiguous across technical domains and does not clearly communicate the project's specification and semantic focus.

## Decision drivers

The new identity should be memorable and pronounceable internationally, work for an independent specification language, communicate specification semantics, support an ecosystem, remain independent of implementation technology, and be suitable for open-source adoption and potential commercial use.

## Decision

Adopt **VSpec** as the proposed project and language identity. The official spelling is **VSpec**, intended to communicate a versatile specification language for describing software semantics.

| Concept | Proposed name |
|---|---|
| Language | VSpec |
| Language specification | VSpec Language Specification |
| Compiler | VSpec Compiler |
| Semantic representation | SIR |
| Language ecosystem | VSpec Ecosystem |
| Source extension | `.vspec` (subject to validation) |
| GitHub repository | `pulsaride/vspec` (recommended; subject to availability and owner approval) |

## Architectural independence

The naming proposal does not change architecture or semantic objectives. SIR remains independent; the language remains programming-language independent; Java remains an implementation choice. VSpec must not become synonymous with a Java-specific DSL or an AI code-generation format. Existing semantic concepts and roadmap commitments remain unless changed through separate technical decisions.

## Consequences

Expected benefits include a more distinctive identity and clearer communication of the specification-oriented purpose. Costs include migrating references, clarifying continuity for users, and potentially updating repository names, packages and integrations.

Risks include conflict with existing trademarks, projects or domains. Existing users may need a migration notice. Repository, package, CLI and extension identifiers have compatibility consequences and are not changed solely by this ADR.

## Migration strategy

1. Preserve repository history and technical artifacts.
2. Introduce VSpec as the proposed public identity and publish a CDL-to-VSpec migration note.
3. Commit the source rebrand before changing repository identity.
4. Rename the GitHub repository to `pulsaride/vspec` after confirming availability and redirect behavior.
5. Update repository URLs, badges, package metadata and external integrations after the rename.
6. Assess package names and CLI identifiers before any breaking changes.
7. Preserve backward compatibility where technically reasonable.

## Validation before acceptance

Before final acceptance, validate trademark availability in relevant markets, domain availability, existing GitHub repositories and software projects, pronunciation and interpretation with developers, and whether the name accurately describes actual capabilities.

## Alternatives considered

- **CDL:** retain the current name; provisionally rejected due to ambiguity and limited differentiation.
- **SEMORA:** strong semantic identity, but less explicit about specifications.
- **CODARA:** strong association with code, but less precise about semantic contracts.
- **VSpec:** provisionally selected for its concise, specification-oriented identity.

## Final decision condition

This ADR remains **Proposed** until naming validation and project-owner approval are complete. No breaking technical change is justified solely by the naming decision.

## Proposed positioning

**VSpec — A language for software semantics.**

From specifications to structured meaning. From source code to verifiable semantics.
