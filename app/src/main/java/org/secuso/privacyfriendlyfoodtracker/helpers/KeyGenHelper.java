/*
This file is part of Privacy friendly food tracker.

Privacy friendly food tracker is free software: you can redistribute it and/or modify
it under the terms of the GNU General Public License as published by
the Free Software Foundation, either version 3 of the License, or
(at your option) any later version.

Privacy friendly food tracker is distributed in the hope that it will be useful,
but WITHOUT ANY WARRANTY; without even the implied warranty of
MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
GNU General Public License for more details.

You should have received a copy of the GNU General Public License
along with Privacy friendly food tracker.  If not, see <https://www.gnu.org/licenses/>.
*/
package org.secuso.privacyfriendlyfoodtracker.helpers;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.KeyPairGeneratorSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import android.util.Log;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigInteger;
import java.security.GeneralSecurityException;
import java.security.KeyPairGenerator;
import java.security.KeyStore;
import java.security.SecureRandom;
import java.util.Calendar;

import javax.crypto.Cipher;
import javax.crypto.CipherInputStream;
import javax.crypto.CipherOutputStream;
import javax.security.auth.x500.X500Principal;

/**
 * Helper class to generate, retrieve and storing encrypted passphrase into shared memory.
 * Using the tutorial at https://medium.com/@ericfu/securely-storing-secrets-in-an-android-application-501f030ae5a3
 *
 * @author Andre Lutz
 */
public class KeyGenHelper {

    public static final String PREFERENCE_ENCRYPTED_KEY_NAME = "FoodTrackerKey";

    private static final String TAG = "KeyGenHelper";
    private static final String ANDROID_KEY_STORE = "AndroidKeyStore";
    private static final String KEY_ALIAS = "FoodTrackerKeyAlias";
    private static final String SHARED_PREFERENCE_NAME = "FoodTrackerSharedPreferenceName";
    private static final String RSA_MODE = "RSA/ECB/PKCS1Padding";
    private static final int KEY_VALIDITY_YEARS = 30;
    private static final int PASSPHRASE_LENGTH_BYTES = 16;

    private KeyGenHelper() {
    }

    /**
     * @return true if the rsa key exists, false if it does not or the key store cannot be read
     */
    public static boolean isKeyGenerated() {
        try {
            return loadKeyStore().containsAlias(KEY_ALIAS);
        } catch (GeneralSecurityException | IOException e) {
            Log.e(TAG, "Can not check if key exists. Default return false.", e);
            return false;
        }
    }

    /**
     * Generates the rsa key pair if it does not exist.
     */
    public static void generateKey(Context context) throws Exception {
        if (loadKeyStore().containsAlias(KEY_ALIAS)) {
            return;
        }
        KeyPairGenerator generator =
                KeyPairGenerator.getInstance(KeyProperties.KEY_ALGORITHM_RSA, ANDROID_KEY_STORE);
        generator.initialize(createKeySpec(context));
        generator.generateKeyPair();
    }

    /**
     * Generates a random passphrase and stores it encrypted, if none is stored yet.
     * Requires the rsa key (call generateKey first).
     */
    public static void generatePassphrase(Context context) throws Exception {
        SharedPreferences preferences = getPreferences(context);
        if (preferences.getString(PREFERENCE_ENCRYPTED_KEY_NAME, null) != null) {
            return;
        }
        byte[] encryptedPassphrase = rsaEncrypt(createRandomPassphrase());
        preferences.edit()
                .putString(PREFERENCE_ENCRYPTED_KEY_NAME,
                        Base64.encodeToString(encryptedPassphrase, Base64.DEFAULT))
                .apply();
    }

    /**
     * Returns the decrypted passphrase.
     *
     * @throws IllegalStateException if generatePassphrase has never been called
     */
    public static char[] getSecretKeyAsChar(Context context) throws Exception {
        String encryptedPassphrase = getPreferences(context).getString(PREFERENCE_ENCRYPTED_KEY_NAME, null);
        if (encryptedPassphrase == null) {
            throw new IllegalStateException("No passphrase stored: call generatePassphrase first");
        }
        return charFromBytes(rsaDecrypt(Base64.decode(encryptedPassphrase, Base64.DEFAULT)));
    }

    /**
     * Converts each byte to the char with the same unsigned value.
     */
    public static char[] charFromBytes(byte[] bytes) {
        char[] chars = new char[bytes.length];
        for (int i = 0; i < chars.length; i++) {
            chars[i] = (char) (bytes[i] & 0xFF);
        }
        return chars;
    }

    private static KeyStore loadKeyStore() throws GeneralSecurityException, IOException {
        KeyStore keyStore = KeyStore.getInstance(ANDROID_KEY_STORE);
        keyStore.load(null);
        return keyStore;
    }

    private static KeyStore.PrivateKeyEntry loadKeyEntry() throws GeneralSecurityException, IOException {
        return (KeyStore.PrivateKeyEntry) loadKeyStore().getEntry(KEY_ALIAS, null);
    }

    private static SharedPreferences getPreferences(Context context) {
        return context.getSharedPreferences(SHARED_PREFERENCE_NAME, Context.MODE_PRIVATE);
    }

    private static KeyPairGeneratorSpec createKeySpec(Context context) {
        Calendar start = Calendar.getInstance();
        Calendar end = Calendar.getInstance();
        end.add(Calendar.YEAR, KEY_VALIDITY_YEARS);

        return new KeyPairGeneratorSpec.Builder(context)
                .setAlias(KEY_ALIAS)
                .setSubject(new X500Principal("CN=" + KEY_ALIAS))
                .setSerialNumber(BigInteger.TEN)
                .setStartDate(start.getTime())
                .setEndDate(end.getTime())
                .build();
    }

    private static byte[] createRandomPassphrase() {
        byte[] passphrase = new byte[PASSPHRASE_LENGTH_BYTES];
        new SecureRandom().nextBytes(passphrase);
        return passphrase;
    }

    private static byte[] rsaEncrypt(byte[] secret) throws GeneralSecurityException, IOException {
        Cipher cipher = Cipher.getInstance(RSA_MODE);
        cipher.init(Cipher.ENCRYPT_MODE, loadKeyEntry().getCertificate().getPublicKey());

        ByteArrayOutputStream encrypted = new ByteArrayOutputStream();
        try (CipherOutputStream cipherStream = new CipherOutputStream(encrypted, cipher)) {
            cipherStream.write(secret);
        }
        return encrypted.toByteArray();
    }

    private static byte[] rsaDecrypt(byte[] encrypted) throws GeneralSecurityException, IOException {
        Cipher cipher = Cipher.getInstance(RSA_MODE);
        cipher.init(Cipher.DECRYPT_MODE, loadKeyEntry().getPrivateKey());

        try (InputStream cipherStream = new CipherInputStream(new ByteArrayInputStream(encrypted), cipher)) {
            return readAll(cipherStream);
        }
    }

    private static byte[] readAll(InputStream input) throws IOException {
        ByteArrayOutputStream content = new ByteArrayOutputStream();
        int nextByte;
        while ((nextByte = input.read()) != -1) {
            content.write(nextByte);
        }
        return content.toByteArray();
    }
}
