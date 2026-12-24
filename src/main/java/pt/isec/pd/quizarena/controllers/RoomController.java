package pt.isec.pd.quizarena.controllers;

import org.springframework.beans.factory.annotation.Autowired;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import pt.isec.pd.quizarena.dto.ApiError;
import pt.isec.pd.quizarena.dto.CreateRoomRequest;
import pt.isec.pd.quizarena.dto.JoinRoomRequest;
import pt.isec.pd.quizarena.dto.PaginatedRooms;
import pt.isec.pd.quizarena.dto.RoomMemberResponse;
import pt.isec.pd.quizarena.dto.RoomResponse;
import pt.isec.pd.quizarena.entities.User;
import pt.isec.pd.quizarena.security.AuthenticatedUserService;
import pt.isec.pd.quizarena.services.RoomService;

import java.util.List;

@Tag(name = "Rooms and Members")
@RestController
@RequestMapping("/api/v1")
public class RoomController {

    private final RoomService roomService;
    private final AuthenticatedUserService authUserService;

    @Autowired
    public RoomController(RoomService roomService, AuthenticatedUserService authUserService) {
        this.roomService = roomService;
        this.authUserService = authUserService;
    }

    @Operation(summary = "Create a study room (the creator becomes HOST)")
    @PostMapping("/rooms")
    public ResponseEntity<RoomResponse> createRoom(Authentication auth,
                                                   @Valid @RequestBody CreateRoomRequest req) {
        User user = authUserService.getCurrentUser(auth);
        return ResponseEntity.status(HttpStatus.CREATED).body(roomService.createRoom(user, req));
    }

    @Operation(summary = "List open PUBLIC rooms of the enrolled subjects (paginated)")
    @GetMapping("/rooms")
    public ResponseEntity<List<RoomResponse>> listPublicRooms(
            Authentication auth,
            @RequestParam(value = "subjectId", required = false) String subjectId,
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "pageSize", defaultValue = "20") int pageSize) {
        User user = authUserService.getCurrentUser(auth);
        PaginatedRooms result = roomService.listPublicRooms(user, subjectId, page, pageSize);

        return ResponseEntity.ok()
                .header("X-Total-Count", String.valueOf(result.totalCount()))
                .header("X-Total-Pages", String.valueOf(result.totalPages()))
                .body(result.items());
    }

    @Operation(summary = "List the open rooms of the user", description = "Not implemented yet (returns 501).")
    @GetMapping("/me/rooms")
    public ResponseEntity<ApiError> getMyRooms() {
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).body(ApiError.notImplemented());
    }

    @Operation(summary = "Join a room with its code (and password if PRIVATE)")
    @PostMapping("/rooms/join")
    public ResponseEntity<RoomResponse> joinRoom(Authentication auth,
                                                 @Valid @RequestBody JoinRoomRequest req) {
        User user = authUserService.getCurrentUser(auth);
        return ResponseEntity.ok(roomService.joinRoom(user, req));
    }

    @Operation(summary = "Get the details of a room")
    @GetMapping("/rooms/{roomId}")
    public ResponseEntity<RoomResponse> getRoom(Authentication auth,
                                                @PathVariable("roomId") String roomId) {
        User user = authUserService.getCurrentUser(auth);
        return ResponseEntity.ok(roomService.getRoom(user, roomId));
    }

    @Operation(summary = "Close a room (HOST only)", description = "Not implemented yet (returns 501).")
    @DeleteMapping("/rooms/{roomId}")
    public ResponseEntity<ApiError> closeRoom(@PathVariable("roomId") String roomId) {
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).body(ApiError.notImplemented());
    }

    @Operation(summary = "List the active members of a room")
    @GetMapping("/rooms/{roomId}/members")
    public ResponseEntity<List<RoomMemberResponse>> getMembers(Authentication auth,
                                                               @PathVariable("roomId") String roomId) {
        User user = authUserService.getCurrentUser(auth);
        return ResponseEntity.ok(roomService.getMembers(user, roomId));
    }

    @Operation(summary = "Leave a room", description = "Not implemented yet (returns 501).")
    @DeleteMapping("/rooms/{roomId}/members/me")
    public ResponseEntity<ApiError> leaveRoom(@PathVariable("roomId") String roomId) {
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).body(ApiError.notImplemented());
    }

    @Operation(summary = "Kick a member from the room (HOST only)", description = "Not implemented yet (returns 501).")
    @DeleteMapping("/rooms/{roomId}/members/{userId}")
    public ResponseEntity<ApiError> kickMember(@PathVariable("roomId") String roomId,
                                           @PathVariable("userId") String userId) {
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).body(ApiError.notImplemented());
    }
}