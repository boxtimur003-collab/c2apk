# Code2APK
1. Push this repo to GitHub (Actions will build Code2APK itself -> Artifacts -> Code2APK).
2. Install the APK, open Settings, set a GitHub token (scopes: repo, workflow) and `user/repo`.
3. Pick a ZIP / folder / GitHub URL -> Build APK. The app uploads the project to `jobs/<id>/`,
   runs `build-user-apk.yml`, then downloads the APK from the `job-<id>` release.

Supported: plain HTML/CSS/JS, npm projects (React, Vue, Vite...), native Gradle Android projects.
