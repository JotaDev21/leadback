package dev.jotadev.leadback.user;

import dev.jotadev.leadback.shared.security.AuthenticatedUser;
import dev.jotadev.leadback.user.dto.CreateUserRequest;
import dev.jotadev.leadback.user.dto.UserResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
@Tag(name = "Equipe")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/me")
    @Operation(summary = "Usuário autenticado")
    public UserResponse me(AuthenticatedUser me) {
        return userService.me(me);
    }

    @GetMapping
    @Operation(summary = "Equipe da empresa")
    public List<UserResponse> list(AuthenticatedUser me) {
        return userService.list(me);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('OWNER')")
    @Operation(summary = "Adiciona alguém à equipe (owner)")
    public UserResponse create(AuthenticatedUser me, @Valid @RequestBody CreateUserRequest request) {
        return userService.create(me, request);
    }

    @PatchMapping("/{id}/deactivate")
    @PreAuthorize("hasRole('OWNER')")
    @Operation(summary = "Desativa alguém da equipe (owner)")
    public UserResponse deactivate(AuthenticatedUser me, @PathVariable UUID id) {
        return userService.deactivate(me, id);
    }
}
