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
