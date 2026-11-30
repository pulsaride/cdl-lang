# VSpec Language Support for VS Code

**VSpec (formerly CDL / Cognitive Domain Language)** is a declarative language for describing software semantics. The extension keeps its existing `cdl` language ID and configuration keys for compatibility, and recognizes both `.vspec` and `.cdl` files.

## Features

### Syntax Highlighting
- **Keywords**: `intent`, `rule`, `policy`, `flow`, `mapping`, `type`, `end`
- **Type System**: Built-in types (`string`, `int`, `decimal`, `bool`, `date`, `datetime`, `Email`, `Money`)
- **Operators**: `where`, `and`, `or`, `not`, `in`, comparison operators (`>`, `<`, `==`, etc.)
- **Functions**: `length()`, `contains()`, `startsWith()`, `endsWith()`, `today()`
- **Literals**: Strings, numbers, booleans

### IntelliSense & Snippets
- **Type definitions**: `type`, `typec` (with constraints), `typemoney`
- **Intents**: `intent` (basic), `intentc` (complex with multiple parameters)
- **Rules & Mappings**: Auto-complete templates

### Hover Information
Hover over keywords and types for documentation:
- Built-in type descriptions and examples
- Keyword usage with code examples
- Function signatures and usage

### Diagnostics & Linting
- **Real-time type checking** with structured error codes
- **On-save linting** (configurable)
- **Error classification**: Type errors as warnings, syntax errors as errors

### Commands
- **VSpec: Generate OpenAPI** - Generate OpenAPI 3.0 spec
- **VSpec: Lint** - Run the existing type checker and validation
- **VSpec: Build IR** - Generate the existing intermediate representation

## Type System Support

The extension retains the type system from the existing CDL-era grammar:

### Type Definitions
```cdl
type Customer
  name: string where length(name) >= 2
  email: Email
  age: int where age >= 18
end

type Money
  amount: decimal where amount >= 0
  currency: string
end
```

### Typed Intent Parameters
```cdl
intent PROCESS_PAYMENT
  inputs: "[customer: Customer, amount: Money]"
  outputs: "[id: string, status: string]"
end
```

### Constraint Validation
The extension highlights and validates:
- Type references
- Constraint expressions
- Parameterized types (`Money(EUR)`)
- Circular type dependencies

## Requirements
- **Compiler CLI**: Install the existing `cdl` launcher or configure `cdl.cliPath`
- **VS Code**: ^1.85.0

## Settings
- `cdl.cliPath`: Path to the CLI executable (default: legacy name `cdl`)
- `cdl.openapiOutput`: Output path for generated OpenAPI (default: `out/api.openapi.yaml`)
- `cdl.enableOnSave`: Run lint on save (default: `true`)

## Development
```bash
npm install
npm run watch
# Press F5 in VS Code to run Extension Development Host
```

## Packaging
```bash
npm run package
# Produces the extension package under its existing marketplace identifier.
```
