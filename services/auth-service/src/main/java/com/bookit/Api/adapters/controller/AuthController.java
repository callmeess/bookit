package com.bookit.Api.adapters.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.bookit.Api.adapters.DTOs.UsernameCheckResponse;
import com.bookit.Api.infra.repository.RoleRepository;
import com.bookit.Api.infra.repository.UserRepository;
import com.bookit.Api.services.User.UserService;
import com.bookit.Api.services.User.logoutService;
import com.bookit.Api.services.dto.ErrorResponse;
import com.bookit.Api.services.dto.Auth.AuthServiceResult;
import com.bookit.Api.services.dto.Auth.CreateRoleRequest;
import com.bookit.Api.services.dto.Auth.LoginRequestModel;
import com.bookit.Api.services.dto.Auth.RegisterRequestModel;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.security.PermitAll;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentication", description = "Authentication and role management endpoints")
public class AuthController {

    // private final EmailService emailService;
    private final UserService userService;
    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final logoutService logoutService;

    @Value("${app.cookie.secure:true}")
    private boolean cookieSecure;

    @Value("${app.cookie.same-site:None}")
    private String cookieSameSite;

    @Autowired
    public AuthController(RoleRepository roleRepository, UserService userService, UserRepository userRepository,
            logoutService logoutService) {
        this.logoutService = logoutService;
        this.userService = userService;
        this.roleRepository = roleRepository;
        this.userRepository = userRepository;
    }

    // Create a new role
    @PostMapping("role")
    @Operation(summary = "Create role", description = "Create a new role in the system")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Role created"),
            @ApiResponse(responseCode = "400", description = "Invalid request", content = @Content(schema = @Schema(implementation = String.class))),
            @ApiResponse(responseCode = "409", description = "Already exists", content = @Content(schema = @Schema(implementation = String.class)))
    })
    public ResponseEntity<?> createRole(
            @Parameter(description = "Role creation request") @RequestBody CreateRoleRequest request) {
        if (request == null || request.getRoleName() == null || request.getRoleName().isEmpty()) {
            return ResponseEntity.badRequest().body(new ErrorResponse(HttpStatus.BAD_REQUEST, "roleName is required"));
        }

        var existing = roleRepository.findByRoleName(request.getRoleName());
        if (existing != null) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(new ErrorResponse(HttpStatus.CONFLICT, "Role already exists"));
        }

        var role = new com.bookit.Api.domain.Role();
        role.setRoleName(request.getRoleName());
        role.setDescription(request.getDescription());
        roleRepository.save(role);
        return ResponseEntity.status(HttpStatus.CREATED).body(role);
    }

    @PermitAll
    @PostMapping("login")
    @Operation(summary = "User login", description = "Authenticate user and return auth result")
    public ResponseEntity<?> login(
            @Parameter(description = "Login credentials") @RequestBody LoginRequestModel loginDto) {

        if (isMissingCredentials(loginDto)) {
            return ResponseEntity.badRequest().body(new ErrorResponse(HttpStatus.BAD_REQUEST, "Missing Credentials"));
        }

        try {
            AuthServiceResult result = userService.loginUser(loginDto);

            if (!result.isResultState()) {
                return ResponseEntity.badRequest().body(new ErrorResponse(HttpStatus.BAD_REQUEST, result.getMessage()));
            }

            ResponseCookie cookie = ResponseCookie.from("refresh_token", result.getRefreshToken())
                    .httpOnly(true)
                    .secure(cookieSecure)
                    .path("/")
                    .maxAge(7 * 24 * 60 * 60)
                    .sameSite(cookieSameSite)
                    .build();

            result.setRefreshToken(null);

            return ResponseEntity.ok()
                    .header(HttpHeaders.SET_COOKIE, cookie.toString())
                    .body(result);

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(new ErrorResponse(HttpStatus.BAD_REQUEST, "Wrong Credentials"));
        }
    }

    @PermitAll
    @PostMapping("refresh-token")
    @Operation(summary = "Refresh access token", description = "Refresh access token using refresh token cookie")
    public ResponseEntity<?> refreshToken(
            @Parameter(hidden = true) @CookieValue(name = "refresh_token", required = false) String refreshToken) {

        if (refreshToken == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new ErrorResponse(HttpStatus.UNAUTHORIZED, "Refresh token is missing"));
        }

        try {
            AuthServiceResult result = userService.refreshToken(refreshToken);

            if (!result.isResultState()) {
                ResponseCookie cookie = ResponseCookie.from("refresh_token", "")
                        .httpOnly(true)
                        .secure(cookieSecure)
                        .path("/")
                        .maxAge(0)
                        .sameSite(cookieSameSite)
                        .build();

                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .header(HttpHeaders.SET_COOKIE, cookie.toString())
                        .body(new ErrorResponse(HttpStatus.UNAUTHORIZED, result.getMessage()));
            }

            ResponseCookie cookie = ResponseCookie.from("refresh_token", result.getRefreshToken())
                    .httpOnly(true)
                    .secure(cookieSecure)
                    .path("/")
                    .maxAge(7 * 24 * 60 * 60)
                    .sameSite(cookieSameSite)
                    .build();

            result.setRefreshToken(null);

            return ResponseEntity.ok()
                    .header(HttpHeaders.SET_COOKIE, cookie.toString())
                    .body(result);

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new ErrorResponse(HttpStatus.UNAUTHORIZED, e.getMessage()));
        }
    }

    @PostMapping("logout")
    @Operation(summary = "User logout", description = "Logout user and clear refresh token cookie")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Successfully logged out"),
            @ApiResponse(responseCode = "400", description = "Logout failed")
    })
    public ResponseEntity<AuthServiceResult> logout(
            HttpServletRequest request,
            HttpServletResponse response) {

        AuthServiceResult result = new AuthServiceResult();
        result.setResultState(true);
        result.setMessage("Logged out successfully");

        // Call logout service to handle token invalidation and cookie clearing
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        logoutService.logout(request, response, authentication);
        SecurityContextHolder.clearContext();

        return ResponseEntity.ok().body(result);
    }

    @PermitAll
    @Transactional
    @PostMapping("register")
    @Operation(summary = "Register user", description = "Register a new user and assign roles")
    public ResponseEntity<?> register(
            @Parameter(description = "Registration details") @RequestBody RegisterRequestModel registerDto) {

        try {
            AuthServiceResult result = userService.registerUserAndSyncRole(registerDto);
            if (result.isResultState()) {
                result.setMessage("Registered successfully");

                ResponseCookie cookie = ResponseCookie.from("refresh_token", result.getRefreshToken())
                        .httpOnly(true)
                        .secure(cookieSecure)
                        .path("/")
                        .maxAge(7 * 24 * 60 * 60)
                        .sameSite(cookieSameSite)
                        .build();

                result.setRefreshToken(null);

                return ResponseEntity.ok()
                        .header(HttpHeaders.SET_COOKIE, cookie.toString())
                        .body(result);
            }
            return ResponseEntity.badRequest()
                    .body(new ErrorResponse(HttpStatus.BAD_REQUEST, result.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body(new ErrorResponse(HttpStatus.BAD_REQUEST, e.getMessage()));
        }
    }

    @PermitAll
    @GetMapping("check-username/{username}")
    @Operation(summary = "Check username availability", description = "Check if a username already exists in the system")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Username check completed"),
            @ApiResponse(responseCode = "400", description = "Invalid username")
    })
    public ResponseEntity<?> checkUsernameExists(
            @Parameter(description = "Username to check") @PathVariable String username) {
        if (username == null || username.trim().isEmpty()) {
            return ResponseEntity.badRequest().body(new ErrorResponse(HttpStatus.BAD_REQUEST, "Username is required"));
        }

        boolean exists = userRepository.findByUsername(username).isPresent();

        return ResponseEntity.ok(new UsernameCheckResponse(exists, username));
    }

    private boolean isMissingCredentials(LoginRequestModel loginDto) {
        return loginDto == null
                || loginDto.getUsername() == null
                || loginDto.getPassword() == null
                || loginDto.getUsername().isEmpty()
                || loginDto.getPassword().isEmpty();
    }

}
