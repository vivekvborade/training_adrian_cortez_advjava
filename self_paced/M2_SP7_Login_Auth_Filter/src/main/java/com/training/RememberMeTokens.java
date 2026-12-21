package com.training;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

// The "remember me" tokens. The cookie holds "selector.validator", two random strings:
//   - selector:  finds the token on the server
//   - validator: the secret part. The server keeps only its SHA-256 hash, like a password,
//                so even someone who could read this map couldn't make a working cookie.
// Each token works ONCE: using it gives a new token. A stolen cookie that has already been
// used by the real owner is worthless, and one used by a thief stops working for the owner,
// which they notice because they have to log in again.
public class RememberMeTokens {
    private record Token(String username, byte[] validatorHash, Instant expires) {
    }

    public record Login(String username, String newCookieValue) {
    }

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Base64.Encoder B64 = Base64.getUrlEncoder().withoutPadding();

    private final Map<String, Token> bySelector = new ConcurrentHashMap<>();
    private final Clock clock;
    private final Duration lifetime;

    public RememberMeTokens(Clock clock, Duration lifetime) {
        this.clock = clock;
        this.lifetime = lifetime;
    }

    public Duration lifetime() {
        return lifetime;
    }

    // a new token for this user; the return value goes into the cookie
    public String issue(String username) {
        String selector = random(12);
        String validator = random(32);
        bySelector.put(selector, new Token(username, sha256(validator), clock.instant().plus(lifetime)));
        return selector + "." + validator;
    }

    // checks a cookie value. If it's good, the old token is gone and a new one is returned.
    public Optional<Login> use(String cookieValue) {
        String[] parts = split(cookieValue);
        if (parts == null) {
            return Optional.empty();
        }
        Token token = bySelector.remove(parts[0]);     // removed first: it can only ever be used once
        if (token == null
                || clock.instant().isAfter(token.expires())
                || !MessageDigest.isEqual(token.validatorHash(), sha256(parts[1]))) {
            return Optional.empty();                    // a wrong validator also kills the token: someone is guessing
        }
        return Optional.of(new Login(token.username(), issue(token.username())));
    }

    // logout: the cookie's token stops working at once
    public void revoke(String cookieValue) {
        String[] parts = split(cookieValue);
        if (parts != null) {
            bySelector.remove(parts[0]);
        }
    }

    int size() {                                        // for the tests
        return bySelector.size();
    }

    private static String[] split(String cookieValue) {
        if (cookieValue == null) {
            return null;
        }
        String[] parts = cookieValue.split("\\.", -1);
        return parts.length == 2 && !parts[0].isEmpty() && !parts[1].isEmpty() ? parts : null;
    }

    private static String random(int bytes) {
        byte[] value = new byte[bytes];
        RANDOM.nextBytes(value);
        return B64.encodeToString(value);
    }

    private static byte[] sha256(String value) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
