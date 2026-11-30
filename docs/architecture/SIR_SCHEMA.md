# SIR Schema Policy — Experimental 0.2

## Status and version boundary

SIR `0.2-experimental` is the current development schema for the bounded type/rule subset. It is not the public SIR v1 contract; public identity, schema compatibility and migration still require the P0-002 approval gate. The machine-readable shape is defined in [`sir-0.2.schema.json`](sir-0.2.schema.json).

Only one schema version is introduced. There is no separate semantic-model, frontend, or compiler version in this increment: each would create another compatibility dimension without a current consumer that needs it. Frontend identity belongs in provenance. A later semantic profile can be versioned separately only if it represents an independently evolving contract.

## Top-level document

Required:

- `schemaVersion`: exactly `0.2-experimental`.
- `types`: array of type declarations.
- `rules`: array of rule declarations.

Optional:

- `unsupported`: preserved constructs outside the supported semantics.

Unknown properties are rejected by the JSON frontend with a deterministic diagnostic. Omitted `id` and `provenance` are normalized; supplied IDs must match the identity policy. Canonical serialization always emits both.

## Supported object shapes

- **Type:** `name` and `fields` are required; derived `id` and `provenance` are optional on input.
- **Field:** `name` and `type` are required; derived `id`, `provenance`, and nullable raw `constraint` are optional. A type reference requires `name`; its derived `id` and string-array `arguments` are optional.
- **Rule:** `name` and explicit `dependsOn` are required; derived `id` and `provenance` are optional.
- **Reference:** `targetId` is required and `provenance` is optional. Type references resolve to a built-in type ID or a declared `type/<name>`; rule references resolve to `rule/<name>`.
- **Unsupported construct:** `code`, `ownerId`, `kind`, `rawValue` and `reason` are required; provenance is optional. It is retained for transparency, not interpreted.
- **Source origin:** `frontend`, `source`, `sourceRepresentation`, `declarationReference` and `range` are required when an origin is supplied; `range` may be `null`.

When a frontend normalizes a declaration without supplied provenance, it creates an origin from available source information. A source move leaves semantic identity unchanged but updates the source origin. Serialization retains all distinct origins in deterministic order; identical origins are de-duplicated. Multiple origins do not merge duplicate declarations.

The supported semantic projection currently includes declaration identity, fields' referenced type IDs, and rule dependency targets. Constraints, type arguments and unsupported records are not treated as executable semantics.

## Provenance and canonical forms

The full canonical document contains a sorted provenance-origin array on declarations, fields, references and unsupported constructs. It preserves source frontend, source URI/path, source representation, declaration reference and an optional source range. Full documents from different sources may therefore differ.

`toSemanticCanonicalJson()` is a separate projection. It excludes provenance and unsupported payloads, and sorts declarations, fields and references by semantic ID. It is the equality/equivalence form for the supported semantic subset; it does not replace the full provenance-bearing document. Neither form contains timestamps, random IDs or machine/runtime identifiers.

Native source ranges come from parser tokens; JSON frontend ranges for synthesized origins are the actual object spans in the JSON document. Range ends are exclusive. Imported `range: null` values remain unavailable; deprecated Java `getLine()` and `getColumn()` accessors return `0` only as a legacy “no range” sentinel and do not add positions to serialized provenance.

## Representative document

```json
{
  "schemaVersion": "0.2-experimental",
  "types": [
    {
      "id": "type/REQUEST",
      "name": "REQUEST",
      "fields": [
        {
          "id": "type/REQUEST/field/account",
          "name": "account",
          "type": {
            "id": "type/ACCOUNT",
            "name": "ACCOUNT",
            "arguments": []
          },
          "constraint": null,
          "provenance": [
            {
              "frontend": "json",
              "source": "transfer.json",
              "sourceRepresentation": "structured-json",
              "declarationReference": "types/REQUEST/fields/account",
              "range": null
            }
          ]
        }
      ],
      "provenance": [
        {
          "frontend": "json",
          "source": "transfer.json",
          "sourceRepresentation": "structured-json",
          "declarationReference": "types/REQUEST",
          "range": null
        }
      ]
    }
  ],
  "rules": [
    {
      "id": "rule/VERIFY_ACCOUNT",
      "name": "VERIFY_ACCOUNT",
      "dependsOn": [],
      "provenance": [
        {
          "frontend": "json",
          "source": "transfer.json",
          "sourceRepresentation": "structured-json",
          "declarationReference": "rules/VERIFY_ACCOUNT",
          "range": null
        }
      ]
    }
  ],
  "unsupported": []
}
```

In source JSON, `id` and `provenance` may be omitted. The frontend derives IDs and records the actual JSON document location. `range: null` means that no source range was supplied or available; the compiler does not invent one.

## Evolution and migration

Within the experimental phase, incompatible representation changes increment the experimental schema marker and update the schema, normalizer and round-trip tests together. They are not silently read as the prior version. The current reader rejects unknown schema versions and unknown fields. No migration from a previous public SIR version is defined because no public SIR version has been approved.

Promotion to a public schema requires an explicit review of required/optional fields, identity, unknown-field behavior, provenance and compatibility guarantees. This policy does not promise automatic migration or forward compatibility.
