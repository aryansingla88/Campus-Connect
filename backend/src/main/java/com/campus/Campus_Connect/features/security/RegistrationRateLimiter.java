package com.campus.Campus_Connect.features.security;

import com.campus.Campus_Connect.common.exception.TooManyRequestsException;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Single-instance registration throttling.
 *
 * Limits: 30 attempts per source IP and 5 attempts per email in 15 minutes.
 * The source address is taken from the servlet connection, not from a
 * caller-controlled X-Forwarded-For header.
 */
@Component
public class RegistrationRateLimiter {

    private static final long WINDOW_MILLIS = Duration.ofMinutes(15).toMillis();
    private static final int MAX_PER_IP = 30;
    private static final int MAX_PER_EMAIL = 5;

    private final ConcurrentHashMap<String, AttemptWindow> windows = new ConcurrentHashMap<>();

    public void check(String sourceIp, String email) {
        long now = System.currentTimeMillis();

        consume("ip:" + normalize(sourceIp), MAX_PER_IP, now);
        consume("email:" + normalize(email), MAX_PER_EMAIL, now);

        // Keep the in-memory map bounded when many distinct addresses are seen.
        if (windows.size() > 10_000) {
            windows.forEach((key, window) -> {
                if (now - window.startedAtMillis() >= WINDOW_MILLIS) {
                    windows.remove(key, window);
                }
            });
        }
    }

    private void consume(String key, int limit, long now) {
        AtomicBoolean exceeded = new AtomicBoolean(false);

        windows.compute(key, (ignored, current) -> {
            if (current == null || now - current.startedAtMillis() >= WINDOW_MILLIS) {
                return new AttemptWindow(now, 1);
            }

            if (current.count() >= limit) {
                exceeded.set(true);
                return current;
            }

            return new AttemptWindow(current.startedAtMillis(), current.count() + 1);
        });

        if (exceeded.get()) {
            throw new TooManyRequestsException(
                    "Too many registration attempts. Please wait 15 minutes and try again."
            );
        }
    }

    private String normalize(String value) {
        if (value == null || value.isBlank()) {
            return "unknown";
        }
        return value.trim().toLowerCase(Locale.ROOT);
    }

    private record AttemptWindow(long startedAtMillis, int count) {
    }
}
