# LEGIT File Manager — Alpha starter

## Features currently included
- Android native Kotlin app
- SAF folder picker with persistent read/write permission
- Browse folders and files inside the selected tree
- Create folder, open file, rename and delete
- Shizuku binder status and permission request integration
- GitHub Actions workflow to build a debug APK online

## Important permission limitation
Shizuku permission is not equivalent to unrestricted root access. With Shizuku started in ADB mode, the app runs with Shell-level identity for supported API calls; Android and SELinux restrictions still apply. This alpha uses Android's Storage Access Framework for file operations, so the user explicitly chooses a folder/tree. It does not silently unlock protected app-private directories or guarantee access to every Android/data or Android/obb location.

## Build APK without installing build tools on the phone
1. Create/sign in to a GitHub account.
2. Create a new empty repository named `LEGIT-File-Manager`.
3. Extract this ZIP and upload all its contents (including the hidden `.github` folder) to the repository.
4. Open the repository's Actions tab.
5. Select `Build LEGIT File Manager APK` and press `Run workflow` (or wait for the first push build).
6. Open the completed workflow run and download the `LEGIT-File-Manager-debug` artifact.
7. Extract the downloaded artifact ZIP; it contains `app-debug.apk`.

## Project status
Alpha starter source. It has not been compiled or device-tested in this environment. Do not treat it as a verified installable APK yet.
