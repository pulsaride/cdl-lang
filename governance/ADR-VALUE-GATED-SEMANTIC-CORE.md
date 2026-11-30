# ADR: Value-Gated Semantic Core

> This ADR predates the proposed VSpec identity. Its references to CDL name the same project and do not alter its semantic admission policy.

## Status

Proposed

## Context

CDL is evolving toward a deterministic semantic specification compiler. The semantic core must support stable identities, structured declarations, deterministic validation, dependency analysis and verification.

Expanding semantic coverage before product value is demonstrated can increase language complexity, compatibility commitments, implementation effort and maintenance cost. The project already defers full runtimes and broad abstractions, but an explicit admission policy is needed to decide when each capability enters the public core.

## Decision

CDL adopts a value-gated semantic expansion policy.

The semantic core is expanded only when a capability:

1. Supports a demonstrated or explicitly justified foundational use case.
2. Requires semantic information that cannot reasonably be supplied by an existing simpler mechanism.
3. Has a sufficiently deterministic and bounded contract.
4. Demonstrates measurable value or satisfies an explicitly approved foundational requirement.
5. Has an acceptable implementation, compatibility and maintenance cost.

## Implementation principles

- Prioritize executable vertical slices over semantic breadth.
- Keep experimental semantics outside public compatibility commitments.
- Use the A/B/C benchmark to evaluate incremental CDL advantage.
- Treat the bounded evaluator as an independently gated capability.
- Defer generic abstractions until multiple demonstrated use cases require them.
- Preserve unsupported semantics explicitly instead of approximating them.
- Do not infer semantic correctness from compilation or fixture coverage alone.

## Admission record

Before a new semantic capability enters the core, document:

- The observable problem it solves.
- The minimum semantic representation required.
- Alternatives considered.
- Its deterministic contract and unsupported cases.
- Benchmark or other measured evidence.
- Compatibility, migration and maintenance cost.
- The acceptance, rejection or deferral decision.

## Consequences

CDL evolves through demonstrated semantic capabilities rather than speculative semantic completeness.

The vision remains broad, but public commitments remain narrow until evidence qualifies the next increment. Existing compatibility behavior and approval gates remain unchanged.
