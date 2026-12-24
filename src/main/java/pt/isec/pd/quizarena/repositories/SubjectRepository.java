package pt.isec.pd.quizarena.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import pt.isec.pd.quizarena.entities.Subject;
import java.util.List;

public interface SubjectRepository extends JpaRepository<Subject, String> {
    List<Subject> findByCourseIgnoreCase(String course);
    List<Subject> findByYear(int year);
    List<Subject> findByCourseIgnoreCaseAndYear(String course, int year);
}