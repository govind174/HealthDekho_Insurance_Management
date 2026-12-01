package com.healthdekho.controller;

import com.healthdekho.dto.product.InsuranceProductDto;
import com.healthdekho.entity.PremiumFrequency;
import com.healthdekho.service.ProductService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping("/available")
    public ResponseEntity<List<InsuranceProductDto>> getAvailableProducts(
            @RequestParam(required = false) String policyType,
            @RequestParam(required = false) PremiumFrequency frequency,
            @RequestParam(required = false) Integer termYears
    ) {
        return ResponseEntity.ok(productService.getAvailableProductsForCurrentCustomer(policyType, frequency, termYears));
    }

    @GetMapping("/{productCode}")
    public ResponseEntity<InsuranceProductDto> getProductByCode(@PathVariable String productCode) {
        return ResponseEntity.ok(productService.getProductByCode(productCode));
    }
}
