# Release checklist

The release is built by GitHub Actions and signed in a separate job. Do not
build or sign the release on your computer.

The pipeline has two jobs:

- `build` runs the repository code. It has no environment, no secrets and only
  `contents: read`. It writes an unsigned APK and the source bundle.
- `sign-publish` has the `release` environment secrets and `contents: write`.
  It does not check out the repository and it runs no Gradle task and no
  repository script. It aligns and signs the APK, checks the signature, and
  publishes the release.

## Before the tag

0. **One time, and again when the Termux commit or a library version changes:** run `python3 -I scripts/pin-library-sources.py` on a computer with open network access (for example Termux with `pkg install python git`). It writes `scripts/library-sources.txt`. Commit that file. The source bundle step fails without it, so no release can ship without the library sources.
1. Update `CHANGELOG.md`. Add a section `## vX.Y.Z — short title` with the
   changes. The workflow copies this section into the release notes.
2. Bump `versionName` and `versionCode` in `app/build.gradle.kts`.
3. Merge the changes into `main`. The tag must point to a commit on `main`.
4. Test an `-rc` tag first. Push `vX.Y.Z-rc1`. The workflow marks a tag with a
   `-` in it as a pre-release, so it does not show as the latest release.
5. Install the APK from that pre-release on a real device and test it.
   Minify and resource shrink are on for release builds, so a class that the
   app needs at runtime can be removed. This does not show up in a debug build.
   Also check the app starts, opens a file, runs a mux job and shows the
   licenses. If the `-rc` APK is good, continue. If not, delete the tag and the
   pre-release, fix the problem, and push a new tag.

## Cut the release

```bash
git tag vX.Y.Z
git push origin vX.Y.Z
```

The workflow then:

- builds `:app:assembleRelease` and gets `app-release-unsigned.apk`,
- builds `MKVForge-source-vX.Y.Z.tar.gz`,
- uploads both files and `CHANGELOG.md` as one artifact,
- downloads that artifact in a job that has the signing key,
- runs `zipalign -f -p 4` and then `apksigner sign` with v1, v2 and v3,
- fails if the v2 or v3 signature is missing,
- writes the certificate SHA-256 to the job summary,
- renames the APK to `MKVForge-arm64-v8a-vX.Y.Z.apk` and writes `SHA256SUMS`,
- deletes the decoded keystore,
- creates the GitHub Release with the APK, the source bundle and the checksums.

## After the workflow

1. Open the Actions run and read the job summary.
2. Compare the certificate SHA-256 with the value in `README.md` and
   `NOTICE.md`. A different value means something is wrong: do not announce the
   release, delete the release and the tag, and find the cause first.
3. On the first signed release, copy the fingerprint into `README.md`
   (section "Verify releases") and `NOTICE.md` in place of the placeholder.
4. Download the APK from the release page and check it:

   ```bash
   sha256sum -c SHA256SUMS
   apksigner verify --print-certs MKVForge-arm64-v8a-vX.Y.Z.apk
   ```

## Security rules

- Secrets live only in the GitHub environment named `release`: `KEYSTORE_B64`,
  `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`. Secrets only reach
  the `sign-publish` job. The `build` job never sees them.
- A secret reaches only one step, through that step's `env:`. Never use
  `GITHUB_ENV`, never put a secret on a command line, and never turn on `set -x`.
- The environment accepts only tags that match `v*`. The workflow runs only on
  such a tag push, and only the signing job has `contents: write`.
- The signing job must not check out the repository, must not run Gradle, and
  must not run a script from the repository. Its input is the uploaded
  artifact, and that input is data only.
- The access token that an automation agent uses for this repository must keep
  the **Workflows** permission **OFF**. A token with that permission can edit
  `.github/workflows/release.yml` and add a step that reads the secrets. If the
  agent needs a workflow change, do it by hand in the GitHub web UI and review
  it first.
- Never commit a keystore, a password or a token. `.gitignore` blocks the usual
  file types, but check `git status` before every commit.
- Review every change to `.github/workflows/` carefully. A workflow can read
  the environment secrets, so a bad change can leak the key. Consider adding a
  `CODEOWNERS` file that requires your review for that folder.
- Keep the repository's Actions settings restricted: allow only the actions
  that the workflow pins, and require approval for workflows from forks.
- If the key may have leaked: change the four secrets at once, tell the users,
  and expect that a new key forces every user to uninstall and reinstall the
  app (Android refuses an update with a different signature).
