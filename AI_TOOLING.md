# AI Tooling Write-up

First-person account of how AI was used while building this two-app
UnityNews exercise (`:ipc-contract`, `:backend-app`, `:ui-app`).

## Tools used and rough frequency

- **Cursor (Agent mode, Claude / Composer models)** — used for almost
  all non-trivial work: architecture discussion, module scaffolding,
  Kotlin/Compose/Hilt/AIDL implementation, Gradle wiring, unit +
  instrumentation tests, README / ARCHITECTURE docs, and iterative build
  fixes after compile errors.
- **Cursor (inline chat / quick edits)** — occasional one-off questions
  (e.g. “add an ARCHITECTURE.md file that explain why did we choose ipc not content provider and why coli and so on (trade offs)”).
- **Android Studio** — running the apps on emulator/device, inspecting
  merged manifests, and confirming Gradle sync outside the agent loop.
- **Gradle CLI (`./gradlew`)** — build verification; often triggered
  by the agent, sometimes re-run manually after installs.

No other AI tools (ChatGPT web, Copilot in a separate IDE, etc.) were
used for this repo.

## Where AI clearly accelerated the work

1. **Choosing IPC over ContentProvider** — I described the brief (“two
   apps, backend owns data and filters, UI consumes”) and asked whether
   ContentProvider was the right fit. The agent compared alternatives
   (AIDL, CP, broadcasts, shared files) and proposed AIDL + a shared
   `:ipc-contract` module. That framing matched the RPC shape of the
   exercise and avoided spending time on cursor schemas and selection
   strings. I approved the plan and the agent implemented the contract
   and backend service from it.

2. **End-to-end module scaffolding** — Generating the `:ipc-contract`
   AIDL/Parcelable layer, backend data + domain + IPC layers, manifest
   permission model, and later the entire `:ui-app` (Compose screen,
   ViewModel, Hilt modules, Coil cards, filter multibinding) from a
   written plan saved days of boilerplate. Files like
   `ArticleServiceConnection`, `FilterControl`, and the Hilt test fakes
   follow patterns I would have written eventually but not as quickly.

3. **Compatibility fixes after AGP 9 upgrades** — When builds failed,
   the agent traced errors (duplicate Kotlin plugin, Hilt/KSP on AGP 9,
   `CallerVerifier` visibility) and applied targeted fixes rather than
   me reading release notes cold. That unblocked `./gradlew assembleDebug`
   and `:ui-app:testDebugUnitTest` without a long manual debug loop.

4. **Documentation** — `README.md`, module READMEs, and
   `ARCHITECTURE.md` (tradeoffs table, “when you’d choose differently”)
   were drafted from the actual codebase. Writing that prose myself
   would have been low value compared to reviewing and correcting it.

## Where AI suggested something wrong or off-architecture

1. **Duplicate Kotlin Android plugin with AGP 9.2.1** — Early Gradle
   files applied `org.jetbrains.kotlin.android` explicitly even though
   AGP 9 bundles Kotlin. That caused plugin duplication errors. Fix:
   remove the explicit Kotlin plugin from module and root build scripts
   and rely on built-in Kotlin + `compileOptions` for JVM target.

2. **Hilt version too old for AGP 9** — Initial Hilt `2.56.2` failed
   with “Android BaseExtension not found”. Fix: upgrade to Hilt
   `2.59.2` and KSP `2.2.10-2.0.2`.

3. **KSP + AGP 9 source-set restriction** — After the Hilt upgrade,
   KSP hit “Using kotlin.sourceSets DSL to add Kotlin sources is not
   allowed”. Fix: temporary `android.disallowKotlinSourceSets=false`
   in `gradle.properties` (documented as a workaround, not ideal long
   term).

4. **Hilt exposing an `internal` type** — `@Provides` for
   `CallerVerifier` failed because the return type was `internal`. Fix:
   make `CallerVerifier` public (or stop providing it from a public
   module method).

5. **`IntArray?.isNullOrEmpty()`** — Generated Kotlin used an extension
   that doesn’t exist on `IntArray?` in `FilterCriteria`. Fix: explicit
   null/empty check.

6. **Instrumentation test manifest** — First `androidTest` manifest
   tried to override `MainActivity` theme with `@style/Theme.News`, which
   isn’t visible to the test APK. Fix: slim test manifest to only swap
   the `Application` class for `HiltTestApplication`.

In each case the agent recovered after `./gradlew` output; I did not
have to revert large architectural choices.

## What I'd do differently next time

- **Pin the AGP / Hilt / KSP / Compose matrix up front** — Start from
  a known-good template for AGP 9 + built-in Kotlin + Compose compiler
  plugin instead of discovering incompatibilities module by module.
- **Run `./gradlew assembleDebug` after each major module** — Backend,
  then `:ipc-contract` tests, then UI. The agent sometimes batch-created
  many files before the first compile, which made the first failure
  dump several unrelated errors at once.
- **Keep AI on architecture + boilerplate; own the security review** —
  Signature permissions, exported services, and `<queries>` are easy to
  accept from generated manifest snippets. I’d still manually verify
  those even when the agent gets them right (as it did here).
- **Treat generated docs as drafts** — `ARCHITECTURE.md` and this file
  are useful for submission but need a human pass for tone and anything
  the agent inferred incorrectly about my intent.
- **Smaller agent tasks for UI** — The full UI plan in one agent run
  worked, but splitting “IPC client”, “filters”, and “screen” would make
  review diffs easier in a real team setting.

## Rough split of effort

| Activity | Mostly me | Mostly AI |
| --- | --- | --- |
| Requirements / approving architecture | ✓ | |
| Gradle + multi-module structure | | ✓ |
| AIDL contract + backend service | review | ✓ |
| Hilt integration + build fixes | review | ✓ |
| UI app (Compose, filters, tests) | review | ✓ |
| Running on device / manual QA | ✓ | |
| ARCHITECTURE + README prose | edit | ✓ |

Overall, AI was most valuable for **speed on repetitive Android
patterns** and **documenting tradeoffs**; I still needed to **steer
architecture** (two APKs, filter extensibility, no UI → backend compile
dependency) and **validate builds** before trusting the result.
