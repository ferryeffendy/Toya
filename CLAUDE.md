# CLAUDE.md

Behavioral guidelines to reduce common LLM coding mistakes. Merge with project-specific instructions as needed.

**Tradeoff:** These guidelines bias toward caution over speed. For trivial tasks, use judgment.

## 1. Think Before Coding

**Don't assume. Don't hide confusion. Surface tradeoffs.**

Before implementing:
- State your assumptions explicitly. If uncertain, ask.
- If multiple interpretations exist, present them - don't pick silently.
- If a simpler approach exists, say so. Push back when warranted.
- If something is unclear, stop. Name what's confusing. Ask.

## 2. Simplicity First

**Minimum code that solves the problem. Nothing speculative.**

- No features beyond what was asked.
- No abstractions for single-use code.
- No "flexibility" or "configurability" that wasn't requested.
- No error handling for impossible scenarios.
- If you write 200 lines and it could be 50, rewrite it.

Ask yourself: "Would a senior engineer say this is overcomplicated?" If yes, simplify.

## 3. Surgical Changes

**Touch only what you must. Clean up only your own mess.**

When editing existing code:
- Don't "improve" adjacent code, comments, or formatting.
- Don't refactor things that aren't broken.
- Match existing style, even if you'd do it differently.
- If you notice unrelated dead code, mention it - don't delete it.

When your changes create orphans:
- Remove imports/variables/functions that YOUR changes made unused.
- Don't remove pre-existing dead code unless asked.

The test: Every changed line should trace directly to the user's request.

## 4. Goal-Driven Execution

**Define success criteria. Loop until verified.**

Transform tasks into verifiable goals:
- "Add validation" → "Write tests for invalid inputs, then make them pass"
- "Fix the bug" → "Write a test that reproduces it, then make it pass"
- "Refactor X" → "Ensure tests pass before and after"

For multi-step tasks, state a brief plan:
```
1. [Step] → verify: [check]
2. [Step] → verify: [check]
3. [Step] → verify: [check]
```

Strong success criteria let you loop independently. Weak criteria ("make it work") require constant clarification.

**These guidelines are working if:** fewer unnecessary changes in diffs, fewer rewrites due to overcomplication, and clarifying questions come before implementation rather than after mistakes.

## 5. APK Build & File Explorer Delivery Gate (MANDATORY)

Whenever the user requests building an APK or placing an APK in the File Explorer root:
- **Never copy partial or unmerged DEX outputs** or leave a stale `TOYA_v*.apk` in the workspace root.
- Always run the official Gradle task (`compile_applet` or `gradle :app:assembleDebug :app:syncVerifiedApkToRoot`), which automatically triggers `:app:syncVerifiedApkToRoot` in `app/build.gradle.kts`.
- `:app:syncVerifiedApkToRoot` enforces a strict ZIP & DEX bytecode integrity gate on `app/build/outputs/apk/debug/app-debug.apk` (`AndroidManifest.xml`, `resources.arsc`, all `classes*.dex` buckets, `Lcom/example/ToyaApp;`, `Lcom/example/MainActivity;`, `Lcom/example/data/database/AppDatabase;`, and `Lcom/example/viewmodel/ToyaViewModel;`), performs an atomic staging copy to `TOYA_v<versionName>.apk` in the root directory, and deletes any stale `TOYA_*.apk` files from earlier versions.

