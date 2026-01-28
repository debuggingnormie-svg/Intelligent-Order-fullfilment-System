package com.shopsphere.api.controllers;

import com.shopsphere.api.dto.requestDTO.StockUpdateRequestDTO;
import com.shopsphere.api.dto.responseDTO.InventoryResponseDTO;
import com.shopsphere.api.services.InventoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/inventory")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
@Slf4j
@Tag(name = "Inventory", description = "Endpoints for checking and updating product inventory")
public class InventoryController {

    private final InventoryService inventoryService;

    @GetMapping("/{productId}")
    @Operation(summary = "Get inventory", description = "Retrieves current stock for a specific product.")
    public ResponseEntity<InventoryResponseDTO> getInventory(@PathVariable String productId) {
        log.debug("Fetching inventory for product ID: {}", productId);
        return ResponseEntity.ok(inventoryService.getInventory(productId));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{productId}")
    @Operation(summary = "Update inventory", description = "Updates stock level for a product.")
    public ResponseEntity<InventoryResponseDTO> updateInventory(@PathVariable String productId,
            @RequestBody StockUpdateRequestDTO request) {
        log.info("Updating inventory for product ID: {}", productId);
        return ResponseEntity.ok(inventoryService.updateInventory(productId, request));
    }
}
