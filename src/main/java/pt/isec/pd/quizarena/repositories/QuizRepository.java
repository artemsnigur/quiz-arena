package pt.isec.pd.quizarena.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import pt.isec.pd.quizarena.entities.Quiz;
import java.util.List;
import java.util.Optional;

public interface QuizRepository extends JpaRepository<Quiz, String> {
    List<Quiz> findByRoomIdOrderByCreatedAtDesc(String roomId);
    Optional<Quiz> findByRoomIdAndStatus(String roomId, String status);
}