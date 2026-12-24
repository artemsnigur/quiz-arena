package pt.isec.pd.quizarena.controllers;

import org.springframework.beans.factory.annotation.Autowired;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import pt.isec.pd.quizarena.dto.ApiError;
import pt.isec.pd.quizarena.dto.DocumentResponse;
import pt.isec.pd.quizarena.dto.DocumentTextResponse;
import pt.isec.pd.quizarena.entities.User;
import pt.isec.pd.quizarena.security.AuthenticatedUserService;
import pt.isec.pd.quizarena.services.DocumentService;

import java.util.List;

@Tag(name = "Documents")
@RestController
@RequestMapping("/api/v1")
public class DocumentController {

    private final DocumentService documentService;
    private final AuthenticatedUserService authUserService;

    @Autowired
    public DocumentController(DocumentService documentService,
                              AuthenticatedUserService authUserService) {
        this.documentService = documentService;
        this.authUserService = authUserService;
    }

    @Operation(summary = "List public documents of the enrolled subjects", description = "Not implemented yet (returns 501).")
    @GetMapping("/documents")
    public ResponseEntity<ApiError> listPublicDocuments() {
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).body(ApiError.notImplemented());
    }

    @Operation(summary = "Upload a public document (PDF or TXT, max 10 MiB)")
    @PostMapping(value = "/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<DocumentResponse> uploadPublicDocument(
            Authentication auth,
            @RequestParam("file") MultipartFile file,
            @RequestParam("subjectId") String subjectId) {
        User user = authUserService.getCurrentUser(auth);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(documentService.uploadPublic(user, file, subjectId));
    }

    @Operation(summary = "Get the metadata of a document", description = "Not implemented yet (returns 501).")
    @GetMapping("/documents/{documentId}")
    public ResponseEntity<ApiError> getDocument(@PathVariable("documentId") String documentId) {
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).body(ApiError.notImplemented());
    }

    @Operation(summary = "Download the original file of a document", description = "Not implemented yet (returns 501).")
    @GetMapping("/documents/{documentId}/file")
    public ResponseEntity<ApiError> downloadDocumentFile(@PathVariable("documentId") String documentId) {
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).body(ApiError.notImplemented());
    }

    @Operation(summary = "Get the extracted text of a document")
    @GetMapping("/documents/{documentId}/text")
    public ResponseEntity<DocumentTextResponse> getDocumentText(Authentication auth,
                                                                @PathVariable("documentId") String documentId) {
        User user = authUserService.getCurrentUser(auth);
        return ResponseEntity.ok(documentService.getExtractedText(user, documentId));
    }

    @Operation(summary = "Upload a document to a room (HOST only)")
    @PostMapping(value = "/rooms/{roomId}/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<DocumentResponse> uploadRoomDocument(
            Authentication auth,
            @PathVariable("roomId") String roomId,
            @RequestParam("file") MultipartFile file) {
        User user = authUserService.getCurrentUser(auth);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(documentService.uploadToRoom(user, roomId, file));
    }

    @Operation(summary = "List the documents of a room")
    @GetMapping("/rooms/{roomId}/documents")
    public ResponseEntity<List<DocumentResponse>> listRoomDocuments(Authentication auth,
                                                                    @PathVariable("roomId") String roomId) {
        User user = authUserService.getCurrentUser(auth);
        return ResponseEntity.ok(documentService.listRoomDocuments(user, roomId));
    }

    @Operation(summary = "Publish the room documents to the public repository", description = "Not implemented yet (returns 501).")
    @PostMapping("/rooms/{roomId}/documents/publish")
    public ResponseEntity<ApiError> publishRoomDocuments(@PathVariable("roomId") String roomId) {
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).body(ApiError.notImplemented());
    }
}