package pt.isec.pd.quizarena.security;

import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

// In-memory blacklist of tokens revoked by POST /auth/logout.
// Many requests run at the same time (one thread per request),
// so the methods are synchronized to protect the shared map (PD-4).
@Service
public class TokenBlacklistService {

    // token -> moment when the token expires anyway
    private final Map<String, Instant> revokedTokens = new HashMap<>();

    public synchronized void revoke(String token, Instant expiresAt) {
        removeExpired();
        revokedTokens.put(token, expiresAt);
    }

    public synchronized boolean isRevoked(String token) {
        return revokedTokens.containsKey(token);
    }

    // An expired token is rejected anyway, so it no longer needs to be kept in memory
    private void removeExpired() {
        Instant now = Instant.now();
        Iterator<Map.Entry<String, Instant>> it = revokedTokens.entrySet().iterator();
        while (it.hasNext()) {
            if (it.next().getValue().isBefore(now)) {
                it.remove();
            }
        }
    }
}
