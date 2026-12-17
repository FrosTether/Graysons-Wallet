package me.qoin.preview;

import android.app.Activity;
import android.hardware.biometrics.BiometricManager;
import android.hardware.biometrics.BiometricPrompt;
import android.os.CancellationSignal;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.security.spec.ECGenParameterSpec;
import java.util.function.Consumer;

// Device-bound demonstration only. Never used as a confidential spend signature.
final class Approval {
    private static final String PREFIX = "me.qoin.approval.preview.";
    private static final String ALG = "SHA256withECDSA";

    static void test(Activity host, String handle, CancellationSignal cancel, Consumer<String> result) throws Exception {
        BiometricManager bm = host.getSystemService(BiometricManager.class);
        if (bm.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)
                != BiometricManager.BIOMETRIC_SUCCESS) {
            result.accept("Strong biometrics unavailable. Approval blocked.");
            return;
        }
        String alias = PREFIX + handle;
        KeyStore ks = KeyStore.getInstance("AndroidKeyStore");
        ks.load(null);
        if (!ks.containsAlias(alias)) {
            KeyPairGenerator gen = KeyPairGenerator.getInstance("EC","AndroidKeyStore");
            gen.initialize(new KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_SIGN)
                .setAlgorithmParameterSpec(new ECGenParameterSpec("secp256r1"))
                .setDigests(KeyProperties.DIGEST_SHA256)
                .setUserAuthenticationRequired(true)
                .setUserAuthenticationParameters(0,KeyProperties.AUTH_BIOMETRIC_STRONG)
                .setInvalidatedByBiometricEnrollment(true)
                .build());
            gen.generateKeyPair();
        }
        PublicKey pub = ks.getCertificate(alias).getPublicKey();
        Signature operation = Signature.getInstance(ALG);
        operation.initSign((PrivateKey)ks.getKey(alias,null));
        byte[] challenge = new byte[32];
        new SecureRandom().nextBytes(challenge);
        byte[] request = ("QOIN-LOCAL-TEST-v1\000" + handle + ".qoin.me\000self\0000").getBytes(StandardCharsets.US_ASCII);
        BiometricPrompt prompt = new BiometricPrompt.Builder(host)
            .setTitle("Test approval · 0 QOIN")
            .setSubtitle(handle + ".qoin.me to self · offline only")
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
            .setNegativeButton("Cancel",host.getMainExecutor(),(d,w)->result.accept("Cancelled. No approval."))
            .build();
        prompt.authenticate(new BiometricPrompt.CryptoObject(operation), cancel, host.getMainExecutor(),
            new BiometricPrompt.AuthenticationCallback() {
                @Override public void onAuthenticationError(int code, CharSequence message) {
                    result.accept("No approval. " + message);
                }
                @Override public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult auth) {
                    try {
                        Signature signer = auth.getCryptoObject().getSignature();
                        if (cancel.isCanceled() || signer != operation ||
                            !handle.equals(Profile.read(host))) throw new GeneralSecurityException();
                        signer.update(request);
                        signer.update(challenge);
                        byte[] signature = signer.sign();
                        Signature check = Signature.getInstance(ALG);
                        check.initVerify(pub);
                        check.update(request);
                        check.update(challenge);
                        if (!check.verify(signature)) throw new GeneralSecurityException();
                        result.accept("Device key and biometric verified for this test. No transfer.");
                    } catch (Exception ex) {
                        result.accept("Verification failed. No approval.");
                    }
                }
            });
    }
}
