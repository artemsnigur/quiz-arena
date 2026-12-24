package pt.isec.pd.quizarena.services;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pt.isec.pd.quizarena.dto.SubjectResponse;
import pt.isec.pd.quizarena.entities.Enrollment;
import pt.isec.pd.quizarena.entities.Subject;
import pt.isec.pd.quizarena.entities.User;
import pt.isec.pd.quizarena.exceptions.ApiException;
import pt.isec.pd.quizarena.repositories.EnrollmentRepository;
import pt.isec.pd.quizarena.repositories.SubjectRepository;

import java.util.ArrayList;
import java.util.List;

@Service
public class SubjectService {

    private final SubjectRepository subjectRepository;
    private final EnrollmentRepository enrollmentRepository;

    @Autowired
    public SubjectService(SubjectRepository subjectRepository,
                          EnrollmentRepository enrollmentRepository) {
        this.subjectRepository = subjectRepository;
        this.enrollmentRepository = enrollmentRepository;
    }

    public List<SubjectResponse> listSubjects(String course, Integer year) {
        List<Subject> subjects;
        if (course != null && year != null) {
            subjects = subjectRepository.findByCourseIgnoreCaseAndYear(course.trim(), year);
        } else if (course != null) {
            subjects = subjectRepository.findByCourseIgnoreCase(course.trim());
        } else if (year != null) {
            subjects = subjectRepository.findByYear(year);
        } else {
            subjects = subjectRepository.findAll();
        }

        List<SubjectResponse> result = new ArrayList<>();
        for (Subject s : subjects) {
            result.add(toDto(s));
        }
        return result;
    }

    public List<SubjectResponse> getMySubjects(User user) {
        List<SubjectResponse> result = new ArrayList<>();
        for (Enrollment e : enrollmentRepository.findByUserId(user.getId())) {
            result.add(toDto(e.getSubject()));
        }
        return result;
    }

    // Replaces all enrollments of the user with the given list of subjects
    @Transactional
    public List<SubjectResponse> replaceMySubjects(User user, List<String> subjectIds) {
        List<String> seenIds = new ArrayList<>();
        List<Subject> newSubjects = new ArrayList<>();
        for (String subjectId : subjectIds) {
            if (seenIds.contains(subjectId)) {
                continue; // ignore repeated ids
            }
            Subject subject = subjectRepository.findById(subjectId).orElse(null);
            if (subject == null) {
                throw new ApiException(HttpStatus.NOT_FOUND, "SUBJECT_NOT_FOUND",
                        "Subject not found: " + subjectId);
            }
            seenIds.add(subjectId);
            newSubjects.add(subject);
        }

        enrollmentRepository.deleteByUserId(user.getId());

        List<SubjectResponse> result = new ArrayList<>();
        for (Subject subject : newSubjects) {
            enrollmentRepository.save(new Enrollment(user, subject));
            result.add(toDto(subject));
        }
        return result;
    }

    private SubjectResponse toDto(Subject s) {
        return new SubjectResponse(s.getId(), s.getName(), s.getCourse(), s.getYear());
    }
}
