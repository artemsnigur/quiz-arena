package pt.isec.pd.quizarena.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import pt.isec.pd.quizarena.entities.Answer;
import java.util.List;
import java.util.Optional;

public interface AnswerRepository extends JpaRepository<Answer, String> {
    List<Answer> findByAttemptId(String attemptId);
    Optional<Answer> findByAttemptIdAndQuestionId(String attemptId, String questionId);
}