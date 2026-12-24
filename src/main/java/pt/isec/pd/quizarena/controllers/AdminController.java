package pt.isec.pd.quizarena.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import pt.isec.pd.quizarena.dto.ApiError;

@Tag(name = "Administration")
@RestController
@RequestMapping("/api/v1/admin")
public class AdminController {

    @Operation(summary = "List all users", description = "Not implemented yet (returns 501).")
    @GetMapping("/users")
    public ResponseEntity<ApiError> listUsers() {
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).body(ApiError.notImplemented());
    }

    @Operation(summary = "Block, unblock or change the role of a user", description = "Not implemented yet (returns 501).")
    @PatchMapping("/users/{userId}")
    public ResponseEntity<ApiError> updateUser(@PathVariable("userId") String userId) {
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).body(ApiError.notImplemented());
    }

    @Operation(summary = "Create a subject", description = "Not implemented yet (returns 501).")
    @PostMapping("/subjects")
    public ResponseEntity<ApiError> createSubject() {
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).body(ApiError.notImplemented());
    }

    @Operation(summary = "Delete a document", description = "Not implemented yet (returns 501).")
    @DeleteMapping("/documents/{documentId}")
    public ResponseEntity<ApiError> deleteDocument(@PathVariable("documentId") String documentId) {
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).body(ApiError.notImplemented());
    }

    @Operation(summary = "Force-close a room", description = "Not implemented yet (returns 501).")
    @DeleteMapping("/rooms/{roomId}")
    public ResponseEntity<ApiError> forceCloseRoom(@PathVariable("roomId") String roomId) {
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).body(ApiError.notImplemented());
    }

    @Operation(summary = "List the reports of AI question errors", description = "Not implemented yet (returns 501).")
    @GetMapping("/error-reports")
    public ResponseEntity<ApiError> listErrorReports() {
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).body(ApiError.notImplemented());
    }

    @Operation(summary = "Get one error report", description = "Not implemented yet (returns 501).")
    @GetMapping("/error-reports/{reportId}")
    public ResponseEntity<ApiError> getErrorReport(@PathVariable("reportId") String reportId) {
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).body(ApiError.notImplemented());
    }

    @Operation(summary = "Update the status of an error report", description = "Not implemented yet (returns 501).")
    @PatchMapping("/error-reports/{reportId}")
    public ResponseEntity<ApiError> updateErrorReport(@PathVariable("reportId") String reportId) {
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).body(ApiError.notImplemented());
    }
}