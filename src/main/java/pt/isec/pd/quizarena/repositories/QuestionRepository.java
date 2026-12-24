package pt.isec.pd.quizarena.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import pt.isec.pd.quizarena.entities.Question;
import java.util.List;
import java.util.Optional;

public interface QuestionRepository extends JpaRepository<Question, String> {
    List<Question> findByQuizIdOrderByPositionAsc(String quizId);
    Optional<Question> findByQuizIdAndPosition(String quizId, int position);
}