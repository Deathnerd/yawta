# Releases

How yawta is signed, released, and checked. The design is spec section 12 (`docs/superpowers/specs/2026-12-04-yawta-design.md`); this page is the runbook. Every command runs from the repository root in Git Bash or a Linux shell. Nothing on this page names a password manager entry or holds a secret value; where a value is meant, the page says "the real <thing>".

## What a release is

Pushing a tag `vX.Y.Z` starts `.github/workflows/release.yml`:

1. `guard` checks the tag and takes the release notes from `CHANGELOG.md` (`mise run release:guard`, `mise run changelog:section`).
2. `gate` runs the whole CI workflow on the tagged commit.
3. `build` runs in the `release` environment, the only place the signing secrets exist. It builds the signed APK with no cache restored (`mise run release:build`), checks its version and signature, compares the signing certificate with the repository variable `YAWTA_CERT_SHA256`, and removes the keystore whatever happens.
4. `publish` creates the GitHub Release with `yawta-X.Y.Z.apk`, `yawta-X.Y.Z.apk.sha256`, and the notes.

The tag rules:

- `vX.Y.Z` with no leading zeros; minor and patch below 1000. The version code is `X * 1000000 + Y * 1000 + Z`.
- The tagged commit is on `main`.
- The version is greater than every existing release.
- `CHANGELOG.md` at that commit has exactly one section `## [X.Y.Z] - YYYY-MM-DD` with at least one entry.
- A `v*` tag cannot be moved or deleted once pushed (`.github/rulesets/tags.json`). A failed release is fixed by the next patch version, never by moving a tag (spec R-12).

## The signing key (owner only)

An agent never runs these steps, never reads the keystore or a secret, and never creates or changes a secret. This is what exists (spec section 12.5 and its callout of 2026-12-10):

- The key is the organization's one Android release key, shared by every Infinite Room Labs Android app. A leak affects every app signed with it.
- It is a PKCS12 keystore holding an RSA 4096 key valid for 10000 days. PKCS12 has one password, so `YAWTA_KEYSTORE_PASSWORD` and `YAWTA_KEY_PASSWORD` hold the same value. The key alias is not `yawta`; everything reads it from `YAWTA_KEY_ALIAS`.
- The keystore file and its password are in the owner's password manager, and no copy is kept on disk.
- The `release` environment of this repository holds four secrets: `YAWTA_KEYSTORE_B64` (the keystore as base64 on one line), `YAWTA_KEYSTORE_PASSWORD`, `YAWTA_KEY_ALIAS`, and `YAWTA_KEY_PASSWORD`.
- The repository variable `YAWTA_CERT_SHA256` holds the certificate's SHA-256 as `keytool -list -v` prints it (upper-case hex pairs separated by colons). The scripts lower-case both sides and drop the colons before they compare.

Losing the key means every user must uninstall and reinstall, which deletes the app's data. There is no recovery: keep the password manager entry backed up.

### Redoing a step (key rotation, a lost secret)

These are the commands behind the list above, for the owner to run by hand. `keytool` asks for the password at its prompt, and `gh secret set` reads the value from standard input, so no value appears in a command line or the shell history.

1. Generate a keystore (only when replacing the key, which forces every user to reinstall): `mise exec -- keytool -genkeypair -storetype PKCS12 -keystore <file>.p12 -keyalg RSA -keysize 4096 -validity 10000 -alias <alias> -dname "<distinguished name>"`
2. Read the certificate digest: `mise exec -- keytool -list -v -storetype PKCS12 -keystore <file>.p12`; the line that starts `SHA256:` holds it.
3. Set the secrets in the `release` environment, one value at a time from standard input:
   - `base64 -w0 <file>.p12 | gh secret set YAWTA_KEYSTORE_B64 --env release --repo InfiniteRoomLabs/yawta`
   - `gh secret set YAWTA_KEYSTORE_PASSWORD --env release --repo InfiniteRoomLabs/yawta`, then paste the real keystore password at the prompt.
   - The same for `YAWTA_KEY_PASSWORD` (the same value) and `YAWTA_KEY_ALIAS` (the real alias).
4. Set the variable: `gh variable set YAWTA_CERT_SHA256 --repo InfiniteRoomLabs/yawta`, then paste the `SHA256:` value from step 2. It is not a secret: anyone can read it from a signed APK.
5. Delete the keystore file and anything that held a value.
6. Check names only: `gh secret list --env release --repo InfiniteRoomLabs/yawta` lists the four names.

### The `release` environment and the rulesets

Both are kept as code and applied with an admin `gh` login. Each script prints what it would change with `--dry-run`, and a second run changes nothing.

- `mise run release:environment -- --dry-run`, then `mise run release:environment`: only tags matching `v*` may deploy to the `release` environment. Check: `gh api repos/InfiniteRoomLabs/yawta/environments/release/deployment-branch-policies --jq '.branch_policies[] | "\(.type) \(.name)"'` prints `tag v*` and nothing else.
- `mise run rulesets -- --dry-run`, then `mise run rulesets`: `main` takes changes only through a pull request whose `check` run passed on an up-to-date branch, merged with a merge commit; `v*` tags cannot be moved or deleted; merged branches are deleted.

The environment setting "Allow administrators to bypass configured protection rules" can only be changed on the environment's settings page; it is the owner's call (spec section 12.2).

### Local signed builds

Not set up yet (spec 12.5, step 4). When it is: a gitignored `fnox.toml` maps `YAWTA_KEYSTORE_B64`, `YAWTA_KEYSTORE_PASSWORD`, `YAWTA_KEY_ALIAS`, and `YAWTA_KEY_PASSWORD` to the owner's password manager, `YAWTA_CERT_SHA256` is set from the repository variable, and `fnox exec -- mise run release:build -- vX.Y.Z` builds the signed APK into `build/release/` from a clean tree. The script refuses when any of the five is empty, and when a local tag `vX.Y.Z` names another commit than `HEAD`.

## Cutting a release

From Phase 3 on the lead does this once the gate and CI are green (spec K-21).

1. On the phase branch, rename `## [Unreleased]` in `CHANGELOG.md` to `## [X.Y.Z] - YYYY-MM-DD` and add an empty `## [Unreleased]` above it. `mise run changelog:section -- X.Y.Z` prints the notes the release will carry.
2. Push the branch and wait for the pull request's `check` run on that commit: `gh pr checks <number> --watch`.
3. Merge: `gh pr merge <number> --merge`.
4. Wait for the CI run on `main`: `gh run list --branch main --workflow CI --limit 1` shows `success`.
5. Tag the merge commit and push the tag:
   - `git fetch origin`
   - `git tag vX.Y.Z origin/main`
   - `mise run release:guard -- vX.Y.Z` (the same check the workflow runs first; it prints `version_name=`, `version_code=`, and `commit=`)
   - `git push origin vX.Y.Z`
6. Watch the release run: `gh run list --workflow Release --limit 1`, then `gh run watch <run id> --exit-status`.
7. Check the published release as in the next section.

## Checking a downloaded APK

1. Download both files: `gh release download vX.Y.Z --repo InfiniteRoomLabs/yawta --pattern 'yawta-*' --dir build/check`
2. Check the file: `cd build/check && sha256sum --check --strict yawta-X.Y.Z.apk.sha256` prints `yawta-X.Y.Z.apk: OK`.
3. Check the signature and the certificate (in a clone where `mise run sdk` has run): `mise run release:verify -- build/check/yawta-X.Y.Z.apk --expected "$(gh variable get YAWTA_CERT_SHA256 --repo InfiniteRoomLabs/yawta)"` ends with `release: the signing certificate matches the expected SHA-256`.

Without a clone: `apksigner verify --print-certs -v yawta-X.Y.Z.apk` from the Android Build Tools prints `Verifies` and one `certificate SHA-256 digest`; compare it with the repository variable after lower-casing both and removing the colons. Reading the variable needs access to the repository. On the phone, Android itself refuses an update signed with another key (manual test MT-001).

## When a release fails

Read the failed job first: `gh run view <run id> --log-failed`. Then:

- **`guard` or `gate` failed** (a malformed tag, a commit not on `main`, a version that is not newer, a missing changelog section, a red gate): nothing was built and no secret was read. Fix the cause through a pull request and release the next patch version. The failed tag stays where it is; it has no release. In the fix's pull request, rename the failed version's changelog section to the new version and add the fix, since the failed version was never published.
- **`build` failed on a refusal** (`release-build: empty or not set: ...`): a secret or the variable is missing in the environment. The owner sets it, then re-runs the failed jobs: `gh run rerun <run id> --failed`. Nothing in the repository changes, so the tag still names the right commit.
- **`build` failed on the certificate** (`release: the signing certificate is not the expected one`): the keystore secret and the variable disagree. Stop and hand it to the owner. Never change the variable to match the APK: that would accept a different key, and no installed copy could update to it.
- **A transient failure** (a download timed out, a runner was lost): re-run the failed jobs once with `gh run rerun <run id> --failed`.
- **`publish` failed after the release was created** (the release exists without its APK or its checksum): a re-run refuses because the release exists. The owner deletes that release but not its tag (`gh release delete vX.Y.Z --repo InfiniteRoomLabs/yawta`, without `--cleanup-tag`), then re-runs the failed jobs.
- **The pipeline itself is broken** and the fix cannot pass the `check` run: the fix still goes through a pull request; the last resort is the owner turning the ruleset off by hand, merging, and applying it again with `mise run rulesets` (spec R-5).

Never move or delete a `v*` tag, and never upload a release asset by hand.
