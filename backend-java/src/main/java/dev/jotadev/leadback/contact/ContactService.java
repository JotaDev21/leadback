package dev.jotadev.leadback.contact;

import dev.jotadev.leadback.contact.dto.ContactRequest;
import dev.jotadev.leadback.contact.dto.ContactResponse;
import dev.jotadev.leadback.shared.error.BusinessException;
import dev.jotadev.leadback.shared.error.ErrorCode;
import dev.jotadev.leadback.shared.error.NotFoundException;
import dev.jotadev.leadback.shared.security.AuthenticatedUser;
import dev.jotadev.leadback.shared.web.PageResponse;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Equivale à policy contacts_access: qualquer pessoa da empresa lê e altera os contatos da empresa. */
@Service
public class ContactService {

    private static final Logger log = LoggerFactory.getLogger(ContactService.class);
    private static final String DUPLICATE_PHONE_CONSTRAINT = "ux_contacts_company_phone";

    private final ContactRepository contacts;

    public ContactService(ContactRepository contacts) {
        this.contacts = contacts;
    }

    /** Ponto único de acesso a contato: de outra empresa responde 404, sem revelar que existe. */
    @Transactional(readOnly = true)
    public Contact require(AuthenticatedUser me, UUID contactId) {
        return contacts.findByIdAndCompanyId(contactId, me.companyId())
                .orElseThrow(() -> new NotFoundException("Contato", contactId));
    }

    @Transactional
    public ContactResponse create(AuthenticatedUser me, ContactRequest request) {
        String phone = PhoneNumber.normalize(request.phone());
        if (contacts.existsByCompanyIdAndPhone(me.companyId(), phone)) {
            throw duplicatePhone();
        }
        Contact contact = save(new Contact(me.companyId(), request.name(), phone));
        log.info("Contato criado: contactId={} companyId={}", contact.getId(), me.companyId());
        return ContactResponse.from(contact);
    }

    @Transactional(readOnly = true)
    public PageResponse<ContactResponse> list(AuthenticatedUser me, String q, int page, int size) {
        Specification<Contact> spec = Specification.allOf(
                ContactSpecifications.inCompany(me.companyId()), ContactSpecifications.matching(q));
        return PageResponse.of(contacts.findAll(spec, PageRequest.of(page, size, Sort.by("name"))),
                ContactResponse::from);
    }

    @Transactional(readOnly = true)
    public ContactResponse get(AuthenticatedUser me, UUID contactId) {
        return ContactResponse.from(require(me, contactId));
    }

    @Transactional
    public ContactResponse update(AuthenticatedUser me, UUID contactId, ContactRequest request) {
        Contact contact = require(me, contactId);
        String phone = PhoneNumber.normalize(request.phone());
        if (contacts.existsByCompanyIdAndPhoneAndIdNot(me.companyId(), phone, contactId)) {
            throw duplicatePhone();
        }
        contact.update(request.name(), phone);
        return ContactResponse.from(save(contact));
    }

    /** Apaga o contato e, pelo ON DELETE CASCADE do schema, conversas, oportunidades e follow-ups dele. */
    @Transactional
    public void delete(AuthenticatedUser me, UUID contactId) {
        contacts.delete(require(me, contactId));
        log.info("Contato removido: contactId={} por userId={}", contactId, me.userId());
    }

    private Contact save(Contact contact) {
        try {
            return contacts.saveAndFlush(contact);
        } catch (DataIntegrityViolationException ex) {
            if (ex.getMessage() != null && ex.getMessage().contains(DUPLICATE_PHONE_CONSTRAINT)) {
                throw duplicatePhone();
            }
            throw ex;
        }
    }

    private static BusinessException duplicatePhone() {
        return new BusinessException(ErrorCode.CONTACT_DUPLICATE_PHONE,
                "Já existe um contato com este telefone na sua empresa.");
    }
}
