# Phase 1 (skeleton-and-gate) -- security lane report

Verdict: **BLOCK** (2 blocking findings, 10 advisory).

Branch `phase-1/skeleton-and-gate`, commits `acc3f81..3097f33`, 38 files, reviewed read-only on 2026-12-09. No tracked file was changed, nothing was committed, and no Gradle task, test, build, or `mise run check` was run. Network reads went only to vendor endpoints (services.gradle.org, dl.google.com, developer.android.com, repo1.maven.org, plugins.gradle.org, raw.githubusercontent.com, the GitHub API). Downloaded binaries were hashed and inspected statically and never executed. No `YAWTA_*` variable was read or printed.

The supply-chain pins themselves are sound: every checksum, tag, and coordinate I could check against a vendor source matched (table below). The two blocking items are a known-vulnerable Gradle release held back on purpose, and an exported library receiver that the merged manifest carries without a record.

## Findings

### BLOCKING

**1. BLOCKING -- the wrapper pins a Gradle release that sits inside ten published Gradle security advisories, all fixed upstream.**

- Where: `gradle/wrapper/gradle-wrapper.properties:3-4` (Gradle 9.7.1). The reason for the pin is at `gradle/libs.versions.toml:8-14`, in the spec section 10 callout (`docs/superpowers/specs/2026-12-04-yawta-design.md:256`), and in `docs/phases/1/reports/implementer.md:184` (deviation 1). None of the three mentions a security advisory: the downgrade from 9.9.3 was decided on deprecation warnings alone.
- Evidence: `gh api repos/gradle/gradle/security-advisories` lists these, each with a 9.x affected range that contains 9.7.1. The Gradle version service lists no public 9.7.2; the advisory text names 9.7.2 as a fix only under the vendor's paid security subscription. I read the full text of the first seven and the summary and ranges of the last three.

| Advisory | Severity | Affected 9.x | Fixed in | Bearing on this repository |
|---|---|---|---|---|
| GHSA-j5m7-59rp-24f5 | high | 9.0.0 to 9.8.0 | 9.8.1 | Applies. After a TLS handshake error Gradle moves on to the next repository instead of failing. `settings.gradle.kts:5-9` and `:14-17` list three plugin repositories and two dependency repositories, with no content filter and no dependency verification (finding 5) |
| GHSA-xwqc-3h47-hg64 | high | 9.0.0 to 9.8.0 | 9.8.1 | Applies locally. The daemon deserializes a loopback message before checking the client's token; code runs as the build user |
| GHSA-mvvg-497x-hmj8 | high | 9.0.0 to 9.8.0 | 9.8.1 | Applies locally. Same class of flaw on the worker channel (the build forks test and compiler workers) |
| GHSA-3cfg-jpcr-gfp3 | critical | 9.0.0 to 9.9.0 | 9.9.1 | Low here. Code injection through version catalog values; the only catalog is the repository's own file and none is imported |
| GHSA-gqrr-4j89-5267 | high | 9.0.0 to 9.9.0 | 9.9.1 | Applies when someone else's checkout is built on a development machine: a property in that project's `gradle.properties` sends the client, with its environment, to an address the project chooses |
| GHSA-pcp8-98xm-c6pr | high | 9.0.0 to 9.9.0 | 9.9.1 | Applies locally. A stale daemon address can be taken over by another local user, who then receives the build request and its environment |
| GHSA-35pj-rg5r-8rpv | high | 9.0.0 to 9.9.1 | 9.9.2 | Local, Linux and macOS: daemon tokens readable through a file-permission race |
| GHSA-7f7r-77ff-fr6f | high | 9.0.0 to 9.9.1 | 9.9.2 | Not reachable today (no dependency verification). It becomes relevant the moment finding 5 is acted on |
| GHSA-4mf6-7pm2-6wm8 | high | 9.0.0 to 9.9.1 | 9.9.2 | Not reachable: no SFTP repository |
| GHSA-99wf-vhq9-wm2x | high | 9.0.0 to 9.9.1 | 9.9.2 | Not reachable: no TestKit |

- Exposure today is limited: no build holds a secret, the CI runner is single-tenant, and the repositories in play are Google's and Maven Central. That changes in Phase 3, when the signing key and its passwords enter Gradle builds in CI and (spec 12.5 step 4) on the development machine, which is exactly what the daemon advisories put at risk. The pin has no end date: it lasts "until a Kover release carries the fixes".
- Why it blocks: the branch writes this pin into the locked spec as the standing choice, and the trade it makes (a warnings-as-errors rule against ten security fixes) was made without the advisories in view. That is a risk acceptance, and it should be an explicit one.
- Fix, either of:
  - (a) Preferred: move the wrapper to 9.9.3 (any release from 9.9.2 clears all ten), taking `distributionSha256Sum` and the wrapper jar digest from `services.gradle.org` as was done for 9.7.1, and settle the Kover 0.9.11 deprecations another way. Options the implementer did not list as tried: relax the warning mode only where Kover runs (`--warning-mode` on the command line overrides `gradle.properties`, so the `cover` step could carry it if Kover is applied only for that step), or keep `fail` off globally and have the gate reject every deprecation line except the two known Kover ones. I could not test either; I ran no builds.
  - (b) Keep 9.7.1 for Phases 1 and 2 only, as a dated exception the owner accepts: name the advisories in the spec section 10 callout and the `CLAUDE.md` gotcha, and make "Gradle 9.9.2 or later" an entry condition of Phase 3 and of any locally signed build. I recommend the lead stop and ask the owner rather than accept this on its own authority.

**2. BLOCKING -- the merged manifest exports a second component, and nothing records or justifies it.**

- Where: the app manifest's `<application>` block, `app/src/main/AndroidManifest.xml:21-37`, does not remove it. Evidence is the merged manifest the last local gate run left on disk (sources unchanged since): `app/build/intermediates/merged_manifests/release/processReleaseManifest/AndroidManifest.xml:52-70`, and the same element in the debug variant at `:53-71`.
- What: `androidx.profileinstaller.ProfileInstallReceiver` (from `androidx.profileinstaller:profileinstaller:1.4.0`, pulled in by Compose) is merged in with `android:exported="true"`, guarded by `android.permission.DUMP`, with four intent filters. The work order allows nothing exported except the launcher activity "unless a test proves it must be"; spec section 7 lists the components and this is not one of them. The branch treated the other thing androidx merged in (the androidx.core permission) strictly, removing and recording it; this one is not in the manifest, the spec, `CLAUDE.md`, or the implementer's 18 deviations.
- Real risk is low: `DUMP` is held by the shell and by the system, and an ordinary app gets it only if someone grants it over `adb`; the receiver's actions only install, skip, or save an ART profile and clear a cache. This blocks on the rule, not on an exploit.
- Fix, either of:
  - (a) Remove it, as was done for the permission: inside `<application>`, `<receiver android:name="androidx.profileinstaller.ProfileInstallReceiver" tools:node="remove" />` with a comment. Profile installation at first launch goes through `ProfileInstallerInitializer` in the not-exported `androidx.startup.InitializationProvider` and is unaffected; only `adb`-driven profile and benchmark commands stop working, and the roadmap has no benchmark phase.
  - (b) Keep it and record the exception in a spec section 7 callout and a `CLAUDE.md` gotcha, saying why the `DUMP` guard is accepted.
  - With either, see advisory 9: make the gate assert the exported set so the next library that adds a component fails the build instead of waiting for a reviewer.

### ADVISORY

**3. ADVISORY -- "the Android CLI": provenance is established; three things about it are not, and one behaviour is not covered by `--no-metrics`.**

- Where: `scripts/android-sdk.sh:41-44` (pins), `:78-88` (URLs), `:180` (the only invocation).
- Established from primary sources:
  - Publisher and origin: Google. `https://developer.android.com/tools/agents/android-cli` documents it as the Android CLI, and its download page serves it from `https://dl.google.com/android/cli/...`, the host that also serves the SDK repository.
  - The command-line tools 24.0 archive, whose SHA-1 is in Google's `repository2-3.xml`, contains an `android` launcher with the strings `https://dl.google.com/android/cli/latest/`, `android-cli`, `ANDROID_USER_HOME`, and `bin`, and an `sdkmanager` script that says it is deprecated and delegates to the Android CLI. So the implementer's description (deviation 4) is accurate: the stock path fetches the newest CLI unpinned, and the script's pinned copy sits where that launcher looks.
  - Pins: `https://dl.google.com/android/cli/1.1.17123800/<platform>/` serves `METADATA` (same version), the binary, and a `.sha256`. Both published digests equal the pins, and I downloaded both binaries and computed the same digests.
  - The Windows binary carries a valid Authenticode signature: signer Google LLC, DigiCert chain, timestamped.
  - `--no-metrics` is the vendor's documented switch ("To disable data collection, use the --no-metrics flag"), and the script passes it on its one call.
- Not established, said plainly:
  - The Linux binary has no signature I could check. Its only attestation is the `.sha256` on the same host, which proves an intact download, not an independent origin. The pin is trust on first use.
  - That `--no-metrics` stops all usage reporting, beyond what static reading shows. The binary is a self-extracting bundle: it unpacks a Java runtime and a `main.jar` under `.android-user/cli/bundles/`. I disassembled the entry class in the `main.jar` that the installed Windows binary (whose digest equals the pin) had unpacked: the option exists ("Disable metrics/crash reports collection"), and when it is set `initMetrics` returns before enabling the metrics monitor, the metrics reporter, the crash reporter, the crash monitor, and the upload scheduler. That supports the claim. I did not trace every later call, did not observe network traffic, did not execute the binary, and did not inspect the Linux build. The flag is missing from the command reference's option lists; it is documented only in the prose.
  - What the versioned URL path promises. Google documents only `latest`; the `<version>/<platform>/` path works today and matches, but nothing says it stays.
- Not covered by `--no-metrics`: the CLI keeps `.android-user/cli/last_update_check`, holding a timestamp from the minute the SDK was installed, so it appears to contact the vendor to check for updates on its own. If so, that is a network call to Google at install time, not at build time, and not app traffic. Nothing replaces the binary: `android update` is a separate command the script never runs, and the script re-hashes the binary before every use.
- Smaller points: the pinned build was published on 2026-12-04, five days before it was pinned (the repository applies a seven-day rule to LikeC4 for this reason); the CLI reads flags from a `.androidrc` in the user's home directory, outside the repository, though the script's post-install version check would catch a diverted install; `curl` at `:107` follows redirects to any protocol, harmless because the digest is checked afterwards, and `--proto '=https' --tlsv1.2` would close it anyway.
- Fix: none required for this phase. Record the residual trust in the spec section 10 callout (one sentence: publisher verified, Linux binary unsigned, metrics switch read statically but not observed, update check happens). In Phase 2, keep calling the pinned binary by path and never the `android` launcher or `sdkmanager` under `.android-sdk/cmdline-tools/`.

**4. ADVISORY -- the three SDK packages are pinned by version, not by digest.**

- Where: `scripts/android-sdk.sh:49-53` and `:180`.
- Evidence: `platforms/android-37.2@2`, `build-tools/37.0.0@37.0.0`, and `platform-tools@37.0.3` are downloaded by the CLI. The script verifies afterwards only the revision in each `package.xml` (`:126-137`). Integrity of those archives rests on TLS to dl.google.com and on whatever checking the CLI does, which I could not inspect. The slot asked for "nothing is fetched without a pin"; these have a version pin and no digest pin. The same weak check applies to a restored CI cache: `cmdline_tools_installed` (`:115-118`) and `package_installed` trust version strings, and only the CLI binary is re-hashed.
- Fix: accept and record it (this is how `sdkmanager` always worked), or pin a SHA-256 per package archive and install them with `fetch_verified` and `unzip`, which would also take the CLI out of the trust base. The second is a design change and untested; do not do it inside a fix commit.

**5. ADVISORY -- Gradle resolves about a hundred artifacts and every build plugin with no pinned checksum.**

- Where: there is no `gradle/verification-metadata.xml`. The comment at `app/build.gradle.kts:141-144` says Gradle resolves the Robolectric jar "checksummed"; without verification metadata that means only the repository's own checksum file, not a pin.
- Evidence: the release build's dependency report on disk (`app/build/outputs/sdk-dependencies/release/sdkDependencies.txt`) lists about 100 runtime artifacts. The catalog pins the direct ones exactly; nothing pins digests for those, their transitives, the Android Gradle plugin, the Kotlin and Kover plugins, the ktlint and detekt programs, or the Robolectric framework jar. From Phase 3 these plugins run inside the job that holds the signing key.
- Fix: before Phase 3, generate `gradle/verification-metadata.xml` with SHA-256 entries (`--write-verification-metadata sha256` through `mise run gradle`), commit it, and bump it by hand with each version change (K-22 already makes bumps manual). Do it on Gradle 9.9.2 or later (finding 1, GHSA-7f7r-77ff-fr6f). Optional: content filters in `settings.gradle.kts` so `androidx.*` and `com.android.*` can only come from Google's repository. Also correct the comment.

**6. ADVISORY -- CI installs an unpinned mise, and the tools mise installs have no committed digests.**

- Where: `.github/workflows/ci.yml:26-29` (no `version` or `sha256` input; the action's own definition says it then uses the latest mise release), `mise.toml:5-14` (no `mise.lock` in the tree). The mise step predates this phase, but the JDK that now compiles the app comes through it.
- Fix: pin `version` and `sha256` on `jdx/mise-action`, and commit a `mise.lock` (the pinned action adds `--locked` when one exists). While there, set `persist-credentials: false` on checkout (`:25`): the token is read-only, and third-party code runs in the job.

**7. ADVISORY -- signing inputs are correct for this phase; four things to carry into Phase 3.**

- Where: `app/build.gradle.kts:31-42` and `:62-82`, `gradle.properties:4-5`, `.github/workflows/ci.yml:46-51`.
- Verified now: the four `YAWTA_*` variables are the only signing inputs; they are all-or-none (a partial set fails configuration and names only the variable names, never values); with none set the release type has no signing config, and the artifact on disk is `app-release-unsigned.apk`; nothing falls back to the debug key; the release manifest has no `debuggable` attribute.
- For Phase 3:
  - An empty value counts as absent (`:37`), so a release job whose secrets did not resolve produces an unsigned APK and exits 0. The workflow's `apksigner` check must be what fails; do not rely on the build.
  - The variables are read at configuration time with the configuration cache on, and the local build cache is on. Run the signing build with `--no-configuration-cache --no-build-cache`, set `cache-disabled: true` on that job's Gradle setup, and never upload `.gradle/` or `build/reports/configuration-cache/`.
  - Do not pass `secrets: inherit` when `release.yml` calls `ci.yml`.
  - Keep the SDK cache path as narrow as it is. `.android-user/` as a whole holds the debug keystore and the CLI's unpacked runtime; caching only `.android-user/bin` means the runtime is always re-extracted from the hash-checked binary.

**8. ADVISORY -- keystore files are not ignored.**

- Where: `.gitignore:21-29`, `.claudeignore`.
- Evidence: `git check-ignore` matches nothing for a `.jks`, `.keystore`, or `.p12` file in the tree. `.android-user/` (the debug keystore), `.android-sdk/`, `build/`, `.gradle/`, `.kotlin/`, and `local.properties` are ignored, and `git ls-files` shows nothing tracked under any of them.
- Fix: add `*.jks`, `*.keystore`, `*.p12` to `.gitignore` and `.claudeignore` before Phase 3; add `.env*`, `fnox.toml`, and `mise.local.toml` to `.claudeignore` (they are gitignored but an assistant may still read them, against C-7).

**9. ADVISORY -- the manifest gate checks permission requests only.**

- Where: `app/build.gradle.kts:237-305`.
- Evidence: `CheckManifestPermissions` reads `uses-permission` and `uses-permission-sdk-23`. It does not look at `android:exported`, at `<permission>` declarations, or at components. Finding 2 passed the gate for that reason. The XML parsing itself is hardened (doctype declarations refused).
- Fix: in the same task, fail on any component with `android:exported="true"` outside an allowlist (today: `MainActivity`), on any component without the attribute, and on any `<permission>` element.

**10. ADVISORY -- backup is on with no rules file yet.**

- Where: `app/src/main/AndroidManifest.xml:23`.
- Evidence: `android:allowBackup="true"` is deliberate (K-20) and harmless while the app stores nothing. No `dataExtractionRules` or `fullBackupContent` exists.
- Fix: in the phase that adds the stores, add both rule files so exactly the four stores are included and `active.json.bad` is not, and consider `disableIfNoEncryptionCapabilities` for cloud backup given the health-adjacent values.

**11. ADVISORY -- commit metadata carries a personal identity.**

- Where: author and committer fields of all 11 commits in `main..phase-1/skeleton-and-gate`.
- Evidence: every commit carries the real personal name and a consumer-mail address as author and committer. The same identity is already on commits on `main`, so this branch adds no new exposure, and it is metadata, not a tracked file or a message. A term list cannot see it.
- Fix: none for this merge. Because history cannot be rewritten after v0.1.0 (R-12), the lead should ask the owner once, before Phase 3, whether commits should use a no-reply address.

**12. ADVISORY -- two library behaviours worth knowing, no action.**

- Compose UI registers one runtime receiver as exported (for `DOCK_EVENT`); another app can at most flip a layout hint. This is the caller the manifest comment refers to.
- The Android Gradle plugin writes a dependency list into signed APKs by default, encrypted to a Google key. Consider `dependenciesInfo { includeInApk = false }` in Phase 3 so the published APK carries nothing its users cannot read.

## Verified, with evidence

| Check | Result |
|---|---|
| Gradle distribution | `distributionSha256Sum` equals `gradle-9.7.1-bin.zip.sha256` on services.gradle.org; `distributionUrl` is services.gradle.org; `validateDistributionUrl=true` |
| Wrapper jar | `git show HEAD:gradle/wrapper/gradle-wrapper.jar \| sha256sum` equals `gradle-9.7.1-wrapper.jar.sha256` (`7a9ce74c...262c5d`) |
| `gradlew`, `gradlew.bat` | Identical to the scripts in gradle/gradle at tag `v9.7.1` except the one `DEFAULT_JVM_OPTS` line that Gradle's own build customizes; no network or encoded content |
| Command-line tools archive | Both archives downloaded: SHA-1 equals `repository2-3.xml` (Linux `004febf4...`, Windows `967ec3b3...`), sizes equal, SHA-256 equals the pins at `scripts/android-sdk.sh:38-39` |
| SDK script order | Download into a fresh temporary directory, digest compared, and only then `unzip` or `chmod +x`; a mismatch exits before either. No `curl \| sh`. All URLs are `https://dl.google.com/` |
| License flag | Explicit (`:171-173`), checked before any download |
| Repositories | `google()`, `mavenCentral()`, plus `gradlePluginPortal()` for plugins only; `FAIL_ON_PROJECT_REPOS`; no repository declared in any build script |
| Catalog coordinates | Every versioned entry checked by POM request (the two plugin markers' implementation artifacts included): the androidx and Android plugin ones exist on Google's repository and not on Maven Central; the others exist on Maven Central and not on Google's (the two JetBrains plugin markers are also on the plugin portal, which is listed last). The two unversioned entries (`material3`, `ui-test-junit4`) are in the pinned BOM at 1.5.0 and 1.13.1. No typosquat, no dynamic version, no snapshot |
| Resolved versions | The release dependency report shows stable versions only (Compose 1.13.1, Material 3 1.5.0, androidx.core 1.19.0) |
| detekt, ktlint, Robolectric jar | All three come through Gradle resolution from the catalog; Robolectric runs with `robolectric.offline=true` |
| Action pins | `gh api .../git/ref/tags/<tag>` for all five: checkout v7.0.1, mise-action v4.3.0, cache v6.1.0, upload-artifact v7.0.2 are lightweight tags on the pinned commits; setup-gradle v6.4.1 is an annotated tag whose object is the pinned commit |
| setup-gradle inputs | Read from the action definition at the pinned commit: `cache-provider` exists and defaults to a commercial component, so `basic` is a real and sensible choice; `validate-wrappers` exists |
| Workflow | `permissions: contents: read`; one workflow file; no `secrets.` reference, no `pull_request_target`, no `workflow_run`; no event field reaches a shell; expressions appear only in `concurrency`, cache keys, and `if` |
| Cache poisoning | Caches written by a pull request run are scoped to that pull request's ref and cannot be restored on `main`; setup-gradle is read-only off the default branch by default; the debug keystore is not in any cache path |
| Artifacts | Reports and a debug APK signed with a key generated on the runner; the job has no secret to leak |
| Merged manifest | Zero permission requests and zero permission declarations in both variants (the release permission report is empty); `debuggable` only in debug; every component declares `android:exported` |
| `tools:node="remove"` | Safe and justified. I unpacked the release build's resolved libraries and disassembled the callers: the only caller of `ContextCompat.registerReceiver` is `AndroidComposeView.initializeMediaQueryListeners`, with flag 2 (`RECEIVER_EXPORTED`). Without the permission a `RECEIVER_NOT_EXPORTED` caller throws; it fails closed |
| Ignore rules | See finding 8; nothing under an ignored directory is tracked, and no keystore-like file appears anywhere in the range |
| Hygiene | Diff, all 11 commit messages, and pull request 2 (title, body, no comments): no home-directory path, hostname, address, account name, token shape, or plan content. Captured output in the implementer report uses `<repo>` |
| Import flow, stores, release workflow | None added |

## Implementer claims

Deviations 4, 5, 6, 8, 9, 10, and 16 were checked and hold. Deviation 1 holds as written but leaves out finding 1. One small inaccuracy, not a security matter: the report gives run 48401530654 as the green run for HEAD `8090532`; that run was on `0796be0`. The latest run, 48403993702 on `3097f33`, is green.

## Could not establish

- Whether `--no-metrics` suppresses all reporting at run time, and what the CLI checks when it downloads SDK packages (findings 3 and 4): static reading of one class and the vendor's documentation only.
- An independent attestation for the Linux Android CLI binary.
- Whether either Gradle 9.9.3 route in finding 1 passes the gate: I ran no builds.
- Anything inside `.android-user/debug.keystore`: not opened.
