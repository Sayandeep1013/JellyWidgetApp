#!/usr/bin/env bash
# Run only on a trusted release runner, never in a pull request.
set -euo pipefail
umask 077
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
export GNUPGHOME="$work/gpg"
mkdir -m 700 "$GNUPGHOME"
key="$work/release.p12"
archive=signing/jelly.p12.gpg
expected=signing/certificate.sha256
tools="$ANDROID_HOME/build-tools/35.0.0"
mkdir -p signed signing
name=Jelly-Widgets-v0.3.apk
if [[ -z "${JELLY_SIGNING_PASSWORD:-}" ]]; then
    echo "No release secret configured. Testing signing with a disposable key. Publication disabled."
    JELLY_SIGNING_PASSWORD="$(openssl rand -hex 40)"
    archive="$work/trial.gpg"
    expected="$work/trial.sha256"
    echo "publish=false" >> "$GITHUB_OUTPUT"
else
    if (( ${#JELLY_SIGNING_PASSWORD} < 40 )); then
        echo "::error::Use a password-manager-generated random secret of at least 40 characters."
        exit 1
    fi
    echo "publish=true" >> "$GITHUB_OUTPUT"
fi
# The passphrase never appears in arguments, logs, artifacts or a tracked file.
export KEY_PASS="$(printf %s "$JELLY_SIGNING_PASSWORD" | openssl dgst -sha256 -binary | openssl base64 -A)"
gpgpass() {
    printf '%s' "$JELLY_SIGNING_PASSWORD" | gpg --batch --quiet --pinentry-mode loopback --passphrase-fd 0 "$@"
}
if [[ ! -e "$archive" ]]; then
    if [[ -e "$expected" || -e signing/initialized ]]; then
        echo "::error::Missing signing backup. Restore it before building."
        exit 1
    fi
    keytool -genkeypair -keystore "$key" -storetype PKCS12 -alias jelly \
        -storepass:env KEY_PASS -keypass:env KEY_PASS -keyalg RSA -keysize 4096 \
        -validity 15000 -dname "CN=Jelly Widgets, O=Jelly Widgets"
    gpgpass --symmetric --cipher-algo AES256 --s2k-digest-algo SHA512 \
        --s2k-count 65011712 --output "$archive" "$key"
    keytool -exportcert -alias jelly -keystore "$key" -storepass:env KEY_PASS \
        | sha256sum | cut -d' ' -f1 > "$expected"
    rm "$key"
    if [[ "$archive" == signing/* ]]; then touch signing/initialized; fi
fi
gpgpass --output "$key" --decrypt "$archive"
hash="$(keytool -exportcert -alias jelly -keystore "$key" -storepass:env KEY_PASS | sha256sum | cut -d' ' -f1)"
test "$hash" = "$(cat "$expected")"
"$tools/zipalign" -f -p 4 inputs/app-release-unsigned.apk "$work/aligned.apk"
"$tools/apksigner" sign --ks "$key" --ks-key-alias jelly --ks-pass env:KEY_PASS \
    --key-pass env:KEY_PASS --v4-signing-enabled false --out "signed/$name" "$work/aligned.apk"
"$tools/apksigner" verify --verbose --print-certs "signed/$name" | tee "$work/verified"
grep -Fi "Signer #1 certificate SHA-256 digest: $hash" "$work/verified"
"$tools/zipalign" -c 4 "signed/$name"
"$tools/aapt" dump badging "signed/$name" > "$work/badging"
grep -F "package: name='studio.jellico.widgets' versionCode='3' versionName='0.3'" "$work/badging"
if grep -qE 'application-debuggable|android.permission.INTERNET' "$work/badging"; then exit 1; fi
(cd signed && sha256sum "$name" > "$name.sha256")
