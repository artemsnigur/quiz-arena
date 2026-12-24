package pt.isec.pd.quizarena.entities;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.List;

@Entity
@Table(name = "attempts", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"quiz_id", "user_id"})
})
public class Attempt {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "quiz_id", nullable = false)
    private Quiz quiz;

    @ManyToOne(optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false)
    private String status = "IN_PROGRESS"; // IN_PROGRESS, FINISHED

    @Column(nullable = false)
    private int answered = 0;

    @Column(nullable = false)
    private int total;

    private Integer correctCount;

    private Double score;

    private Long totalTimeMs;

    private Double averageResponseTimeMs;

    private Instant currentQuestionServedAt;

    @Column(nullable = false)
    private Instant startedAt;

    public Attempt() {
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public Quiz getQuiz() { return quiz; }
    public void setQuiz(Quiz quiz) { this.quiz = quiz; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public int getAnswered() { return answered; }
    public void setAnswered(int answered) { this.answered = answered; }

    public int getTotal() { return total; }
    public void setTotal(int total) { this.total = total; }

    public Integer getCorrectCount() { return correctCount; }
    public void setCorrectCount(Integer correctCount) { this.correctCount = correctCount; }

    public Double getScore() { return score; }
    public void setScore(Double score) { this.score = score; }

    public Long getTotalTimeMs() { return totalTimeMs; }
    public void setTotalTimeMs(Long totalTimeMs) { this.totalTimeMs = totalTimeMs; }

    public Double getAverageResponseTimeMs() { return averageResponseTimeMs; }
    public void setAverageResponseTimeMs(Double averageResponseTimeMs) { this.averageResponseTimeMs = averageResponseTimeMs; }

    public Instant getCurrentQuestionServedAt() { return currentQuestionServedAt; }
    public void setCurrentQuestionServedAt(Instant currentQuestionServedAt) { this.currentQuestionServedAt = currentQuestionServedAt; }

    public Instant getStartedAt() { return startedAt; }
    public void setStartedAt(Instant startedAt) { this.startedAt = startedAt; }

    // Ends the attempt: counts correct answers, score (%) and times.
    // Questions without an answer (time over or quiz expired) count as incorrect.
    public void finish(List<Answer> answers) {
        int correct = 0;
        long totalMs = 0;
        for (Answer a : answers) {
            if (a.isCorrect()) {
                correct++;
            }
            totalMs += a.getTimeMs();
        }

        status = "FINISHED";
        currentQuestionServedAt = null;
        correctCount = correct;
        totalTimeMs = totalMs;
        score = total > 0 ? Math.round((correct * 1000.0) / total) / 10.0 : 0.0;
        averageResponseTimeMs = total > 0 ? Math.round((totalMs * 10.0) / total) / 10.0 : 0.0;
    }
}