package com.globalcorp.heritage.support;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

/**
 * Stable seeds for fake data. The same username always produces the same generated
 * customer, even after a restart in in-memory mode, which keeps demos repeatable.
 * Every Globalcorp service uses the same derivation: the most significant 64 bits of a
 * type-3 (MD5) UUID of {@code "<domain>:<username>"}.
 */
public final class Seeds {

    private Seeds() {
    }

    public static long forUser(String domain, String username) {
        byte[] key = (domain + ":" + username).getBytes(StandardCharsets.UTF_8);
        return UUID.nameUUIDFromBytes(key).getMostSignificantBits();
    }
}
