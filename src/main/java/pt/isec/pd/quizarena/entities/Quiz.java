package pt.isec.pd.quizarena.entities;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "quizzes")
public class Quiz {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "room_id", nullable = false)
    private Room room;

    @Column(nullable = false)
    private String title;

    @ManyToMany
    @JoinTable(
            name = "quiz_documents",
            joinColumns = @JoinColumn(name = "quiz_id"),
            inverseJoinColumns = @JoinColumn(name = "document_id")
    )
    private List<Document> documents = new ArrayList<>();

    @Column(nullable = false)
    private String difficulty; // EASY, MEDIUM, HARD

    @Column(nullable = false)
    private boolean devilsAdvocateMode = false;

    @Column(nullable = false)
    private int secondsPerQuestion;

    @Column(nullable = false)
    private Instant expiresAt;

    @Column(nullable = false)
    private String status = "OPEN"; // OPEN, EXPIRED

    @Column(nullable = false)
    private int questionCount;

    @Column(nullable = false)
    private Instant createdAt;

    public Quiz() {
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public Room getRoom() { return room; }
    public void setRoom(Room room) { this.room = room; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public List<Document> getDocuments() { return documents; }
    public void setDocuments(List<Document> documents) { this.documents = documents; }

    public String getDifficulty() { return difficulty; }
    public void setDifficulty(String difficulty) { this.difficulty = difficulty; }

    public boolean isDevilsAdvocateMode() { return devilsAdvocateMode; }
    public void setDevilsAdvocateMode(boolean devilsAdvocateMode) { this.devilsAdvocateMode = devilsAdvocateMode; }

    public int getSecondsPerQuestion() { return secondsPerQuestion; }
    public void setSecondsPerQuestion(int secondsPerQuestion) { this.secondsPerQuestion = secondsPerQuestion; }

    public Instant getExpiresAt() { return expiresAt; }
    public void setExpiresAt(Instant expiresAt) { this.expiresAt = expiresAt; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public int getQuestionCount() { return questionCount; }
    public void setQuestionCount(int questionCount) { this.questionCount = questionCount; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}