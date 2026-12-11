# Immediate Actions - High-Value Files

Based on AST analysis, here are the concrete next steps.

## Summary

- **Files Present:** 6/8 (75.0%)
- **Function parity:** 55/78 matched (target 74) — 70.5%
- **Class/type parity:** 5/11 matched (target 22) — 45.5%
- **Combined symbol parity:** 60/89 matched (target 96) — 67.4%
- **Average inline-code cosine:** 0.24 (function body across 6 matched files)
- **Average documentation cosine:** 0.15 (doc text across 6 matched files)
- **Cheat-zeroed Files:** 1
- **Critical Issues:** 5 files with <0.60 function similarity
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

- **Target:** `identifier.Identifier [ZERO]`
- **Similarity:** 0.00
- **Dependents:** 3
- **Priority Score:** 3002010.0
- **Functions:** 19/19 matched (target 21)
- **Missing functions:** _none_
- **Types:** 1/1 matched
- **Missing types:** _none_

### 2. error

- **Target:** `error.Error`
- **Similarity:** 0.10
- **Dependents:** 1
- **Priority Score:** 1010709.0
- **Functions:** 3/4 matched (target 13)
- **Missing functions:** `fmt`
- **Types:** 3/3 matched (target 20)
- **Missing types:** _none_

### 3. parse

- **Target:** `parse.Parse`
- **Similarity:** 0.19
- **Dependents:** 0
- **Priority Score:** 61708.1
- **Functions:** 10/15 matched
- **Missing functions:** `from_str`, `from_str`, `from_str`, `from_str`, `from_str`
- **Types:** 1/2 matched (target 1)
- **Missing types:** `Err`

### 4. display

- **Target:** `display.Display`
- **Similarity:** 0.17
- **Dependents:** 0
- **Priority Score:** 31008.3
- **Functions:** 7/10 matched (target 7)
- **Missing functions:** `fmt`, `fmt`, `fmt`
- **Types:** 0/0 matched
- **Missing types:** _none_

### 5. impls

- **Target:** `impls.Impls`
- **Similarity:** 0.22
- **Dependents:** 0
- **Priority Score:** 31007.8
- **Functions:** 7/9 matched
- **Missing functions:** `default`, `from_iter`
- **Types:** 0/1 matched (target 0)
- **Missing types:** `Target`

### 6. eval

- **Target:** `eval.Eval`
- **Similarity:** 0.75
- **Dependents:** 0
- **Priority Score:** 902.5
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

