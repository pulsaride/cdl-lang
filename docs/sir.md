# Semantic IR (SIR)

SIR is the proposed versioned contract for deterministic semantic tooling. SIR `0.2-experimental` is implemented for a bounded subset, but it is not a released public format and has no public compatibility guarantee.

## Experimental 0.2 implementation

The current vertical slice supports type declarations, fields with named type references, rule declarations with explicit rule dependencies, source provenance and preservation of unsupported constructs. It resolves type and rule references, derives a deterministic dependency graph, reports supported duplicate/unknown/unresolved/cycle diagnostics, and computes semantic changes with direct and transitive impact.

Native VSpec source (including legacy `.cdl` files) and strict structured JSON can produce this model. JSON requires `schemaVersion: "0.2-experimental"`; the `analyze` command accepts `.json` files and can compare source and JSON documents. JSON unknown properties, duplicate object properties, unsupported schema versions and non-derived supplied IDs are errors.

The full canonical representation includes source origins and optional ranges. The separate semantic projection omits provenance and unsupported payloads. Its equivalence claim is limited to the supported subset: field constraints, parameterized types and other unsupported constructs are retained/reported but are not evaluated or compared as executable semantics. The current schema and identity policies are documented in [SIR Schema](architecture/SIR_SCHEMA.md) and [SIR Identity](architecture/SIR_IDENTITY.md).

Native source ranges are derived from parser tokens. Structured JSON ranges for synthesized provenance refer to the actual JSON object span; imported origins with `range: null` remain without a source position. Provenance is not used as semantic identity.

## Why SIR is needed

The existing internal IR stores only types, intents and API mappings. It drops rules, policies, flows, evidence and structured expression semantics. The architecture therefore preserves the existing IR as a compatibility concern while defining a richer SIR separately.

## Planned semantic model

- Specification identity and version.
- Business intents and approval state.
- Domain entities and typed fields.
- Structured expression nodes with semantic references.
- Rules, calculations, constraints and invariants.
- Policies and ordered decisions.
- Dependencies and implementation mappings.
- Evidence, provenance and source locations.
- Acceptance scenarios and verification obligations.
- Observed verification results and limitations.

## Structured expressions

Planned SIR expressions must be nodes rather than opaque strings. Nodes carry semantic references, operators, typed literals, conditional branches, result types and source locations. Dependency analysis should follow references rather than text matching.

Expression semantics must define precedence, missing values, decimal precision, rounding, short-circuiting and typed error outcomes before a reference evaluator is accepted.

## Bounded reference evaluation

A future P0 feasibility spike may evaluate a small, pure subset of expressions and ordered decisions. This is not a general runtime, workflow engine, application platform or TM1 calculation engine. A proposed command such as `cdl-lang evaluate RULE_ID --input values.json` is not available.

## Stable contract requirements

SIR requires human approval for identity, versioning, canonical ordering, extension behavior and compatibility policy. No public compatibility guarantee exists yet.
