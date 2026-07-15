package com.bookit.Api.adapters.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.bookit.Api.config.Security.JWTGenerator;
import com.bookit.Api.domain.User;
import com.bookit.Api.infra.repository.RoleRepository;
import com.bookit.Api.infra.repository.UserRepository;
import com.bookit.Api.services.User.UserService;
import com.bookit.Api.services.dto.ErrorResponse;
import com.bookit.Api.services.dto.Auth.UserInfoResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/user")
@Tag(name = "User Account", description = "Endpoints for user account operations")
public class UserController {
    private final UserRepository userRepository;

    @Autowired
    public UserController(AuthenticationManager authenticationManager, UserRepository userRepository,
            RoleRepository roleRepository, PasswordEncoder passwordEncoder,
            JWTGenerator jwtGenerator, UserService userService) {
        this.userRepository = userRepository;
    }

    @GetMapping("get-me")
    @Operation(summary = "Get current user info", description = "Retrieve email, username, and fullname of the authenticated user")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "User info retrieved successfully"),
            @ApiResponse(responseCode = "401", description = "Unauthorized", content = @Content(schema = @Schema(implementation = String.class))),
            @ApiResponse(responseCode = "404", description = "User not found", content = @Content(schema = @Schema(implementation = String.class)))
    })
    public ResponseEntity<?> getMe() {
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            String username = authentication.getName();

            User user = userRepository.findByUsername(username)
                    .orElseThrow(() -> new RuntimeException("User not found"));

            UserInfoResponse response = new UserInfoResponse(
                    user.getUsername(),
                    user.getEmail(),
                    user.getFullname());

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new ErrorResponse(HttpStatus.UNAUTHORIZED, e.getMessage()));
        }
    }
}