package dev.spendsense;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** Salted, deliberately slow password hashes. Call these methods off the main thread. */
final class Password {
    static final int MIN_LENGTH = 8;
    private static final int ITERATIONS = 210_000, SALT_BYTES = 16, HASH_BITS = 256;

    private Password() {}

    /** Returns iterations:salt:hash, so the work factor can be raised later. */
    static String hash(String password) {
        byte[] salt = new byte[SALT_BYTES];
        new SecureRandom().nextBytes(salt);
        Base64.Encoder text = Base64.getEncoder();
        return ITERATIONS + ":" + text.encodeToString(salt) + ":" + text.encodeToString(derive(password, salt, ITERATIONS));
    }
    static boolean matches(String password, String stored) {
        String[] parts = stored.split(":");
        if (parts.length != 3) return false;
        Base64.Decoder text = Base64.getDecoder();
        byte[] actual = derive(password, text.decode(parts[1]), Integer.parseInt(parts[0]));
        return MessageDigest.isEqual(text.decode(parts[2]), actual);
    }
    private static byte[] derive(String password, byte[] salt, int iterations) {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, iterations, HASH_BITS);
        try { return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA512").generateSecret(spec).getEncoded(); }
        catch (GeneralSecurityException unavailable) { throw new IllegalStateException(unavailable); }
        finally { spec.clearPassword(); }
    }
}
