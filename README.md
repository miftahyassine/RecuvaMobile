# Recuva Mobile

An Android app (Kotlin, Jetpack Compose, MVVM) that finds files you can **genuinely** still recover, lets you preview them, and copies selected ones to a folder you choose. It never invents results.

## What it does
- Scans the **Android trash** (MediaStore `IS_TRASHED`, Android 11+).
- Optionally scans trash/recycle folders, `.trashed-*` files and `LOST.DIR` fragments (needs All-files access).
- Optional **root module**: lists the same kinds of trash locations that scoped storage hides.
- Shows a confidence level backed by evidence (trashed flag, readable content, file-signature check).
- Previews photos (pinch/double-tap zoom), video, audio, PDF; shows full metadata.
- Restores selected files via the Storage Access Framework, never overwriting (`name (1).ext`).

## Supported Android versions
Min SDK 26 (Android 8.0), target/compile SDK 35. MediaStore trash scanning needs Android 11+; on 8-10 only folder scanning is available.

## What can and cannot be recovered
| Can | Cannot |
|---|---|
| Items in the Android trash that the app may read | Permanently deleted files (Android blocks raw storage access for apps) |
| Files in readable trash/recycle folders | Other apps' private recycle bins |
| (Root) Trash locations hidden by scoped storage | Raw block carving: not implemented, and unreliable on encrypted/TRIM flash |

Android does not record deletion dates, so none are shown. "Auto-purge date" (when Android empties the trash) is shown instead when known.

## Permissions
| Permission | Why |
|---|---|
| `READ_MEDIA_IMAGES/VIDEO/AUDIO` (Android 13+), `READ_EXTERNAL_STORAGE` (<=12) | List and read trashed media |
| `MANAGE_EXTERNAL_STORAGE` (optional) | Look inside trash folders / find documents. Review Google Play policy before publishing on Play |
| `POST_NOTIFICATIONS` (optional) | "Restore finished" notification |
| none (SAF) | Destination folder is chosen with the system picker |
No `INTERNET` permission, no ads, no analytics.

## Build the APK with GitHub Actions (no Android Studio needed)
1. Create an empty GitHub repository.
2. In this folder: `git init && git add . && git commit -m "Initial commit" && git branch -M main && git remote add origin <your-repo-url> && git push -u origin main`
3. Open the repo's **Actions** tab. The *Build APK* workflow runs on every push to `main`/`master` and on pull requests. To run it by hand: **Actions → Build APK → Run workflow**.
4. When it finishes, open the run and download **RecuvaMobile-debug-apk** under **Artifacts**.
5. Unzip and install the `.apk` (allow "install unknown apps").

The workflow installs Gradle 8.9 itself, so no `gradlew` wrapper is required. If you prefer the wrapper, run `gradle wrapper --gradle-version 8.9` once and commit the result.

## Tests
`gradle testDebugUnitTest` covers classification, file signatures, confidence rules, restore naming and permission planning.
