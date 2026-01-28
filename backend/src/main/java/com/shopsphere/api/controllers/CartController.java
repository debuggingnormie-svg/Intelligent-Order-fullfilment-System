package com.shopsphere.api.controllers;

import com.shopsphere.api.dto.requestDTO.AddToCartRequestDTO;
import com.shopsphere.api.dto.requestDTO.UpdateCartItemRequestDTO;
import com.shopsphere.api.dto.responseDTO.CartResponseDTO;
import com.shopsphere.api.entity.User;
import com.shopsphere.api.services.CartService;
import com.shopsphere.api.services.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cart")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
@Slf4j
@Tag(name = "Cart", description = "Endpoints for managing the user's shopping cart")
public class CartController {

    private final CartService cartService;
    private final UserService userService;

    private Long getAuthenticatedUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new RuntimeException("User not authenticated");
        }
        String email = authentication.getName();
        User user = userService.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found: " + email));
        return user.getId();
    }

    @GetMapping
    @Operation(summary = "Get user cart", description = "Retrieves the current shopping cart for the authenticated user.")
    public ResponseEntity<CartResponseDTO> getCart() {
        Long userId = getAuthenticatedUserId();
        log.info("Fetching cart for user ID: {}", userId);
        return ResponseEntity.ok(cartService.getCart(userId));
    }

    @PostMapping("/add")
    @Operation(summary = "Add item to cart", description = "Adds a product to the user's cart.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Item added successfully"),
            @ApiResponse(responseCode = "404", description = "Product not found")
    })
    public ResponseEntity<CartResponseDTO> addToCart(@RequestBody AddToCartRequestDTO request) {
        Long userId = getAuthenticatedUserId();
        log.info("Adding item to cart for user ID: {}, Product ID: {}", userId, request.getProductId());
        return ResponseEntity.ok(cartService.addToCart(userId, request));
    }

    @PutMapping("/update/{itemId}")
    @Operation(summary = "Update cart item", description = "Updates the quantity of a specific item in the cart.")
    public ResponseEntity<CartResponseDTO> updateCartItem(@PathVariable Long itemId,
            @RequestBody UpdateCartItemRequestDTO request) {
        Long userId = getAuthenticatedUserId();
        log.info("Updating cart item ID: {} for user ID: {}", itemId, userId);
        return ResponseEntity.ok(cartService.updateCartItem(userId, itemId, request));
    }

    @DeleteMapping("/remove/{itemId}")
    @Operation(summary = "Remove item from cart", description = "Removes a specific item from the cart.")
    public ResponseEntity<CartResponseDTO> removeFromCart(@PathVariable Long itemId) {
        Long userId = getAuthenticatedUserId();
        log.info("Removing cart item ID: {} for user ID: {}", itemId, userId);
        return ResponseEntity.ok(cartService.removeFromCart(userId, itemId));
    }

    @DeleteMapping("/clear")
    @Operation(summary = "Clear cart", description = "Removes all items from the user's cart.")
    public ResponseEntity<Void> clearCart() {
        Long userId = getAuthenticatedUserId();
        log.info("Clearing cart for user ID: {}", userId);
        cartService.clearCart(userId);
        return ResponseEntity.ok().build();
    }
}
