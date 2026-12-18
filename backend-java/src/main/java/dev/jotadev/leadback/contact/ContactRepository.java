package dev.jotadev.leadback.contact;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface ContactRepository extends JpaRepository<Contact, UUID>, JpaSpecificationExecutor<Contact> {

    Optional<Contact> findByIdAndCompanyId(UUID id, UUID companyId);

    boolean existsByCompanyIdAndPhone(UUID companyId, String phone);

    boolean existsByCompanyIdAndPhoneAndIdNot(UUID companyId, String phone, UUID id);

    List<Contact> findByCompanyIdAndIdIn(UUID companyId, Collection<UUID> ids);
}
