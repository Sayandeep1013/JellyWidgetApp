# Release signing

The [release workflow](https://github.com/Sayandeep1013/JellyWidgetApp/actions/workflows/release.yml) runs on main.
It builds the APK, runs the release unit tests and lint, signs and verifies the APK,
and installs the signed candidate on Android 11 and 15 before publishing to GitHub Releases.

## First release

1. Generate a new random password with at least 40 characters. Save it in a password manager with a secure backup.
2. Add it as an Actions repository secret named `JELLY_SIGNING_PASSWORD`. Never commit or paste that password into a workflow input.
3. Run **Release v0.3** on main. The job generates an RSA-4096 PKCS12 identity, encrypts the keystore with GnuPG and stores the encrypted backup, marker and public SHA-256 fingerprint in `signing/`. Keep an additional offline copy of that folder.
4. Check **Releases** for the APK and checksum. If the secret is absent, a disposable test key exercises the signing and emulator steps. That build is never published.

The encrypted backup is public. Keep its independent, high-entropy password private.
The repository secret cannot be read back through the GitHub UI. Losing both the password
and its backup prevents signing future updates. Restrict write access to main, require
review of workflow changes and never run untrusted code in the signing job.

## Future versions

Keep the same application ID, encrypted backup, fingerprint and password. Update the
version code, name, tag, filenames, release notes and expected version assertions before
the next release. Never overwrite a tag or regenerate the key to fix a password mismatch.
A changed signing key prevents upgrades.

## Verify a download

```sh
sha256sum -c Jelly-Widgets-v0.3.apk.sha256
apksigner verify --verbose --print-certs Jelly-Widgets-v0.3.apk
```

Compare the signing certificate SHA-256 digest against the trusted copy of
`signing/certificate.sha256`. For recovery, decrypt `signing/jelly.p12.gpg` with GnuPG
in a private directory on a trusted computer. The alias is `jelly`. The internal
PKCS12 password is the base64-encoded binary SHA-256 digest of the exact UTF-8 secret
without a trailing newline. See `release/sign.sh` for the command. Never commit
the decrypted keystore.
