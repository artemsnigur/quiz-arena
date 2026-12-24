package pt.isec.pd.quizarena.controllers;

import org.springframework.beans.factory.annotation.Autowired;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import pt.isec.pd.quizarena.dto.SubjectResponse;
import pt.isec.pd.quizarena.dto.UpdateEnrollmentsRequest;
import pt.isec.pd.quizarena.entities.User;
import pt.isec.pd.quizarena.security.AuthenticatedUserService;
import pt.isec.pd.quizarena.services.SubjectService;

import java.util.List;

@Tag(name = "Subjects and Enrollment")
@RestController
@RequestMapping("/api/v1")
public class SubjectController {

    private final SubjectService subjectService;
    private final AuthenticatedUserService authUserService;

    @Autowired
    public SubjectController(SubjectService subjectService,
                             AuthenticatedUserService authUserService) {
        this.subjectService = subjectService;
        this.authUserService = authUserService;
    }

    @Operation(summary = "List the subject catalog (filter by course and year)")
    @GetMapping("/subjects")
    public ResponseEntity<List<SubjectResponse>> listSubjects(
            @RequestParam(value = "course", required = false) String course,
            @RequestParam(value = "year", required = false) Integer year) {
        return ResponseEntity.ok(subjectService.listSubjects(course, year));
    }

    @Operation(summary = "List the subjects the user is enrolled in")
    @GetMapping("/me/subjects")
    public ResponseEntity<List<SubjectResponse>> getMySubjects(Authentication auth) {
        User user = authUserService.getCurrentUser(auth);
        return ResponseEntity.ok(subjectService.getMySubjects(user));
    }

    @Operation(summary = "Replace the list of enrolled subjects")
    @PutMapping("/me/subjects")
    public ResponseEntity<List<SubjectResponse>> replaceMySubjects(
            Authentication auth,
            @Valid @RequestBody UpdateEnrollmentsRequest req) {
        User user = authUserService.getCurrentUser(auth);
        return ResponseEntity.ok(subjectService.replaceMySubjects(user, req.subjectIds()));
    }
}
