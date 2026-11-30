# VSpec Concepts

VSpec organizes approved software semantics around three objectives. CDL is the former language identity and remains in compatibility identifiers and existing `.cdl` files.

## 1. Semantic integrity

Specifications should expose deterministic inconsistencies without asking an AI model to reconstruct the domain. Examples include undefined type references, invalid supported expression types, incompatible dimensions, duplicate identifiers and prohibited dependency cycles.

The current compiler provides only a limited legacy subset plus experimental SIR analysis. The capability matrix distinguishes available, experimental and planned checks.

## 2. Semantic evolution

A specification is versioned engineering data. Changing a type or rule should allow tools to identify semantic changes, affected dependencies and required regression scenarios. SIR, semantic diff and impact analysis are experimental for a bounded subset, not a complete semantic feature set.

## 3. Behavioral conformance

Compilation proves only that the compiler accepted supported syntax and validations. It does not prove an implementation behaves like the approved specification or like a legacy system. Independent executable observations are required for implementation conformance and legacy parity.

## Semantic core and interfaces

The semantic core is the intended product. Native VSpec syntax is a first-class authoring interface; versioned structured inputs and agent integrations are additional interfaces. Markdown remains the human-readable SDD interface around that core.

## Human and AI responsibilities

- AI tools may propose candidate business knowledge or extraction.
- Humans approve business meaning and resolve ambiguity.
- VSpec validates deterministic relationships over approved structured semantics.
- Coding agents implement approved contracts.
- Independent tests provide behavioral evidence.

This separation allows VSpec to remain useful without an AI model.
