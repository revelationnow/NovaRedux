# NovaRedux on Obtainium

[Obtainium](https://github.com/ImranR98/Obtainium) installs and updates apps
straight from their releases on GitHub. NovaRedux and NovaRedux Connect are
both released from this repository: `NovaRedux vX.Y.Z` (tag `vX.Y.Z`) and
`NovaRedux Connect vX.Y.Z` (tag `connect-vX.Y.Z`), each with its signed APK
([RELEASING.md](RELEASING.md)).

## Add it in one tap

On the phone, with Obtainium installed:

- [Add NovaRedux to Obtainium](https://apps.obtainium.imranr.dev/redirect?r=obtainium://app/%7B%22id%22%3A%22io.github.revelationnow.novaredux%22%2C%22url%22%3A%22https%3A%2F%2Fgithub.com%2Frevelationnow%2FNovaRedux%22%2C%22author%22%3A%22revelationnow%22%2C%22name%22%3A%22NovaRedux%22%2C%22additionalSettings%22%3A%22%7B%5C%22filterReleaseTitlesByRegEx%5C%22%3A%5C%22%5ENovaRedux%20v%5C%22%7D%22%7D)
- [Add NovaRedux Connect to Obtainium](https://apps.obtainium.imranr.dev/redirect?r=obtainium://app/%7B%22id%22%3A%22io.github.revelationnow.novaredux.connect%22%2C%22url%22%3A%22https%3A%2F%2Fgithub.com%2Frevelationnow%2FNovaRedux%22%2C%22author%22%3A%22revelationnow%22%2C%22name%22%3A%22NovaRedux%20Connect%22%2C%22additionalSettings%22%3A%22%7B%5C%22filterReleaseTitlesByRegEx%5C%22%3A%5C%22%5ENovaRedux%20Connect%20v%5C%22%2C%5C%22versionExtractionRegEx%5C%22%3A%5C%22v%5B0-9.%5D%2B%5C%22%7D%22%7D),
  if you want web suggestions in search (optional)

Each opens Obtainium with the app's settings already filled in. The links go
through Obtainium's redirect page (apps.obtainium.imranr.dev), as GitHub won't
link to an app directly; that page carries the site's analytics. To skip it,
add the app by hand.

## Add it by hand

1. In Obtainium, tap **Add app** and paste
   `https://github.com/revelationnow/NovaRedux` as the **App source URL**.
2. Both apps come from this one repository, so say which one: set **Filter
   release titles by regex** to `^NovaRedux v` for NovaRedux, or
   `^NovaRedux Connect v` for Connect. Without it, Obtainium takes the
   repository's newest release, which may be the other app's.
3. For Connect only: its tags start with `connect-`, so under **Version**, turn
   on **Advanced extraction (optional)** and set **Version regex** to
   `v[0-9.]+`. Obtainium then reads `v0.1.0` from `connect-v0.1.0`, which is
   the version the installed app reports. NovaRedux's own tags (`v1.0.0`)
   match its version as they are.
4. Tap **Add**, then **Install**.

## Updates and the signing key

Every release is signed with the project's one key, and its release notes give
the signing certificate's SHA-256; [SECURITY.md](../SECURITY.md#checking-an-apk)
says how to check an APK against it. Android only installs an update signed
with the same key as the installed app, so Obtainium's updates go on working
for as long as the project keeps its key.

## Test builds

The debug builds of main go to a draft release, which only people who can
push to the repository see, so Obtainium can't follow them. They have their
own application ID (`io.github.revelationnow.novaredux.debug`), so a debug
build installs beside a release one.
