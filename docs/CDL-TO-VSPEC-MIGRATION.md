# CDL to VSpec Migration

## Status

VSpec is the proposed public language identity in [ADR-001](https://github.com/pulsaride/cdl-lang/blob/master/governance/ADR-001-VSPEC-LANGUAGE-IDENTITY.md). The ADR remains **Proposed** pending project-owner approval and trademark, domain, repository, and community validation. This transition changes naming and entry-point presentation only; it does not change grammar or language semantics.

## Repository migration inventory

The identity audit found these naming surfaces and compatibility constraints:

| Surface | Current references | Migration treatment |
|---|---|---|
| Public identity | README, published docs, MkDocs site metadata, CLI banner, VS Code display text | Present VSpec as the proposed language/compiler identity; clarify CDL continuity |
| Java API and parser | `com.cdl`, `CDLCLI`, `Compiler`, `CDL.g4`, generated `CDLParser` and related classes | Retain unchanged. They are source and binary-facing implementation identifiers; renaming is a separate breaking migration |
| VS Code extension | Extension package `cdl-vscode`, language ID `cdl`, command/configuration IDs beginning `cdl.`, TextMate scope `source.cdl` | Retain identifiers and add VSpec display aliases and `.vspec` association without invalidating existing settings or files |
| Source files | Existing `.cdl` examples, test fixtures, CTK and extraction inputs | Continue accepting and retaining them. Add `.vspec` as an additive source extension using the existing grammar |
| Build and distribution | Gradle group `com.cdl`, archive/JAR `cdl-<version>.jar`, default `cdl-lang` launcher, Docker entry point | Keep names stable in this migration; document them as legacy distribution coordinates |
| Generated output contracts | OpenAPI title `CDL API`, Rego namespace `cdl.policies` | Preserve existing output and CTK golden behavior; any branding change must be a separately reviewed compatibility change |
| Hosting and publishing | Repository `pulsaride/cdl-lang`, GitHub links, GHCR `.../cdl-lang`, published docs URL | Recommended GitHub target is `pulsaride/vspec`; keep current URLs until the repository owner completes the rename and confirms redirects. Registry and docs URLs require separate migration |
| Operations and history | `security@cdl-lang.dev`, release notes, historical specs, ADRs, generated parser artifacts and CDL-era governance documents | Preserve until owners validate replacement routes or history migration; label historical references where useful |

This inventory covers tracked repository surfaces found during the migration audit. Third-party links, registry ownership, domains, trademarks, and deployed user configurations cannot be verified or migrated from this repository alone.

A GitHub repository search returned no public `pulsaride/vspec` result, but this does not prove availability or permission to rename. The repository owner must confirm the target in GitHub settings. Repository links in this worktree remain on `pulsaride/cdl-lang` until that rename is complete.

After a confirmed repository rename, update GitHub topics to `programming-language`, `software-semantics`, `specification`, and `compiler`, along with repository links and badges in the same migration window.

## Source and CLI compatibility

- `.vspec` and `.cdl` files use the same existing grammar and compiler pipeline. The extension does not select different semantics.
- The legacy `cdl-lang` launcher, `com.cdl` Java API, parser class names, VS Code language ID, and VS Code settings/command IDs remain valid.
- New documentation and examples use VSpec branding and `.vspec` where appropriate. Existing `.cdl` files remain supported and are not bulk-renamed.
- SIR remains named SIR. Its schema and semantic behavior are unchanged by this identity proposal.

## Remaining legacy references and rationale

References to CDL remain intentionally in:

1. Java packages, public class names, grammar/generated parser identifiers, and provenance/frontend identifiers for compatibility and source traceability.
2. Existing `.cdl` files, CTK fixtures, test inputs, and syntax scopes. They remain valid migration inputs.
3. Gradle coordinates, JAR and launcher names, the VS Code package/language/configuration IDs, repository and image URLs, and the security contact. Their replacement needs an explicit compatibility or operational migration.
4. Generated OpenAPI and Rego identifiers, retained to avoid changing generator output contracts as part of a naming-only migration.
5. Historical release notes, specifications, task records, and ADRs, which must not be rewritten as if they were authored under the new identity.
6. Explicit migration notices describing CDL as the former/prototype identity.

The project has not performed legal trademark clearance, domain checks, repository rename/redirect validation, or community pronunciation testing. No claim is made that VSpec is legally available or finally approved.
