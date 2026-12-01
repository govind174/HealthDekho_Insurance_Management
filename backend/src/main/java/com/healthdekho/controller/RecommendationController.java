package com.healthdekho.controller;

import com.healthdekho.dto.recommendation.RecommendationItemDto;
import com.healthdekho.dto.recommendation.RecommendationRequest;
import com.healthdekho.dto.recommendation.RecommendationResponse;
import com.healthdekho.service.AiRecommendationService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/recommendations")
public class RecommendationController {

    private final AiRecommendationService aiRecommendationService;

    public RecommendationController(AiRecommendationService aiRecommendationService) {
        this.aiRecommendationService = aiRecommendationService;
    }

    @PostMapping("/generate")
    public ResponseEntity<RecommendationResponse> generate(@Valid @RequestBody RecommendationRequest request) {
        return ResponseEntity.ok(aiRecommendationService.generateRecommendations(request));
    }

    @GetMapping("/history")
    public ResponseEntity<List<RecommendationItemDto>> history() {
        return ResponseEntity.ok(aiRecommendationService.getRecommendationHistory());
    }
}
