#!/bin/bash
# F-Droid's checks and build of one app, run inside its build server image by
# .github/workflows/fdroid.yml. /build is a clone of fdroiddata holding our
# metadata for the app. The steps are those of F-Droid's quick start guide,
# with the build as its own pipeline runs it (--on-server does the recipe's
# "sudo" steps too). The build ends by comparing its APK with the one of our
# GitHub release (Binaries) and checking that one's key.
set -eo pipefail
app="$1"

. /etc/profile
fdroidserver="${fdroidserver:-/home/vagrant/fdroidserver}"
export PATH="$fdroidserver:$PATH" PYTHONPATH="$fdroidserver"
export serverwebroot=/build
JAVA_HOME="$(java -XshowSettings:properties -version 2>&1 >/dev/null | sed -n 's/^ *java.home = //p')"
export JAVA_HOME
cd /build

echo "::group::The build server"
echo "Debian $(cat /etc/debian_version), JAVA_HOME $JAVA_HOME"
ls /usr/lib/jvm
echo "::endgroup::"
echo "::group::F-Droid's categories"
sed -n 's/^\([^ #].*\):.*$/\1/p' config/categories.yml
echo "::endgroup::"

fdroid readmeta
cp "metadata/$app.yml" /tmp/draft.yml
fdroid rewritemeta "$app"
if ! diff -u /tmp/draft.yml "metadata/$app.yml"; then
    echo "::error::docs/fdroid/$app.yml isn't in F-Droid's format: apply the difference above"
    exit 1
fi
fdroid lint "$app"
fdroid checkupdates --allow-dirty "$app"

if fdroid build --verbose --test --on-server --no-tarball "$app"; then
    echo "F-Droid's build of $app matches the release's APK."
    exit 0
fi

# Name the files that differ, when the build itself got that far.
built="$(find tmp unsigned -maxdepth 1 -name "${app}_*.apk" 2>/dev/null | head -n 1)"
if [ -n "$built" ]; then
    version="$(sed -n 's/^  - versionName: //p' "metadata/$app.yml" | tail -n 1)"
    # A long link sits on the line after its key.
    url="$(awk '/^Binaries:/ { if (NF == 1) getline; print $NF }' "metadata/$app.yml" | sed "s/%v/$version/g")"
    curl --fail --silent --show-error --location --output /tmp/release.apk "$url"
    echo "Files that differ between F-Droid's build and $url:"
    python3 - "$built" /tmp/release.apk <<'EOF'
import sys
import zipfile

built, release = (
    {i.filename: (i.CRC, i.file_size) for i in zipfile.ZipFile(path).infolist()}
    for path in sys.argv[1:]
)
for name in sorted(built.keys() | release.keys()):
    if built.get(name) != release.get(name):
        sizes = [str(apk[name][1]) if name in apk else "absent" for apk in (built, release)]
        print(f"  {name}: F-Droid {sizes[0]}, release {sizes[1]}")
EOF
fi
echo "::error::F-Droid's build of $app failed, or its APK differs from the release's"
exit 1
