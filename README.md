# Expent 💸

A private, local-first expense tracker for Android. Log expenses and income, set monthly budgets, track money you lent or borrowed, and let the app forecast and flag what matters.

**No ads. No tracking. Local-first** — your data stays on your phone and you can export a JSON backup whenever you want to move it. Optionally sign in with Google to share debts and keep them in sync between phones.

## 📲 Install

Grab the latest APK from the **[releases page](https://github.com/not-piscalat/expent/releases)**, open it on your phone, and allow installs from that source. Requires Android 8.0+.

Prefer to build it yourself? See [Getting started](#getting-started).

## 📝 Changelog

### v0.5.0 — 2026-12-28

- **Wallet cards** — prominent balance, color-coded type dot, default wallet badge ("D"); non-default wallets editable on tap, default protected from deletion
- **Daily spending chart** — every day of the month now labeled below its bar (was only 10/20/30); wallet selector as FilterChip row with color indicators
- **Transaction form** — amount field prominent at top with currency prefix; category and wallet as row-based FilterChip selectors
- **Bottom navigation** — replaced coin dock with labeled nav bar; 48dp touch targets for accessibility; active destination highlighted in brand color
- **Design system** — spacing/shape/dimension tokens (4dp grid), semantic color tokens, wallet type colors
- **Backup** — wallets now included in export and restore (were previously missing)
- Firebase Auth, Crashlytics, and Analytics preserved intact

### v0.4.3 — 2026-12-28

- **Wallet UX fixes** — wallet type picker is now a finger-friendly radio list (was cramped segmented buttons); icon picker shows labels and clear selection state; color palette expanded from 12 to 28 swatches
- **Daily spending chart** — each bar now shows its day number below; chart scopes spending to the selected wallet via the new wallet selector
- **Wallets screen** — default "Own Money" wallet is always visible (was hidden when it was the only wallet); delete button no longer conflicts with row tap; non-default wallets can be edited, default is protected
- **Robustness** — wallet balance computation verified with unit tests covering income/expense netting; legacy transactions without walletId remain supported

### v0.4.2 — 2026-12-28

- **Wallets** — manage money across multiple wallets: Own Money (default), bank accounts, online wallets (GCash, Maya), cash, and budget envelopes (house budget, etc.)
- Each transaction is assigned to a wallet; wallet balances are derived from transactions
- New Wallets tab in the bottom navigation to list, create, and edit wallets
- Wallet picker when adding or editing a transaction
- Wallets are included in backups and follow per-account visibility on shared devices
- **Daily spending chart** — new Home page shows a bar graph of how much you spent each day of the month, scoped to a selected wallet (Own Money, bank, GCash, Maya, cash, envelope) or all wallets

### v0.4.1 — 2026-12-28

- Fix GitHub Actions unit-test setup: `setup-android` no longer tries to install the removed `tools` package (which broke every CI run); installs `platform-tools`, `platforms;android-35`, and `build-tools;35.0.0` explicitly instead
- Improve app architecture and fix UX inconsistencies across all screens

### v0.4.0 — 2026-12-28

- **Visual identity overhaul** — new purple palette, motion, and charted stats
- Add the growth-chart brand mark to the sign-in gate and Settings about block
- **CI** — add GitHub Actions running the unit-test suite on every push
- Fix flaky Robolectric unit-test worker crashes

### v0.3.1 — 2026-08-16

**Per-account data on shared devices** — each Google sign-in on the same phone now keeps its own view:

- Debts, transactions, categories (and their budgets), and recurring templates are visible only to the account that created them
- Currency, theme, and starting balance are per-account, with the device default as a graceful fallback
- Switching accounts never shows or materializes the other person's data

**Sync reliability**

- Deletes are now tombstone-based soft deletes that propagate reliably instead of racing the push
- Fixed a race where a stale remote snapshot could resurrect a deleted debt
- The push loop only re-writes rows that actually changed, cutting Firestore write volume

**Also fixed**: undo-snackbar deletes now always fire; sync restarts can no longer resurrect deleted debts.

### v0.3.0 — 2026-08-16

- **Mutual-debt sync** — optional Google sign-in, share codes, and two-way sync of shared debts and their payments between accounts (Firebase Auth + Firestore)

### v0.2.0 — 2026-08-15

- Crash reporting (Firebase Crashlytics), settings included in JSON backups, release signing, and the first installable signed APK

## ✨ Features

- **Transactions** — expense/income logging with categories, notes, and dates; edit by tapping, delete with undo
- **Spending by category** — monthly breakdown with per-category **budgets**, progress bars, and **on-pace warnings** ("on track to exceed by ₱1,200")
- **Debts** — track money lent or borrowed, record partial payments, see remaining balances and settlement progress
- **Recurring transactions** — monthly and weekly bills & salary logged automatically, with pause/resume
- **Smart stuff** — next-month forecast with accuracy scoring, anomaly insights (unusually large expenses, likely duplicates, missed recurring income), auto-category suggestions learned from your own history
- **Net worth** — starting cash + monthly balance + outstanding debts on one card
- **Month navigation** — browse any past month; search and filter the transaction list
- **Settings** — currency symbol (₱ / $ / none), dark & light theme, starting balance
- **Wallets** — Own Money (default), bank accounts, online wallets (GCash, Maya), cash, and budget envelopes; each transaction is assigned to a wallet
- **Daily spending chart** — bar graph of your spending for each day of the month on the Home screen, scoped per wallet
- **Backup & restore** — export the whole database (categories, transactions, wallets, debts, payments, recurring templates, settings) to JSON via the share sheet

## 🔒 Privacy

Expent is **local-first**: everything lives in a local Room database on your device and works fully offline. There are no ads and no analytics. Two optional Firebase integrations exist: Crashlytics (crash reports only, active when `google-services.json` is added to the build) and shared-debt sync (active only after you sign in with Google).

## 🛠 Tech stack

| Layer        | Choice                                                        |
| ------------ | ------------------------------------------------------------- |
| Language     | Kotlin 2.1                                                     |
| UI           | Jetpack Compose (Material 3)                                  |
| Architecture | MVVM — single-activity, Compose + ViewModel + StateFlow       |
| Persistence  | Room 2.6 (coroutines + Flow), DataStore (settings)            |
| DI           | Hilt 2.53                                                     |
| Serialization| kotlinx-serialization (JSON backup format)                    |
| Navigation   | Navigation Compose (bottom-nav shell)                         |
| Build        | Gradle (wrapper), AGP 8.7.3, Kotlin DSL + version catalog     |
| Min / Target | minSdk 26, targetSdk 35 (compileSdk 35)                       |
| Crash reports| Firebase Crashlytics (optional; activates when `google-services.json` is added) |

## Project structure

```
app/src/main/java/com/expent/app/
├── ExpentApplication.kt      # Hilt app; seeds categories, runs the recurring engine
├── MainActivity.kt           # Single activity hosting the Compose UI
├── core/                     # Pure, unit-tested logic (no Android deps)
│   ├── util/                 # MoneyUtil (minor units), DateUtil
│   ├── TransactionFilters    # search + month filtering
│   ├── CategorySpending      # monthly breakdown aggregation
│   ├── BudgetPacing          # running-rate budget projections
│   ├── Forecast              # next-month forecast + accuracy
│   ├── Insights              # anomaly/duplicate/missed-recurring flags
│   ├── CategorySuggester     # note -> category suggestions (history-learned)
│   ├── DebtPosition          # net lent/borrowed positions
│   ├── RecurringSchedule     # monthly/weekly occurrence math
│   └── FormValidation        # save-enablement rules
├── data/
│   ├── local/                # Room database, migrations v1->v2->v3, DAOs, entities
│   ├── backup/               # JSON backup codec + transactional restore
│   ├── recurring/            # engine that materializes due occurrences
│   ├── repository/           # thin repositories over DAOs + settings
│   └── seed/DefaultCategories.kt
├── di/                       # Hilt modules
└── ui/                       # Compose screens (home, transactions, debts, categories,
                              #   recurring, settings) + components + theme
```

All money is stored as **integer minor units (cents)** — never floating point. Migration from v1 to the current schema is covered by an automated test.

## Getting started

### Prerequisites

- [Android Studio](https://developer.android.com/studio)
- Android SDK Platform 35 (Android Studio will offer to install it)

### Run it

1. Open the project folder in Android Studio and let it sync.
2. Run the `app` configuration on an emulator or device.

### Build from the command line

```bash
# Point Gradle at your SDK (or set ANDROID_HOME):
echo "sdk.dir=C\:/Users/<you>/AppData/Local/Android/Sdk" > local.properties

./gradlew assembleDebug    # debug APK
./gradlew test             # runs the JVM unit tests (92+ tests)
```

`local.properties` is machine-specific and git-ignored.

## 🔐 Release signing

Release builds are signed from a git-ignored `keystore.properties` + `app/keystore/`. If you clone the repo, run a release build without those files and it falls back to unsigned — or set up your own keystore:

```bash
keytool -genkeypair -keystore app/keystore/expent-release.jks -alias expent \
  -keyalg RSA -keysize 2048 -validity 10000
```

…then create `keystore.properties` with `storeFile`, `storePassword`, `keyAlias`, `keyPassword`.

## Roadmap

- [x] Mutual-debt sync between accounts (Firebase auth + shared debt records)
- [ ] Tagalog localization
- [ ] Home-screen widget
