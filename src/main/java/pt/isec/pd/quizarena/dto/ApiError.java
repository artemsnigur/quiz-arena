package pt.isec.pd.quizarena.dto;

import java.util.List;
import java.util.UUID;

// Body of every error response (any non-2xx status), as defined in the contract
public record ApiError(
        String code,
        String message,
        String requestId,
        List<ErrorDetail> details
) {

    // Body of the 501 response of the endpoints that are not implemented yet
    public static ApiError notImplemented() {
        String requestId = "req-" + UUID.randomUUID().toString().substring(0, 8);
        return new ApiError("NOT_IMPLEMENTED", "This endpoint is not implemented yet.", requestId, List.of());
    }
}
