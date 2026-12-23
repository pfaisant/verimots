# Verimots Android 5.3.1 (94)

Submitted to Google Play production on 13 December 2026 for a full rollout
in the existing countries. Google Play handles publication after approval.
The submission included the app bundle and release notes in French, Catalan,
English (UK) and Spanish. The store listing, pricing and testing tracks stayed
unchanged.

## Release history

Google Play was serving 5.2.3 (93). The first 5.3.0 direct build also used 93.
Version 5.3.1 (94) supersedes both. It keeps the Android, mobile web and desktop
indicators in the leaderboard from the 5.2.3 release (`4fab8360` in the deployment
repository) and the new rack controls, results, training and search changes.

The [5.3.1 APK](https://s.hackdict.com/verimots-5.3.1.apk) is for direct installs.
The stable direct-download alias and its manifest still serve 5.1.1 (89).
Play installations should update through Google Play. Keep the original key
on the M1 and sign releases there.

## Build identification

- Package `cc.pfa87.verimots`, minimum SDK 26, target SDK 36. R8 and resource
  shrinking are enabled. The bundle includes a ReTrace mapping file.
- AAB `verimots-5.3.1-94.aab`, SHA-256 `7918b71889cbc51c6788859d27e82b47d7bdfab0fcc435b70cfc1091a3cc3b1d`.
- APK `verimots-5.3.1.apk`, SHA-256 `d4ebdc1197361279ac612cf0c04709f4783cbb559dc6e84541a3368d57a17cce`.
- Upload certificate SHA-256 `8f41eabd2c423d061abcc8e8545ce656094fd6d76745e64d0cd00e68208e25b2`.

## Verification

- All 289 project tests, the native game tests and the authentication state
  tests passed. Release lint reported zero errors and 238 warnings.
- Compared the 5.2.3 and 5.3.1 bundle manifests. Only the version fields
  changed. Play Console reported no lost device support.
- On an Android 15 emulator, the direct upgrade through 5.1.1, 5.3.0 and 5.3.1
  preserved the three saved racks and a favourite. Played in four languages
  using all five dictionaries.
- Generated device-specific split APKs from the original 5.2.3 and submitted
  5.3.1 bundles with bundletool. Both sets used the same local test signer.
  The upgrade retained a saved rack and a favourite. This test covers data
  migration independently of Google Play app signing.
- Verified the live APK signature and hash, refreshed the leaderboard and
  checked the platform labels. The Google sign-in option appeared at startup.
  No account was created or used for authentication testing.
