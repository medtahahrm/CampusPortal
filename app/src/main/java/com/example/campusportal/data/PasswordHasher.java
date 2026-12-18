package com.example.campusportal.data;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.security.spec.KeySpec;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Hachage des mots de passe (PBKDF2 + sel aléatoire de 16 octets).
 *
 * Formats stockés :
 *  - actuel : "pbkdf2-sha256$<itérations>$<sel hex>$<hash hex>"  (HMAC-SHA256, Android 8+)
 *  - ancien : "pbkdf2$<itérations>$<sel hex>$<hash hex>"         (HMAC-SHA1, toujours accepté)
 *
 * Les anciens hachages sont recalculés au format actuel à la connexion suivante (voir needsRehash).
 */
public final class PasswordHasher {

    private static final String PREFIX_SHA256 = "pbkdf2-sha256";
    private static final String PREFIX_SHA1 = "pbkdf2";
    private static final String ALGO_SHA256 = "PBKDF2WithHmacSHA256";
    private static final String ALGO_SHA1 = "PBKDF2WithHmacSHA1";

    /** Recommandation OWASP pour PBKDF2-SHA256 : ≥ 600 000 en 2023 côté serveur ;
     *  sur mobile on reste raisonnable pour garder une connexion rapide. */
    static final int ITERATIONS = 60_000;
    private static final int SALT_BYTES = 16;
    private static final int KEY_BITS = 256;

    private static final SecureRandom RANDOM = new SecureRandom();

    private PasswordHasher() {}

    public static String hash(String password) {
        byte[] salt = new byte[SALT_BYTES];
        RANDOM.nextBytes(salt);
        boolean sha256 = isAvailable(ALGO_SHA256);
        String algo = sha256 ? ALGO_SHA256 : ALGO_SHA1;
        String prefix = sha256 ? PREFIX_SHA256 : PREFIX_SHA1;
        byte[] key = derive(algo, password, salt, ITERATIONS);
        return prefix + "$" + ITERATIONS + "$" + toHex(salt) + "$" + toHex(key);
    }

    public static boolean verify(String password, String stored) {
        if (password == null || stored == null) return false;
        String[] parts = stored.split("\\$");
        if (parts.length != 4) return false;
        String algo;
        if (PREFIX_SHA256.equals(parts[0])) algo = ALGO_SHA256;
        else if (PREFIX_SHA1.equals(parts[0])) algo = ALGO_SHA1;
        else return false;
        try {
            int iterations = Integer.parseInt(parts[1]);
            if (iterations < 1 || iterations > 10_000_000) return false;
            byte[] salt = fromHex(parts[2]);
            byte[] expected = fromHex(parts[3]);
            byte[] actual = derive(algo, password, salt, iterations);
            // Comparaison à temps constant (évite les attaques par mesure du temps)
            return MessageDigest.isEqual(expected, actual);
        } catch (IllegalArgumentException | IllegalStateException e) {
            return false;
        }
    }

    /** Vrai si la valeur stockée est déjà un hash (utile pour la migration). */
    public static boolean isHashed(String stored) {
        return stored != null && (stored.startsWith(PREFIX_SHA256 + "$") || stored.startsWith(PREFIX_SHA1 + "$"));
    }

    /** Vrai si le hash utilise un format ou un nombre d'itérations dépassé et doit être recalculé. */
    public static boolean needsRehash(String stored) {
        if (stored == null) return true;
        String[] parts = stored.split("\\$");
        if (parts.length != 4) return true;
        boolean wantSha256 = isAvailable(ALGO_SHA256);
        if (wantSha256 && !PREFIX_SHA256.equals(parts[0])) return true;
        try {
            return Integer.parseInt(parts[1]) < ITERATIONS;
        } catch (NumberFormatException e) {
            return true;
        }
    }

    private static boolean isAvailable(String algo) {
        try {
            SecretKeyFactory.getInstance(algo);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private static byte[] derive(String algo, String password, byte[] salt, int iterations) {
        try {
            KeySpec spec = new PBEKeySpec(password.toCharArray(), salt, iterations, KEY_BITS);
            return SecretKeyFactory.getInstance(algo).generateSecret(spec).getEncoded();
        } catch (Exception e) {
            throw new IllegalStateException("PBKDF2 indisponible", e);
        }
    }

    private static String toHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(Character.forDigit((b >> 4) & 0xF, 16));
            sb.append(Character.forDigit(b & 0xF, 16));
        }
        return sb.toString();
    }

    private static byte[] fromHex(String hex) {
        if (hex.length() % 2 != 0) throw new IllegalArgumentException("hex invalide");
        byte[] out = new byte[hex.length() / 2];
        for (int i = 0; i < out.length; i++) {
            out[i] = (byte) Integer.parseInt(hex.substring(i * 2, i * 2 + 2), 16);
        }
        return out;
    }
}
