package edu.sysu.snowfield.identity.api;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;

import edu.sysu.snowfield.common.web.ApiResponse;
import edu.sysu.snowfield.identity.application.AuthenticatedUser;
import edu.sysu.snowfield.identity.application.AuthenticatedUser.UserSummary;
import edu.sysu.snowfield.identity.application.IdentityApplicationService;
import edu.sysu.snowfield.identity.application.IdentityApplicationService.LoginCommand;
import edu.sysu.snowfield.identity.application.IdentityApplicationService.RegisterCommand;

@RestController
@RequestMapping("/api/v1")
public class IdentityController {

    private final IdentityApplicationService identityService;

    public IdentityController(IdentityApplicationService identityService) {
        this.identityService = identityService;
    }

    @PostMapping(value = "/auth/register", consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiResponse<AuthResponse>> register(@Valid @RequestBody RegisterRequest request) {
        AuthenticatedUser result = identityService.register(new RegisterCommand(
                request.email(), request.password(), request.displayName(), request.phone()));
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(toResponse(result)));
    }

    @PostMapping(value = "/auth/login", consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ApiResponse<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.ok(toResponse(identityService.login(new LoginCommand(request.email(), request.password()))));
    }

    @GetMapping(value = "/users/me", produces = MediaType.APPLICATION_JSON_VALUE)
    @SecurityRequirement(name = "bearerAuth")
    public ApiResponse<UserResponse> currentUser(Authentication authentication) {
        long userId = Long.parseLong(authentication.getName());
        return ApiResponse.ok(toResponse(identityService.currentUser(userId)));
    }

    private static AuthResponse toResponse(AuthenticatedUser result) {
        return new AuthResponse(result.accessToken(), "Bearer", result.expiresAt(), toResponse(result.user()));
    }

    private static UserResponse toResponse(UserSummary user) {
        return new UserResponse(Long.toString(user.userId()), user.email(), user.displayName(), user.phone(),
                user.roles().stream().sorted().toList(), user.createdAt());
    }
}
