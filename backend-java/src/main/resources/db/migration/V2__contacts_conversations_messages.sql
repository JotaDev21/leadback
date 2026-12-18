create table contacts (
    id          uuid primary key,
    company_id  uuid         not null references companies (id) on delete cascade,
    name        varchar(120) not null,
    -- Normalizado em E.164 (+5511987650000): formatações diferentes do mesmo número colidem.
    phone       varchar(16)  not null,
    created_at  timestamptz  not null,
    constraint uq_contacts_id_company unique (id, company_id),
    constraint ux_contacts_company_phone unique (company_id, phone)
);

-- As FKs compostas (id + company_id) vêm do schema original: o banco recusa uma mensagem
-- que aponte para conversa ou contato de outra empresa, mesmo que a aplicação erre.
create table conversations (
    id           uuid primary key,
    company_id   uuid        not null references companies (id) on delete cascade,
    contact_id   uuid        not null,
    provider_id  varchar(120),
    created_at   timestamptz not null,
    constraint uq_conversations_scope unique (id, contact_id, company_id),
    foreign key (contact_id, company_id) references contacts (id, company_id) on delete cascade
);

create table messages (
    id               uuid primary key,
    company_id       uuid        not null references companies (id) on delete cascade,
    contact_id       uuid        not null,
    conversation_id  uuid        not null,
    -- Id da mensagem no provedor de WhatsApp. Único: webhook reenviado não duplica mensagem.
    provider_id      varchar(120) unique,
    direction        varchar(10) not null check (direction in ('inbound', 'outbound')),
    body             text        not null,
    created_at       timestamptz not null,
    foreign key (conversation_id, contact_id, company_id)
        references conversations (id, contact_id, company_id) on delete cascade
);

create index ix_conversations_contact on conversations (company_id, contact_id);
create index ix_messages_conversation on messages (company_id, conversation_id, created_at);
create index ix_messages_contact_direction on messages (company_id, contact_id, direction, created_at desc);
