# Agent rules for expent

## CI / GitHub Actions

When editing `.github/workflows/unit-tests.yml`, never rely on `android-actions/setup-android@v3`'s default `packages` input.

The action defaults `packages` to `tools platform-tools`, but Google removed the legacy `tools` package from the Android SDK repository (superseded by cmdline-tools, which the action installs separately). Running `sdkmanager tools` exits 1 with `Warning: Failed to find package 'tools'` and fails the job before any test runs.

Always override `packages` explicitly and only install what the Robolectric unit tests need, e.g.:

```yaml
- name: Set up Android SDK
  uses: android-actions/setup-android@v3
  with:
    packages: platform-tools platforms;android-35 build-tools;35.0.0
    accept-android-sdk-licenses: true
```

Match `platforms` and `build-tools` to `compileSdk` (currently `35`) in `app/build.gradle.kts`. Keep `accept-android-sdk-licenses: true` so installs are non-interactive.
