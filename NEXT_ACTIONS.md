# Immediate Actions - High-Value Files

Based on AST analysis, here are the concrete next steps.

## Summary

- **Files Present:** 7/8 (87.5%)
- **Function parity:** 44/78 matched (target 81) — 56.4%
- **Class/type parity:** 9/11 matched (target 26) — 81.8%
- **Combined symbol parity:** 53/89 matched (target 107) — 59.6%
- **Average inline-code cosine:** 0.20 (function body across 7 matched files)
- **Average documentation cosine:** 0.13 (doc text across 7 matched files)
- **Cheat-zeroed Files:** 0
- **Critical Issues:** 6 files with <0.60 function similarity
- **Needs Review:** 1 files with 0.60-0.84 function similarity
- **Excellent:** 0 files with >=0.85 function similarity

## Priority 1: Fix Incomplete High-Dependency Files

No incomplete high-dependency files detected.

## Priority 2: Port Missing High-Value Files

Critical missing files (>10 dependencies):

No missing high-value files detected.

## Detailed Work Items

Every matched file is listed below with function and type symbol parity.

### 1. identifier

- **Target:** `semver.Identifier`
- **Similarity:** 0.01
- **Dependents:** 3
- **Priority Score:** 3122010.0
- **Functions:** 7/19 matched (target 9)
- **Missing functions:** `is_inline`, `is_empty_or_inline`, `drop`, `ptr_to_repr`, `repr_to_ptr`, `repr_to_ptr_mut`, `inline_len`, `inline_as_str`, `decode_len`, `decode_len_cold`, `ptr_as_str`, `bytes_for_varint`
- **Types:** 1/1 matched
- **Missing types:** _none_

### 2. error

- **Target:** `semver.Error`
- **Similarity:** 0.14
- **Dependents:** 1
- **Priority Score:** 1010708.6
- **Functions:** 3/4 matched (target 6)
- **Missing functions:** `fmt`
- **Types:** 3/3 matched (target 15)
- **Missing types:** _none_

### 3. impls

- **Target:** `semver.Impls`
- **Similarity:** 0.03
- **Dependents:** 0
- **Priority Score:** 81009.7
- **Functions:** 2/9 matched
- **Missing functions:** `default`, `hash`, `deref`, `deref`, `partial_cmp`, `partial_cmp`, `from_iter`
- **Types:** 0/1 matched (target 0)
- **Missing types:** `Target`

### 4. display

- **Target:** `semver.Display`
- **Similarity:** 0.05
- **Dependents:** 0
- **Priority Score:** 81009.5
- **Functions:** 2/10 matched (target 9)
- **Missing functions:** `fmt`, `fmt`, `fmt`, `fmt`, `fmt`, `fmt`, `fmt`, `fmt`
- **Types:** 0/0 matched
- **Missing types:** _none_

### 5. serde

- **Target:** `semver.Serde`
- **Similarity:** 0.01
- **Dependents:** 0
- **Priority Score:** 71609.9
- **Functions:** 6/12 matched (target 16)
- **Missing functions:** `serialize`, `serialize`, `serialize`, `deserialize`, `deserialize`, `deserialize`
- **Types:** 3/4 matched
- **Missing types:** `Value`

### 6. parse

- **Target:** `semver.Parse`
- **Similarity:** 0.33
- **Dependents:** 0
- **Priority Score:** 1706.7
- **Functions:** 15/15 matched (target 23)
- **Missing functions:** _none_
- **Types:** 2/2 matched (target 6)
- **Missing types:** _none_

### 7. eval

- **Target:** `semver.Eval`
- **Similarity:** 0.79
- **Dependents:** 0
- **Priority Score:** 902.1
- **Functions:** 9/9 matched
- **Missing functions:** _none_
- **Types:** 0/0 matched
- **Missing types:** _none_

## Success Criteria

For each file to be considered "complete":
- **Similarity ≥ 0.85** (Excellent threshold)
- All public APIs ported
- All tests ported
- Documentation ported
- port-lint header present

## Reexport / Wiring Modules

These files match `reexport_modules` patterns in `.ast_distance_config.json`. They are filtered out of
normal priority and missing-file ladders because they are wiring
modules, not direct logic ports. Consult them for call-site routing;
do not treat them as the next implementation target by default.

### Missing

| Source | Expected target | Deps | Source path | Expected path |
|--------|-----------------|------|-------------|---------------|
| `lib` | `Lib` | 0 | `lib.rs` | `Lib.kt` |

