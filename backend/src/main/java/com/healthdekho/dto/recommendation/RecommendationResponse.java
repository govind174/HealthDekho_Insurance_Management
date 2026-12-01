package com.healthdekho.dto.recommendation;

import java.util.List;

public record RecommendationResponse(
        int calculatedAge,
        String customerGoal,
        String aiModel,
        List<RecommendationItemDto> recommendations
) {
}
