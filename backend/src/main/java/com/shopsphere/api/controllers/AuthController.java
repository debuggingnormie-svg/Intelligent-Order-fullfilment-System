package com.shopsphere.api.controllers;

import com.shopsphere.api.dto.requestDTO.LoginRequestDTO;
import com.shopsphere.api.dto.requestDTO.RegisterRequestDTO;
import com.shopsphere.api.dto.responseDTO.AuthResponseDTO;
import com.shopsphere.api.dto.responseDTO.UserResponseDTO;
import com.shopsphere.api.entity.User;
import com.shopsphere.api.services.UserService;
import com.shopsphere.api.security.JwtUtils;
import com.shopsphere.api.enums.UserRole;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
@Slf4j
@Tag(name = "Authentication", description = "Endpoints for user registration and login")
public class AuthController {

    private final UserService userService;
    private final JwtUtils jwtUtils;

    @PostMapping("/register")
    @Operation(summary = "Register a new user", description = "Creates a new user account with the provided details.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "User registered successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid input data")
    })
    public ResponseEntity<AuthResponseDTO> register(@RequestBody RegisterRequestDTO request) {
        log.info("Received registration request for email: {}", request.getEmail());
        User userEntity = mapToEntity(request);
        UserResponseDTO createdUser = userService.registerUser(userEntity);

        String token = jwtUtils.generateToken(createdUser.getEmail());
        log.info("User registered successfully: {}", createdUser.getEmail());
        return ResponseEntity.ok(AuthResponseDTO.builder()
                .token(token)
                .user(createdUser)
                .build());
    }

    @PostMapping("/login")
    @Operation(summary = "Login user", description = "Authenticates a user and returns a JWT token.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Login successful"),
            @ApiResponse(responseCode = "401", description = "Invalid credentials")
    })
    public ResponseEntity<AuthResponseDTO> login(@RequestBody LoginRequestDTO request) {
        log.info("Received login request for email: {}", request.getEmail());
        return userService.authenticate(request.getEmail(), request.getPassword())
                .map(user -> {
                    String token = jwtUtils.generateToken(user.getEmail());
                    log.info("User logged in successfully: {}", user.getEmail());
                    return ResponseEntity.ok(AuthResponseDTO.builder()
                            .token(token)
                            .user(UserResponseDTO.fromEntity(user))
                            .build());
                })
                .orElseGet(() -> {
                    log.warn("Login failed for email: {}", request.getEmail());
                    return ResponseEntity.status(401).build();
                });
    }

    private User mapToEntity(RegisterRequestDTO req) {
        return User.builder()
                .name(req.getName())
                .email(req.getEmail())
                .password(req.getPassword())
                .phoneNumber(req.getPhoneNumber())
                .address(req.getAddress())
                .role(UserRole.CUSTOMER)
                .gender(req.getGender())
                .dateOfBirth(req.getDateOfBirth())
                .build();
    }
}
