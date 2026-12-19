# Release checklist

The release is built, signed and published by GitHub Actions. Do not build the
release on your computer.

## Before the tag

1. Update `CHANGELOG.md`. Add a section `## vX.Y.Z — short title` with the
   changes. The workflow copies this section into the release notes.
2. Bump `versionName` and `versionCode` in `app/build.gradle.kts`.
3. Test the app on a phone.
4. Merge the changes into `main`. The tag must point to a commit on `main`.

## Cut the release

```bash
git tag vX.Y.Z
git push origin vX.Y.Z
```

The workflow `.github/workflows/release.yml` then:

- builds `:app:assembleRelease`,
- checks the zip alignment and the v1, v2 and v3 signatures,
- writes the certificate SHA-256 to the job summary,
- builds the source bundle `MKVForge-source-vX.Y.Z.tar.gz`,
- writes `SHA256SUMS`,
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
  `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`.
- The environment accepts only tags that match `v*`. The workflow runs only on
  such a tag push, and only the release job has `contents: write`.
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
