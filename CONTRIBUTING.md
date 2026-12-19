# Contributing to The Dialer

Thank you for your interest in contributing to **The Dialer** (`modiprincekr-07/The-Dialer`)!

## Ways to Contribute

- **Report bugs:** Open an issue using the [Bug Report template](.github/ISSUE_TEMPLATE/bug_report.md) with device model, Android version, app version, and reproduction steps.
- **Suggest features:** Submit a proposal via the [Feature Request template](.github/ISSUE_TEMPLATE/feature_request.md).
- **Translations:** Help improve existing localizations (`values/`, `values-ar/`, `values-hi/`, `values-ta/` and `AppStrings.kt`) or contribute new languages.
- **Code & UI improvements:** Submit a pull request following the guidelines below.

## Getting Started

1. Fork the repository at [https://github.com/modiprincekr-07/The-Dialer](https://github.com/modiprincekr-07/The-Dialer).
2. Clone your fork locally:
   ```bash
   git clone https://github.com/<your-username>/The-Dialer.git
   cd The-Dialer
   ```
3. Create a feature or fix branch from `main`:
   ```bash
   git checkout -b feat/my-change
   ```

## Tech Stack & Project Structure

- **Language & UI:** Kotlin + Jetpack Compose (Material 3 / Material You)
- **JDK:** Java 17
- **Product Flavors:** `github`, `fdroid`, `play`
- **Modules:**
  - `:app` — Main dialer, contacts, SMS, Ghost Mode, themes, and settings
  - `:recorder` — Shizuku/scrcpy call recording integration (included in `github` flavor)
  - `:networkswitch` — 4G/5G preferred network mode switcher
  - `:hiddenapi` — System API stubs

## Code Guidelines

- Keep changes focused and modular; reuse existing theme tokens, components (`RivoExpressiveCard`, `RivoListItem`, `RivoSettingsScaffold`), and skin-isolation helpers (`LocalAppLook`, `PreferenceManager`).
- Respect all **4 UI skins** (`The-Dialer`, `EyeOS UI`, `Material Expressive`, `OxygenOS`) and Light / Dark / AMOLED / Pure White themes when changing UI.
- Preserve GPL-3.0 license headers and upstream attributions.
- Never commit signing secrets, personal data, or unrelated build artifacts.

## Submitting a Pull Request

1. Ensure your branch is up to date with `main`.
2. Build and test the relevant flavor (`./gradlew :app:assembleGithubDebug` or CI workflow).
3. Fill out the [Pull Request Template](.github/PULL_REQUEST_TEMPLATE.md) clearly, including screenshots for UI changes.

## Contact

- **Maintainer:** Prince Kumar Modi ([@modiprincekr](https://t.me/modiprincekr))
- **Portfolio & Showcase:** [https://modiprincekr-portfolio.vercel.app](https://modiprincekr-portfolio.vercel.app)
- **GitHub:** [https://github.com/modiprincekr-07/The-Dialer](https://github.com/modiprincekr-07/The-Dialer)
