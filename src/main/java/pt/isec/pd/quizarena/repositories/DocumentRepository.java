package pt.isec.pd.quizarena.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import pt.isec.pd.quizarena.entities.Document;
import java.util.List;

public interface DocumentRepository extends JpaRepository<Document, String> {
    List<Document> findByRoomIdAndDeletedFalse(String roomId);
    List<Document> findByScopeAndDeletedFalseAndSubjectIdIn(String scope, List<String> subjectIds);
}