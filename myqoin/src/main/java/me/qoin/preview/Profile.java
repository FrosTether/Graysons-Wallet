package me.qoin.preview;

import android.content.Context;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import java.security.KeyStore;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

// Only public profile metadata is supported until the shared wallet API is audited.
final class Profile {
    private static final String NAME = "my.qoin.profile.v1";
    private static final String MODE = "AES/GCM/NoPadding";

    private static SecretKey deviceKey(boolean create) throws Exception {
        KeyStore store = KeyStore.getInstance("AndroidKeyStore");
        store.load(null);
        if (store.containsAlias(NAME)) return (SecretKey)store.getKey(NAME,null);
        if (!create) throw new IllegalStateException();
        KeyGenerator gen = KeyGenerator.getInstance("AES","AndroidKeyStore");
        gen.init(new KeyGenParameterSpec.Builder(NAME,KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
            .setKeySize(256).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build());
        return gen.generateKey();
    }

    static String read(Context context) throws Exception {
        String record = context.getSharedPreferences(NAME,0).getString("profile",null);
        if (record == null) return null;
        byte[] raw = Base64.decode(record,Base64.NO_WRAP);
        if (raw.length < 29 || raw.length > 60) throw new IllegalStateException();
        Cipher c = Cipher.getInstance(MODE);
        c.init(Cipher.DECRYPT_MODE,deviceKey(false),new GCMParameterSpec(128,raw,0,12));
        return new String(c.doFinal(raw,12,raw.length-12),StandardCharsets.UTF_8);
    }

    static void write(Context context,String handle) throws Exception {
        Cipher c = Cipher.getInstance(MODE);
        c.init(Cipher.ENCRYPT_MODE,deviceKey(true));
        byte[] ciphertext = c.doFinal(handle.getBytes(StandardCharsets.UTF_8));
        if (c.getIV().length != 12) throw new IllegalStateException();
        byte[] raw = ByteBuffer.allocate(12+ciphertext.length).put(c.getIV()).put(ciphertext).array();
        if (!context.getSharedPreferences(NAME,0).edit().putString("profile",
            Base64.encodeToString(raw,Base64.NO_WRAP)).commit()) throw new IllegalStateException();
    }
}
