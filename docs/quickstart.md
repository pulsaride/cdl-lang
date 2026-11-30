# Getting Started with VSpec

VSpec is the proposed new identity for the language previously called CDL. Existing `.cdl` files remain supported; new examples use `.vspec`. Both extensions use the same grammar and compiler behavior.

## Prerequisites

- Java 21 for the verified build and container configuration.
- A POSIX shell or the platform-equivalent Gradle wrapper command.

No external Gradle installation is required.

## Local installation

```bash
git clone https://github.com/pulsaride/cdl-lang.git
cd cdl-lang
./gradlew clean build installDist
```

The generated CLI launcher retains its compatibility name:

```bash
./build/install/cdl-lang/bin/cdl-lang
```

## Validate an existing example

```bash
./build/install/cdl-lang/bin/cdl-lang lint sample.vspec
```

The current lint command accepts a positional file argument. A successful banner validates only implemented checks; it is not proof of complete syntax recovery, semantic validity or business correctness.

## Generate OpenAPI

```bash
./build/install/cdl-lang/bin/cdl-lang gen openapi sample.vspec /tmp/sample.openapi.yaml
```

## Create a minimal supported VSpec file

```cdl
type STRING
end

type DECIMAL
end

type PaymentRequest
  account_id: STRING
  amount: DECIMAL
end

type PaymentResponse
  payment_id: STRING
end

intent CREATE_PAYMENT
  goal: "Create a payment record"
  inputs: "[account_id: STRING, amount: DECIMAL]"
  outputs: "[payment_id: STRING]"
end

mapping CREATE_PAYMENT -> "api POST /api/payments"
  request: "PaymentRequest"
  response: "PaymentResponse"
end
```

Save it as `my-payment.vspec`, then run:

```bash
./build/install/cdl-lang/bin/cdl-lang lint my-payment.vspec
./build/install/cdl-lang/bin/cdl-lang gen openapi my-payment.vspec /tmp/my-payment.openapi.yaml
```

## Current CLI surface

| Command | Verified form |
|---|---|
| Build/parse facade | `cdl-lang build FILE.vspec` |
| Generate OpenAPI | `cdl-lang gen openapi INPUT.vspec OUTPUT.yaml` |
| Lint | `cdl-lang lint FILE.vspec` |
| Experimental SIR analysis | `cdl-lang analyze FILE.vspec [--against BASELINE.vspec]` |
| Format | `cdl-lang fmt FILE.vspec` prints a success message; formatting is not implemented |

The README-style `-i/-o` flags are fully supported for `gen openapi`; they are not consistently implemented for `build`, `lint`, or `fmt`.
The `.cdl` extension remains supported. `cdl-lang` is the legacy distribution/launcher name and is retained for compatibility.

## Container status

A migration to `ghcr.io/pulsaride/cdl-lang` is prepared, but the organization image has not been verified as publicly available. Use the local build until publication is approved and smoke-tested.

## Next steps

- Read [Concepts](concepts.md).
- Review [Language Reference](spec.md).
- Check [Supported Capabilities](capabilities.md).
- Follow [SDD Integration](sdd-integration.md).
