package dev.jotadev.leadback.contact;

import dev.jotadev.leadback.contact.dto.ContactRequest;
import dev.jotadev.leadback.contact.dto.ContactResponse;
import dev.jotadev.leadback.shared.security.AuthenticatedUser;
import dev.jotadev.leadback.shared.web.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/contacts")
@Tag(name = "Contatos")
public class ContactController {

    private final ContactService contactService;

    public ContactController(ContactService contactService) {
        this.contactService = contactService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Cadastra contato (telefone único por empresa)")
    public ContactResponse create(AuthenticatedUser me, @Valid @RequestBody ContactRequest request) {
        return contactService.create(me, request);
    }

    @GetMapping
    @Operation(summary = "Lista contatos; q busca por parte do nome ou do telefone")
    public PageResponse<ContactResponse> list(AuthenticatedUser me,
                                              @RequestParam(required = false) String q,
                                              @RequestParam(defaultValue = "0") @Min(0) int page,
                                              @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return contactService.list(me, q, page, size);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Detalhe do contato")
    public ContactResponse get(AuthenticatedUser me, @PathVariable UUID id) {
        return contactService.get(me, id);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualiza nome e telefone")
    public ContactResponse update(AuthenticatedUser me, @PathVariable UUID id,
                                  @Valid @RequestBody ContactRequest request) {
        return contactService.update(me, id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Remove o contato com conversas, oportunidades e follow-ups")
    public void delete(AuthenticatedUser me, @PathVariable UUID id) {
        contactService.delete(me, id);
    }
}
