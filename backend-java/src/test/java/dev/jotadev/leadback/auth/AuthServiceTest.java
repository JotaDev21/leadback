package dev.jotadev.leadback.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import dev.jotadev.leadback.auth.dto.LoginRequest;
import dev.jotadev.leadback.auth.dto.RegisterRequest;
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
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

class AuthServiceTest {

    private final CompanyRepository companies = mock(CompanyRepository.class);
    private final UserRepository users = mock(UserRepository.class);
    private final AutomationRuleRepository rules = mock(AutomationRuleRepository.class);
    private final SubscriptionRepository subscriptions = mock(SubscriptionRepository.class);
    private final PasswordEncoder encoder = mock(PasswordEncoder.class);
    private final JwtTokenService tokens = mock(JwtTokenService.class);
    private AuthService service;

    @BeforeEach
    void setUp() {
        when(encoder.encode(anyString())).thenAnswer(i -> "hash:" + i.getArgument(0));
        when(encoder.matches(anyString(), anyString()))
                .thenAnswer(i -> ("hash:" + i.getArgument(0)).equals(i.getArgument(1)));
        when(companies.save(any())).thenAnswer(i -> {
            Company c = i.getArgument(0);
            ReflectionTestUtils.setField(c, "id", UUID.randomUUID());
            return c;
        });
        when(users.save(any())).thenAnswer(i -> {
            User u = i.getArgument(0);
            ReflectionTestUtils.setField(u, "id", UUID.randomUUID());
            return u;
        });
        service = new AuthService(companies, users, rules, subscriptions, encoder, tokens);
    }

    @Test
    @SuppressWarnings("unchecked")
    void cadastroProvisionaEmpresaOwnerRegrasEAssinatura() {
        service.register(new RegisterRequest("Maria", " Maria@Exemplo.com ", "senhaForte123", null));

        ArgumentCaptor<User> user = ArgumentCaptor.forClass(User.class);
        verify(users).save(user.capture());
        assertThat(user.getValue().getRole()).isEqualTo(Role.OWNER);
        assertThat(user.getValue().getEmail()).isEqualTo("maria@exemplo.com");

        ArgumentCaptor<Company> company = ArgumentCaptor.forClass(Company.class);
        verify(companies).save(company.capture());
        assertThat(company.getValue().getName()).isEqualTo("Minha empresa");

        ArgumentCaptor<List<AutomationRule>> saved = ArgumentCaptor.forClass(List.class);
        verify(rules).saveAll(saved.capture());
        assertThat(saved.getValue()).extracting(AutomationRule::getDelayHours, AutomationRule::isEnabled)
                .containsExactly(org.assertj.core.groups.Tuple.tuple(24, true),
                        org.assertj.core.groups.Tuple.tuple(72, false),
                        org.assertj.core.groups.Tuple.tuple(168, false));
        verify(subscriptions).save(any(Subscription.class));
    }

    @Test
    void emailRepetidoNaoCriaNada() {
        when(users.existsByEmailIgnoreCase("maria@exemplo.com")).thenReturn(true);

        assertThatThrownBy(() -> service.register(
                new RegisterRequest("Maria", "maria@exemplo.com", "senhaForte123", "X")))
                .isInstanceOf(BusinessException.class)
                .extracting("code").isEqualTo(ErrorCode.EMAIL_ALREADY_REGISTERED);
        verify(companies, never()).save(any());
    }

    @Test
    void usuarioDesativadoNaoEntraEMensagemEhAMesma() {
        User user = new User(UUID.randomUUID(), "Ana", "ana@exemplo.com", "hash:senhaForte123", Role.MEMBER);
        user.deactivate();
        when(users.findByEmail("ana@exemplo.com")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> service.login(new LoginRequest("ana@exemplo.com", "senhaForte123")))
                .isInstanceOf(BusinessException.class)
                .hasMessage("E-mail ou senha inválidos.");
        assertThatThrownBy(() -> service.login(new LoginRequest("ninguem@exemplo.com", "senhaForte123")))
                .hasMessage("E-mail ou senha inválidos.");
    }

    @Test
    void emailNoLogFicaMascarado() {
        assertThat(AuthService.maskEmail("maria@exemplo.com")).isEqualTo("m***@exemplo.com");
        assertThat(AuthService.maskEmail("x")).isEqualTo("***");
    }
}
