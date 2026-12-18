package dev.jotadev.leadback.user;

import dev.jotadev.leadback.shared.error.BusinessException;
import dev.jotadev.leadback.shared.error.ErrorCode;
import dev.jotadev.leadback.shared.error.NotFoundException;
import dev.jotadev.leadback.shared.security.AuthenticatedUser;
import dev.jotadev.leadback.user.dto.CreateUserRequest;
import dev.jotadev.leadback.user.dto.UserResponse;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private static final Logger log = LoggerFactory.getLogger(UserService.class);

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository users, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    /** O painel só tem o owner. Aqui o owner convida a equipe (o campo agent_count da empresa já previa isso). */
    @Transactional
    public UserResponse create(AuthenticatedUser me, CreateUserRequest request) {
        String email = User.normalizeEmail(request.email());
        if (users.existsByEmailIgnoreCase(email)) {
            throw new BusinessException(ErrorCode.EMAIL_ALREADY_REGISTERED, "E-mail já cadastrado.");
        }
        Role role = request.role() == null ? Role.MEMBER : request.role();
        User user = users.save(new User(me.companyId(), request.name(), email,
                passwordEncoder.encode(request.password()), role));
        log.info("Usuário criado: userId={} role={} por ownerId={}", user.getId(), role, me.userId());
        return UserResponse.from(user);
    }

    /** Equivale à policy users_read: todos da empresa enxergam a equipe. */
    @Transactional(readOnly = true)
    public List<UserResponse> list(AuthenticatedUser me) {
        return users.findAllByCompanyIdOrderByNameAsc(me.companyId()).stream().map(UserResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public UserResponse me(AuthenticatedUser me) {
        return UserResponse.from(find(me, me.userId()));
    }

    @Transactional
    public UserResponse deactivate(AuthenticatedUser me, UUID userId) {
        if (me.userId().equals(userId)) {
            throw new BusinessException(ErrorCode.BUSINESS_RULE_VIOLATION, "Você não pode desativar a si mesmo.");
        }
        User user = find(me, userId);
        user.deactivate();
        log.info("Usuário desativado: userId={} por ownerId={}", userId, me.userId());
        return UserResponse.from(user);
    }

    private User find(AuthenticatedUser me, UUID userId) {
        return users.findByIdAndCompanyId(userId, me.companyId())
                .orElseThrow(() -> new NotFoundException("Usuário", userId));
    }
}
