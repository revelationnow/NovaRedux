# Releasing NovaRedux

NovaRedux and NovaRedux Connect are released from tags. The Release workflow
(`.github/workflows/release.yml`) builds the tagged app, signs it with the
project's key, and publishes the APK on the repository's Releases page with
its release notes. F-Droid builds the same tag from source and, when its build
matches the published APK byte for byte, publishes ours: a reproducible build,
as upstream Supernova has on F-Droid.

Both apps carry the one key. A phone only installs an update signed with the
key the installed app was signed with, so the key is made once and kept.

## Once: the signing key

You need a JDK's `keytool` (any JDK 17 or later) and a computer you trust.
Android Studio carries one:
`C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe` on Windows,
`/Applications/Android Studio.app/Contents/jbr/Contents/Home/bin/keytool` on
macOS. The keystore and its password never go anywhere but your own safe
places and the repository's secrets: not into the repository, an issue, a
chat or an email.

1. Make the keystore:

   ```sh
   keytool -genkeypair -v -storetype PKCS12 -keystore novaredux-release.jks \
       -alias novaredux -keyalg RSA -keysize 4096 -validity 36500 \
       -dname "CN=NovaRedux"
   ```

   On Windows, put it on one line, without the backslashes. It asks for a
   new password twice. That one password opens the keystore and the key in
   it: a PKCS12 keystore, keytool's kind, has no second one. Use a long one
   without a backslash, which keeps `keystore.properties` simple. `-dname` is the name in the certificate, which anyone can read
   from every APK, so it names the project rather than you; without it,
   keytool asks for your name, organisation and town.

2. Keep a copy of `novaredux-release.jks` and its password somewhere safe
   outside the repository (a password manager takes both), and a second copy
   offline. Losing either means no more updates for anyone who installed a
   release: Android only installs an update signed with the same key.

3. Add four repository secrets, under Settings > Secrets and variables >
   Actions > New repository secret:

   | Secret | Value |
   |---|---|
   | `SIGNING_KEYSTORE_BASE64` | the keystore as one line of base64 (below) |
   | `SIGNING_STORE_PASSWORD` | the password |
   | `SIGNING_KEY_ALIAS` | `novaredux`, or the alias you chose |
   | `SIGNING_KEY_PASSWORD` | the password again |

   The base64, copied to the clipboard:

   - Linux: `base64 -w0 novaredux-release.jks | xclip -selection clipboard`
     (or `> keystore.b64` and copy it from there)
   - macOS: `base64 -i novaredux-release.jks | pbcopy`
   - Windows (PowerShell):
     `[Convert]::ToBase64String([IO.File]::ReadAllBytes("novaredux-release.jks")) | Set-Clipboard`

   With the GitHub CLI instead, which keeps the values out of the clipboard:

   ```sh
   # macOS: base64 -i novaredux-release.jks | gh secret set ...
   base64 -w0 novaredux-release.jks | gh secret set SIGNING_KEYSTORE_BASE64 -R revelationnow/NovaRedux
   gh secret set SIGNING_STORE_PASSWORD -R revelationnow/NovaRedux   # asks for it
   gh secret set SIGNING_KEY_ALIAS -R revelationnow/NovaRedux -b novaredux
   gh secret set SIGNING_KEY_PASSWORD -R revelationnow/NovaRedux     # the same password
   ```

   Delete any `keystore.b64` file afterwards.

4. Check them: Actions > Check signing secrets > Run workflow. It opens the
   keystore with the secrets, signs a test file with the key as the release
   build will, and prints the certificate's SHA-256, also in F-Droid's form
   (lowercase hex without colons). It builds and publishes nothing. The same
   fingerprint, from your own copy:

   ```sh
   keytool -list -v -keystore novaredux-release.jks -alias novaredux | grep SHA256
   ```

   The fingerprint isn't secret: every release's notes give it. NovaRedux's
   is in SECURITY.md, and the Release and Check signing secrets workflows
   hold it too (`PROJECT_CERT_SHA256`), so they stop on any other key.

To build signed APKs on your own computer, put the keystore and a
`keystore.properties` in `local/` (git ignores it):

```properties
storeFile=local/novaredux-release.jks
storePassword=...
keyAlias=novaredux
keyPassword=...
```

## Once: the approval

A release started from the Actions page (or by Claude, whose sessions can
start workflows but can't push tags) waits for a person. In Settings >
Environments, make an environment named `release`, tick **Required
reviewers**, add yourself, and save. Leave **Prevent self-review** off, or you
can't approve a run started under your own account. Without a reviewer the
workflow stops before it builds. A tag you push yourself needs no approval.

Don't publish through GitHub's own "Draft a new release" page: the workflow
makes the release, and fails if there is one already.

## Each release of NovaRedux

1. In `app/build.gradle.kts`, raise `versionCode` by one and set
   `versionName` (`v1.0.0`).
2. Write the release notes in
   `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt`: what
   changed, for the people installing it, in under 500 characters. The app
   shows them under Settings > About > What's new, and F-Droid shows them too.
3. Commit and push to main, and wait for CI. Then either run Actions >
   Release > Run workflow on main with the new tag's name (`v1.0.0`), and
   approve the run when it asks: it makes the tag itself, at the commit it
   started from, once the APK is built and checked. Or tag and push yourself,
   from a clone that holds no Supernova tags.
   Supernova has version tags of its own (v0.3.0 to v0.3.6), and
   `gh repo clone` fetches them with upstream's history; then `git tag`
   finds the name taken, and the push sends Supernova's tag here. A plain
   `git clone` holds only NovaRedux's, and in a clone with Supernova as a
   remote, `git config remote.upstream.tagOpt --no-tags` keeps its tags out
   of later fetches. With `&&`, a failed `git tag` stops the push:

   ```sh
   git tag -a v1.0.0 -m "NovaRedux v1.0.0" && git push origin refs/tags/v1.0.0
   ```

The workflow checks that the tag matches `versionName` and that the notes
exist, then builds, signs, checks that the APK carries the project's key and
no other, and publishes `NovaRedux-v1.0.0.apk` with a `SHA256SUMS` file,
titled `NovaRedux v1.0.0` and marked the repository's Latest release.
Obtainium finds it by that title ([OBTAINIUM.md](OBTAINIUM.md)), so keep the
title's form.

## Each release of NovaRedux Connect

The same, in `connect/build.gradle.kts` and
`connect/fastlane/metadata/android/en-US/changelogs/<versionCode>.txt`, with a
tag of the form `connect-v0.1.0`. Its APK is `NovaRedux-Connect-v0.1.0.apk`,
in a release titled `NovaRedux Connect v0.1.0` that isn't marked Latest, so
the launcher's stays the repository's Latest release.
NovaRedux's prompt to install Connect opens the Releases page.

## Debug builds for testing

Not a release: every push to main puts its debug APKs on a draft release,
"Debug build (newest main)", replacing the last ones (the `debug-release` job
in `.github/workflows/ci.yml`, `tools/ci/debug_release.sh`). A draft is seen
only by people who can push to the repository, and it is never published, so
it makes no tag and nothing reaches the Releases page, F-Droid or anyone
tracking releases. Its two links, `novaredux-debug.apk` and
`novaredux-connect-debug.apk`, stay the same from build to build and install
from a phone signed in to GitHub, beside a release install (the debug apps
have their own IDs).

Main's builds share one debug signing key, kept in the Actions cache, so a new
debug APK installs over the last one. GitHub clears the cache after a week with
no build of main; the next build then makes a new key, and the debug apps have
to be uninstalled once before it installs. The release notes of the draft show
the key's certificate digest.

## F-Droid

`docs/fdroid/` holds the two apps' metadata, as the files go into
[fdroiddata](https://gitlab.com/fdroid/fdroiddata). F-Droid builds the tagged
source itself, and when its APK matches the GitHub release's it publishes
ours, signed with the project's key (`Binaries` and `AllowedAPKSigningKeys`).

For the first listing:

1. In each file, set `Builds` and `CurrentVersion`/`CurrentVersionCode` to the
   newest release, and `commit` to the full hash its tag points to
   (`git rev-parse v1.0.0^{commit}`).
2. Run Actions > F-Droid check > Run workflow. It runs F-Droid's own checks
   and its build of both apps, in F-Droid's build server image, and passes
   when both APKs match the releases'.
3. Fork fdroiddata on GitLab. Each app is a merge request of its own, the
   launcher's first: on a branch named after the app ID, add the app's file
   under `metadata/`, with the commit message
   `New App: io.github.revelationnow.novaredux`. The fork's pipeline runs the
   same checks; GitLab wants a new account's phone number or card before it
   runs one.
4. Open the merge request, and answer the reviewers there.

F-Droid's [inclusion policy](https://f-droid.org/en/docs/Inclusion_Policy/)
asks that an app has been actively developed for three months (NovaRedux began
on 21 November 2026) or already has users, and that a fork improves on the app
it comes from in more than name; Supernova is on F-Droid too. Apps name their
own anti-features: Connect's file has NonFreeNet, as the search engines it
asks are commercial services.

Connect can't be listed yet. F-Droid reads store text from the `fastlane/`
folder at the top of a repository, which is the launcher's, so Connect would
show the launcher's name, description and screenshots. Text kept in each app's
own module (`src/main/play/listings/`, Gradle Play Publisher's layout) goes to
the right app, once no `fastlane/` folder is left at the top, from the release
after that move.

Once an app is listed, F-Droid's bot picks up each new tag
(`UpdateCheckMode: Tags`) and adds the build itself.

Reproducible builds depend on settings already in the build files: no
dependency-info block in the APK, and DataStore's native library shipped as it
comes. A change to the build that makes F-Droid's APK differ from ours shows as
a failed verification there, and that release doesn't appear on F-Droid until
it is fixed. Run F-Droid check after a release that changed Gradle, the
Android Gradle plugin, the JDK or a native library: F-Droid builds on its own
JDK (21 in December 2026), whatever `gradle-daemon-jvm.properties` asks for.
