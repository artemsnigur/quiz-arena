package pt.isec.pd.quizarena.services;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import pt.isec.pd.quizarena.dto.UserResponse;
import pt.isec.pd.quizarena.entities.User;
import pt.isec.pd.quizarena.repositories.RoomMemberRepository;

@Service
public class UserService {

    private final RoomMemberRepository roomMemberRepository;

    @Autowired
    public UserService(RoomMemberRepository roomMemberRepository) {
        this.roomMemberRepository = roomMemberRepository;
    }

    public UserResponse toUserResponse(User user) {
        // Number of OPEN rooms where the user is the HOST (max 10)
        int openRooms = (int) roomMemberRepository.countByUserIdAndRoleAndActiveTrueAndRoomStatus(
                user.getId(), "HOST", "OPEN");

        return new UserResponse(
                user.getId(),
                user.getEmail(),
                user.getName(),
                user.getCourse(),
                user.getRole(),
                openRooms
        );
    }
}
