# CI and releases

## CI (`.github/workflows/ci.yml`)

Runs on every pull request and on pushes to `main` and `release/**`. Needs no secrets, so pull requests from forks get it too.

| Job | What it does |
|-----|--------------|
| Lint and version checks | actionlint on the workflows, Python syntax, `tests/hu_script_check.py` (head-unit scripts parse under mksh and call only commands the unit has). On a pull request into `main` that changes `NEMESIS_VERSION`: the README changelog must have that version's section, the version must be newer, and its tag must not exist yet. On `release/nemesis-X.Y.Z` branches: a warning while `NEMESIS_VERSION` or the changelog do not say X.Y.Z yet. |
| Build and host tests | Builds everything with `.github/scripts/build_all.sh` (native daemon with NDK r21e, porter, Manager and Installer APKs, core packages, the core update zip, the OTA troubleshooter tar, and the USB update package from a stand-in template), then `make test-meta test-hooks`, `porter_unit_test.sh`, `compat_test.sh`, and the generated OTA troubleshooter script. The files are uploaded as the `nemesis-ci-<sha>-TEST-SIGNED` artifact: they are signed with a throwaway key and are for testing only. |

Not covered (needs firmware that cannot be published): `porter_fp_test.sh` on the porter corpus, `compat_test.sh`'s cases on the stock `app_process`, and the QEMU lab (`make test-emu`).

## Releases (`.github/workflows/release.yml`)

A release is a `v<NEMESIS_VERSION>` tag on a commit that is on `main`.

1. Bump `NEMESIS_VERSION` in `NEMESIS Source/native/nemesis.h` and add `### X.Y.Z` to the README changelog on the release branch, then merge it into `main`.
2. Tag the merge commit: `git tag -a vX.Y.Z -m "NEMESIS X.Y.Z" && git push origin vX.Y.Z`.
   With the repository variable `NEMESIS_AUTO_TAG=true`, `auto-tag.yml` does this step by itself when the version bump lands on `main`.
3. The workflow checks that the tag matches `NEMESIS_VERSION`, that the commit is on `main`, that the changelog section exists and that no release for the tag exists yet. It then builds everything signed with the release keys, checks that the Manager is signed with the same key as the previous release (otherwise units cannot update it in place), and publishes `NEMESIS X.Y.Z` with:
   `nemesis-update-X.Y.Z.zip`, `NEMESIS.data`, `nemesis-usb-update-package.7z`, `ota_package.tar` and `sha256sums.txt`. The notes are the README changelog section plus the Files list.

It can also be started from the Actions tab (Release › Run workflow) for an existing tag, as a draft, or without the USB package.

### Setup (repository admin)

Secrets, best as **environment secrets of `release`** (Settings › Environments › release), so only an approved release can read the signing keys; repository secrets work too. If the environment limits deployment branches, allow tags `v*` (a release runs on its tag):

| Secret | Value |
|--------|-------|
| `NEMESIS_MANAGER_KEYSTORE_B64` | **Required.** `base64 < "NEMESIS Source/manager/nemesis.keystore"`, the keystore the released Manager APKs are signed with |
| `NEMESIS_MANAGER_KEY_ALIAS` | Key alias, if not `nemesis` |
| `NEMESIS_MANAGER_KEY_PASS` | Store and key password (the Makefiles use one for both), if not `nemesis` |
| `NEMESIS_INSTALLER_KEYSTORE_B64` | `base64 < "USB package path/installer/nemesis.keystore"`, if the Installer is signed with a different keystore than the Manager |
| `NEMESIS_INSTALLER_KEY_ALIAS`, `NEMESIS_INSTALLER_KEY_PASS` | As above, for the Installer keystore |
| `NEMESIS_USB_TEMPLATE_B64` | The USB template: `python3 .github/scripts/slim_usb_template.py new_system_package_….tar slim.tar && base64 < slim.tar`. Only the stock scaffold is kept, so it fits in a secret |
| `NEMESIS_USB_TEMPLATE_URL` (+ `NEMESIS_USB_TEMPLATE_TOKEN`) | Instead of the above: a URL to the template tar, with a bearer token if it is private (for example a release asset of a private repository, by its API URL) |

If the keystore's alias or password is not `nemesis` and the matching secret is missing, jarsigner fails and nothing is released; it never falls back to another key.

Variables (same page, Variables tab):

| Variable | Effect |
|----------|--------|
| `NEMESIS_AUTO_TAG` | `true`: tag and release when a `NEMESIS_VERSION` bump lands on `main` |
| `NEMESIS_RELEASE_DRAFT` | `true`: create releases as drafts, to publish by hand |

Environment `release` (Settings › Environments): add required reviewers to hold each release until one of them approves it.

Settings › Actions › General › Workflow permissions can stay read-only: the release workflows ask for `contents: write` themselves. If a tag ruleset protects `v*` tags, let GitHub Actions bypass it, or `auto-tag.yml` cannot push the tag.
