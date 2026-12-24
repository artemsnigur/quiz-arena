package pt.isec.pd.quizarena.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import pt.isec.pd.quizarena.entities.Attempt;
import java.util.List;
import java.util.Optional;

public interface AttemptRepository extends JpaRepository<Attempt, String> {
    Optional<Attempt> findByQuizIdAndUserId(String quizId, String userId);
    List<Attempt> findByUserId(String userId);
    long countByQuizIdAndStatus(String quizId, String status);
    List<Attempt> findByQuizIdAndStatus(String quizId, String status);
}