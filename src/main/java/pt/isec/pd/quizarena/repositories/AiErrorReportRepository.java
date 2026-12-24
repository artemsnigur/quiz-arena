package pt.isec.pd.quizarena.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import pt.isec.pd.quizarena.entities.AiErrorReport;

public interface AiErrorReportRepository extends JpaRepository<AiErrorReport, String> {
    boolean existsByQuestionIdAndReportedById(String questionId, String userId);
}