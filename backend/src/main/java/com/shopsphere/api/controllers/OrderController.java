package com.shopsphere.api.controllers;

import com.shopsphere.api.dto.requestDTO.OrderRequestDTO;
import com.shopsphere.api.dto.requestDTO.OrderStatusUpdateRequestDTO;
import com.shopsphere.api.dto.responseDTO.OrderResponseDTO;
import com.shopsphere.api.entity.User;
import com.shopsphere.api.services.OrderService;
import com.shopsphere.api.services.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
@Slf4j
@Tag(name = "Order", description = "Endpoints for order processing and management")
public class OrderController {

    private final OrderService orderService;
    private final UserService userService;

    @PostMapping
    @Operation(summary = "Create order", description = "Creates a new order from a request.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Order created successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid order data")
    })
    public ResponseEntity<OrderResponseDTO> createOrder(@RequestBody OrderRequestDTO orderRequest) {
        log.info("Received create order request");
        return ResponseEntity.ok(orderService.createOrder(orderRequest));
    }

    @GetMapping
    @Operation(summary = "Get orders", description = "Retrieves orders. Admin sees all or specific user's orders; users see their own.")
    public ResponseEntity<List<OrderResponseDTO>> getOrders(@RequestParam(required = false) Long userId) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));

        if (!isAdmin) {
            String email = authentication.getName();
            User user = userService.findByEmail(email)
                    .orElseThrow(() -> new RuntimeException("User not found: " + email));
            log.info("Fetching orders for customer: {}", email);
            return ResponseEntity.ok(orderService.getOrdersByUserId(user.getId()));
        }

        if (userId != null) {
            log.info("Admin fetching orders for specific user ID: {}", userId);
            return ResponseEntity.ok(orderService.getOrdersByUserId(userId));
        }
        log.info("Admin fetching all orders");
        return ResponseEntity.ok(orderService.getAllOrders());
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{id}")
    @Operation(summary = "Update order", description = "Admin update of order details.")
    public ResponseEntity<OrderResponseDTO> updateOrder(@PathVariable Long id,
            @RequestBody OrderRequestDTO orderRequest) {
        log.info("Admin updating order ID: {}", id);
        return ResponseEntity.ok(orderService.updateOrder(id, orderRequest));
    }

    @PutMapping("/{id}/status")
    @Operation(summary = "Update order status", description = "Updates the status of an existing order.")
    public ResponseEntity<OrderResponseDTO> updateOrderStatus(@PathVariable Long id,
            @RequestBody OrderStatusUpdateRequestDTO request) {
        log.info("Updating status for order ID: {} to {}", id, request.getStatus());
        return ResponseEntity.ok(orderService.updateOrderStatus(id, request.getStatus()));
    }
}
