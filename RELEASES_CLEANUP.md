# Old releases cleanup

Releases v1.0.0 to v1.0.9 use the old name "MKVToolNix for Android", the old
APK file names (`MKVToolNix-arm64-v8a-vX.Y.Z.apk`), and notices that are not
complete. Nothing was deleted or changed here.

You must decide what to do with them. The safest choice is to keep the files
and add a note, because users may still link to them.

## For every release v1.0.0 to v1.0.9

Edit the release notes and add this text at the top:

```markdown
> **Old release, old name.** This version was published as "MKVToolNix for
> Android". That name was wrong: the app is independent and is not the official
> MKVToolNix app. The app is now called **MKV Forge**. Newer versions have the
> app ID `org.mkvforge.mobile` and install as a new app. The latest release is
> at https://github.com/AnantoArafin/mkvforge-android/releases/latest
```

## For the release titles

1. Rename the title from "MKVToolNix for Android vX.Y.Z" to
   "MKV Forge (old name: MKVToolNix for Android) vX.Y.Z".
2. Do not rename the APK files. Old links would break.

## Optional: remove the old APK files

Only do this if you accept that old download links stop working. Keep the tag
and the release notes, and delete only the APK asset. The source for those
versions is still in the git tags.

## What you must not do

- Do not delete the git tags. They hold the source of the old versions, and the
  GPL requires you to keep the source available.
- Do not reuse the version numbers.
- Do not upload a new APK to an old release. Make a new release instead.
