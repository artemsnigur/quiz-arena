package pt.isec.pd.quizarena.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import pt.isec.pd.quizarena.entities.RoomMember;
import java.util.List;
import java.util.Optional;

public interface RoomMemberRepository extends JpaRepository<RoomMember, String> {
    List<RoomMember> findByRoomIdAndActiveTrueOrderByJoinedAtAsc(String roomId);
    Optional<RoomMember> findByRoomIdAndUserId(String roomId, String userId);
    long countByRoomIdAndActiveTrue(String roomId);
    long countByUserIdAndRoleAndActiveTrueAndRoomStatus(String userId, String role, String status);
    List<RoomMember> findByUserIdAndActiveTrue(String userId);
}