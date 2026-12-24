package pt.isec.pd.quizarena.entities;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "rooms")
public class Room {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(nullable = false, unique = true)
    private String code; // Format QZ-XXXX

    @Column(nullable = false)
    private String name;

    @ManyToOne(optional = false)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

    @Column(nullable = false)
    private String visibility; // PUBLIC or PRIVATE

    private String passwordHash; // Only if PRIVATE (BCrypt)

    @Column(nullable = false)
    private String status = "OPEN"; // OPEN or CLOSED

    private String openQuizId;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant expiresAt;

    @Column(nullable = false)
    private boolean publishDecisionPending = false;

    @Column(nullable = false)
    private boolean generatingQuiz = false;

    private Instant generatingStartedAt;

    public Room() {
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public Subject getSubject() { return subject; }
    public void setSubject(Subject subject) { this.subject = subject; }

    public String getVisibility() { return visibility; }
    public void setVisibility(String visibility) { this.visibility = visibility; }

    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getOpenQuizId() { return openQuizId; }
    public void setOpenQuizId(String openQuizId) { this.openQuizId = openQuizId; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public Instant getExpiresAt() { return expiresAt; }
    public void setExpiresAt(Instant expiresAt) { this.expiresAt = expiresAt; }

    public boolean isPublishDecisionPending() { return publishDecisionPending; }
    public void setPublishDecisionPending(boolean publishDecisionPending) { this.publishDecisionPending = publishDecisionPending; }

    public boolean isGeneratingQuiz() { return generatingQuiz; }
    public void setGeneratingQuiz(boolean generatingQuiz) { this.generatingQuiz = generatingQuiz; }

    public Instant getGeneratingStartedAt() { return generatingStartedAt; }
    public void setGeneratingStartedAt(Instant generatingStartedAt) { this.generatingStartedAt = generatingStartedAt; }
}