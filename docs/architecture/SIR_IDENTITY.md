# SIR Identity Policy — Experimental 0.2

## Status and scope

This policy describes the experimental SIR 0.2 prototype. It is not approval of the public SIR v1 identity contract. The supported declaration kinds are types, fields and rules.

## Four distinct concepts

- **Semantic identity** identifies a supported semantic object within a model.
- **Display name** is the exact declared VSpec/JSON name. It is not independently editable in this increment.
- **Source identity** is the caller-provided source URI or path. It identifies an input document, not a semantic object.
- **Provenance** records one or more origins, including frontend, source, source range, declaration reference and source representation. Provenance never contributes to semantic identity.

## Derived identity

IDs are derived case-sensitively from kind and declared name:

| Kind | Identity |
|---|---|
| Type `ACCOUNT` | `type/ACCOUNT` |
| Field `account` declared by `TRANSFER_REQUEST` | `type/TRANSFER_REQUEST/field/account` |
| Rule `CHECK_ACCOUNT` | `rule/CHECK_ACCOUNT` |

This namespace is independent of file paths, line numbers, formatting, declaration order, JSON property order, compiler implementation language and runtime identifiers. Names are restricted to the identifier forms retained from the existing grammar (`[A-Z_][A-Z0-9_]*` for type/rule names and `[a-z_][a-z0-9_]*` for field names); the separators therefore cannot collide with a legal name.

## Lifecycle behavior

- **New declaration:** receives its derived ID.
- **Existing declaration:** retains its ID while kind and name remain unchanged, across formatting, ordering and source moves.
- **Rename:** produces a new ID. The old ID is removed and the new ID is added. No automatic rename matching is attempted because similarity is not proof of identity.
- **Ambiguous rename:** each candidate remains an independent addition; the prior declaration remains a removal. The system does not associate candidates or invent an ambiguity resolution.
- **Deletion:** the ID disappears from the current model and is reported as removed by semantic diff. The historical model is the record of its prior existence; no tombstone is created.
- **Duplicate identity:** repeated declarations with the same derived ID are retained long enough for analysis to report `SIR001_DUPLICATE_ID`; consumers must not treat the duplicate model as valid.
- **Identity collision:** kind prefixes separate types, fields and rules. Duplicate names within a kind/owner collide and are errors; equal display names across different kinds do not collide.
- **Explicit IDs:** arbitrary assigned IDs and identity metadata are not supported. JSON may repeat a derived `id` for readability/round-trip, but it must equal the computed ID. A mismatch is rejected. Adding rename-stable explicit IDs would require an approved language/schema contract and is deferred.

## Trade-offs and limitations

Derived IDs are reproducible and source-independent, but cannot preserve identity over renames. This is intentionally conservative: diff reports removal/addition rather than falsely claiming continuity. The current model also has no aliases, identity registry, tombstones or cross-model rename inference.

When multiple sources contribute provenance to one object, their origins are retained as a sorted, de-duplicated list. Frontends do not merge duplicate declarations: duplicate semantic IDs remain an error. Combining contributions into one declaration is a future explicit composition rule, not an implicit merge.
