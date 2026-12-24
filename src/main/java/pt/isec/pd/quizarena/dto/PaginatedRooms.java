package pt.isec.pd.quizarena.dto;

import java.util.List;

public record PaginatedRooms(List<RoomResponse> items, int totalCount, int totalPages) {}
