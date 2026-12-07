package io.github.hammad4477.shipment.shipment;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;

/**
 * Generates tracking numbers like "SHP-7K2QX9M4". Letters that are easy to
 * confuse (0/O, 1/I) are left out because people read these over the phone.
 */
@Component
public class TrackingNumberGenerator {

    private static final char[] ALPHABET = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ".toCharArray();
    private static final int LENGTH = 8;

    private final SecureRandom random = new SecureRandom();

    public String next() {
        StringBuilder sb = new StringBuilder("SHP-");
        for (int i = 0; i < LENGTH; i++) {
            sb.append(ALPHABET[random.nextInt(ALPHABET.length)]);
        }
        return sb.toString();
    }
}
