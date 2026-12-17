# My.Qoin Android preview

The SDK build maps :app to myqoin by default. The old app directory remains
an archive for migration work (-PlegacyQnr). Never distribute it as My.Qoin.
The preview has a new application ID and cannot overwrite a legacy wallet.
It contains no legacy node, miner, microphone or payment backend.

Only the local handle is encrypted by Android Keystore. This metadata is
device-bound, does not prove ownership and is not a wallet backup. Do not
enter secrets. Spend-key import and recovery wait for the audited core.
Studio receives only a public handle in a URL fragment. The user opens
the SoundCloud widget separately without a wallet JavaScript bridge.

The audio choice is a public preference (not key material). Studio receives
the handle and frequency in the fragment. Approval.test on Android 11+ uses
an Android Keystore EC test key requiring strong biometric authentication
per operation. It signs and verifies only a fresh, local zero-value challenge.
There is no real spend path or biometric bypass. Test on hardware for cancel,
failed match, missing enrollment, enrollment change and successful use. No
claim of hardware backing, post-quantum protection or device testing.
