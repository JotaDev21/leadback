package dev.jotadev.leadback.auth;

import dev.jotadev.leadback.auth.dto.LoginRequest;
import dev.jotadev.leadback.auth.dto.RegisterRequest;
import dev.jotadev.leadback.auth.dto.TokenResponse;
import dev.jotadev.leadback.company.AutomationRule;
import dev.jotadev.leadback.company.AutomationRuleRepository;
import dev.jotadev.leadback.company.Company;
import dev.jotadev.leadback.company.CompanyRepository;
import dev.jotadev.leadback.company.Subscription;
import dev.jotadev.leadback.company.SubscriptionRepository;
import dev.jotadev.leadback.shared.error.BusinessException;
import dev.jotadev.leadback.shared.error.ErrorCode;
import dev.jotadev.leadback.user.Role;
import dev.jotadev.leadback.user.User;
import dev.jotadev.leadback.user.UserRepository;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final CompanyRepository companies;
    private final UserRepository users;
    private final AutomationRuleRepository rules;
    private final SubscriptionRepository subscriptions;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService tokens;
    /** Hash fixo usado quando o e-mail não existe, para o login levar o mesmo tempo nos dois casos. */
    private final String dummyHash;

    public AuthService(CompanyRepository companies, UserRepository users, AutomationRuleRepository rules,
                       SubscriptionRepository subscriptions, PasswordEncoder passwordEncoder, JwtTokenService tokens) {
        this.companies = companies;
        this.users = users;
        this.rules = rules;
        this.subscriptions = subscriptions;
        this.passwordEncoder = passwordEncoder;
        this.tokens = tokens;
        this.dummyHash = passwordEncoder.encode("leadback-timing-equalizer");
    }

    /**
     * Mesmo efeito do trigger {@code provision_user} do LeadBack, numa transação só: empresa nova,
     * usuário owner, regras de 24h (ligada), 72h e 7 dias (desligadas) e assinatura demo inativa.
     */
    @Transactional
    public TokenResponse register(RegisterRequest request) {
        String email = User.normalizeEmail(request.email());
        if (users.existsByEmailIgnoreCase(email)) {
            throw new BusinessException(ErrorCode.EMAIL_ALREADY_REGISTERED, "E-mail já cadastrado.");
        }
        Company company = companies.save(Company.named(request.companyName()));
        User owner = users.save(new User(company.getId(), request.name(), email,
                passwordEncoder.encode(request.password()), Role.OWNER));
        rules.saveAll(AutomationRule.defaultsFor(company.getId()));
        subscriptions.save(new Subscription(company.getId()));
        log.info("Empresa provisionada: companyId={} ownerId={}", company.getId(), owner.getId());
        return tokens.issueFor(owner);
    }

    @Transactional(readOnly = true)
    public TokenResponse login(LoginRequest request) {
        Optional<User> found = users.findByEmail(User.normalizeEmail(request.email()));
        String hash = found.map(User::getPasswordHash).orElse(dummyHash);
        boolean passwordMatches = passwordEncoder.matches(request.password(), hash);

        if (found.isEmpty() || !passwordMatches || !found.get().isActive()) {
            // Mesma resposta para e-mail inexistente, senha errada e usuário desativado.
            log.warn("Falha de login para email={}", maskEmail(request.email()));
            throw new BusinessException(ErrorCode.INVALID_CREDENTIALS, "E-mail ou senha inválidos.");
        }
        User user = found.get();
        log.info("Login ok: userId={} companyId={}", user.getId(), user.getCompanyId());
        return tokens.issueFor(user);
    }

    static String maskEmail(String email) {
        int at = email == null ? -1 : email.indexOf('@');
        if (at <= 1) {
            return "***";
        }
        return email.charAt(0) + "***" + email.substring(at);
    }
}
