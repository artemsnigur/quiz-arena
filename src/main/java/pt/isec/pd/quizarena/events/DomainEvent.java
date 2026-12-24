package pt.isec.pd.quizarena.events;

import java.time.Instant;

// Data sent to every observer: who, when, what happened and the result
public record DomainEvent(String eventType, String userEmail, String timestamp,
                          String outcome, String details) {

    public static DomainEvent of(String eventType, String userEmail, String outcome, String details) {
        return new DomainEvent(eventType,
                userEmail != null ? userEmail : "unknown",
                Instant.now().toString(),
                outcome,
                details != null ? details : "");
    }
}
