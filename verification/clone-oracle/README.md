# SemVer clone parity

Upstream semver 1.0.27 derives Clone on Version, VersionReq, Comparator,
Prerelease and BuildMetadata in src/lib.rs. The existing Kotlin public values
omitted clone() methods. In particular, VersionReq's generated Kotlin copy()
shares the comparator List while Rust Clone owns a newly cloned Vec.

The latest native translator was run on the original identifier.rs with this
repository's gradle.properties; comparison output is in
build/rust-kotlin-clone/IdentifierReview.kt. It emits the low-level clone
implementation but still refers to Rust pointer layouts. The existing owning
Kotlin Identifier already adapts that representation to immutable String.
The five public additions are manual derivations from the original root
source, not generated runnable output. The translator deliberately rejects
lib.rs; that guard was not bypassed and no fake alternate input was created.
No generator changes are included.

Each public clone delegates to nested clones: Version copies its pre-release
and build identifiers, Comparator copies its pre-release identifier,
VersionReq maps cloned comparators into a separate list, and both identifier
wrappers use the existing Identifier.clone. No duplicate shared type owner or
native formatter is introduced. The four commonTest methods initially failed
compilation on the five missing APIs.

Run the actual unchanged-upstream oracle offline:

```sh
CARGO_TARGET_DIR=build/rust-kotlin-clone/cargo-target cargo test --manifest-path verification/clone-oracle/Cargo.toml --offline --locked
```

Four Rust tests cover equality and display across maximal major and long
identifiers, comparator matching, requirement comparator-list independence,
and empty/short/long identifiers. The equivalent Kotlin test clears the
original mutable list supplied to VersionReq and verifies the clone retains
its comparators and matching behavior. This tests observable independence,
not an invented pointer-layout or Kotlin lifetime guarantee. Strings remain
immutable Kotlin values; Rust's short-string allocation details and Vec
capacity behavior are not claimed. Default Clone::clone_from remains outside
this bounded addition.

The previous regex-syntax reversal caller follow-up found no Utf8Sequence or
Utf8Sequences references outside its defining source and three updated test
files in the workspace Kotlin search. No downstream build was performed.

Validation: 39 JVM tests, 39 macOS ARM64 tests, four actual Rust oracle tests
and Detekt passed. Global ktlint remains blocked by 49 existing commonMain
findings; commonTest has zero findings. All flagged lines in changed source
files map to unchanged lines of checkpoint 190a226; no check was suppressed.
Evidence is in build/rust-kotlin-clone/static-baseline-comparison.json.
Dependency pins are unchanged. Other platforms and downstream builds were
not rerun. The initial four test methods failed compilation solely because
the five public clone APIs were absent.

## ASCII diagnostic quoting repair

A fresh error.rs translation in build/rust-kotlin-error-quotes/ErrorReview.kt
preserves QuotedChar but its Rust debug-formatting delegation still needs
Kotlin adaptation. Direct comparison with upstream QuotedChar and actual
Rust parse errors confirmed a library error: Kotlin escaped double quotes
inside a single-quoted character diagnostic, while Rust prints the quote
without that extra backslash. Removing only that branch restores this case.
No parser acceptance rule, ordering rule, public type or dependency changes.

Two new commonTest methods failed before repair. They verify double quotes
at the major/minor/patch parsing and after-component positions, the expected
comma diagnostic, and the existing NUL/tab/newline/carriage-return/backslash/
apostrophe/BEL/DEL escapes. Two added actual Rust tests provide the same
fixtures (six total oracle tests). This is a manual library formatter repair;
no generator fix is claimed.

Broader Unicode diagnostic formatting remains outside this patch. ErrorKind
still stores Kotlin UTF-16 Char, and the existing quoting code lacks Rust's
complete Unicode debug-printability tables. Supplementary scalar diagnostics
and non-ASCII printability are not claimed fixed; they need exact shared
support and full-scalar representation rather than guessed escaping.

Quote-repair validation: 41 JVM tests, 41 macOS ARM64 tests, six actual Rust
oracle tests and Detekt passed. Global ktlint retains 47 existing commonMain
findings; commonTest has zero. No finding points to a changed Error.kt line;
static-baseline-comparison.json in build/rust-kotlin-error-quotes records the
comparison against 621a5bb. Removing the incorrect quote arm also removed two
previous formatting findings; no checks were suppressed. Pins unchanged.
Other platforms/downstream builds and broader Unicode errors are unverified.
