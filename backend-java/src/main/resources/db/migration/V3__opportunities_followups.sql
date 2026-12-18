create table opportunities (
    id                uuid primary key,
    company_id        uuid          not null references companies (id) on delete cascade,
    contact_id        uuid          not null,
    category          varchar(20)   not null check (category in
        ('hot_lead', 'quote_sent', 'awaiting_reply', 'forgotten', 'old_customer', 'followup_pending')),
    score             integer       not null check (score between 0 and 100),
    estimated_value   numeric(12,2) not null default 0 check (estimated_value >= 0),
    reason            text          not null default '',
    summary           text          not null default '',
    intent            text          not null default '',
    status            varchar(10)   not null default 'open' check (status in ('open', 'recovered', 'ignored')),
    last_interaction  timestamptz   not null,
    recovered_at      timestamptz,
    version           bigint        not null default 0,
    created_at        timestamptz   not null,
    foreign key (contact_id, company_id) references contacts (id, company_id) on delete cascade,
    constraint ck_opportunities_recovered_at check ((status = 'recovered') = (recovered_at is not null))
);

-- Uma oportunidade aberta por contato: nova análise atualiza a aberta em vez de duplicar.
create unique index ux_opportunities_open_per_contact on opportunities (company_id, contact_id) where status = 'open';
create index ix_opportunities_company_status on opportunities (company_id, status, score desc);
create index ix_opportunities_recovered on opportunities (company_id, recovered_at) where status = 'recovered';

create table followups (
    id            uuid primary key,
    company_id    uuid        not null references companies (id) on delete cascade,
    contact_id    uuid        not null,
    message       text        not null check (length(trim(message)) > 0),
    scheduled_at  timestamptz not null,
    status        varchar(10) not null default 'scheduled' check (status in ('scheduled', 'sent', 'cancelled')),
    sent_at       timestamptz,
    version       bigint      not null default 0,
    created_at    timestamptz not null,
    foreign key (contact_id, company_id) references contacts (id, company_id) on delete cascade
);

-- O worker de envio só olha os agendados.
create index ix_followups_due on followups (scheduled_at) where status = 'scheduled';
create index ix_followups_contact on followups (company_id, contact_id);
