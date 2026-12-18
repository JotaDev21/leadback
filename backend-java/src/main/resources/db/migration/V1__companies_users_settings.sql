-- Espelha o schema do LeadBack (supabase/migrations/001_initial.sql), sem as partes do Supabase Auth:
-- aqui o usuário e a senha (BCrypt) moram na própria tabela users.

create table companies (
    id                  uuid primary key,
    name                varchar(120)  not null default 'Minha empresa',
    segment             varchar(120)  not null default '',
    business_start      time          not null default '09:00',
    business_end        time          not null default '18:00',
    -- O agendador do painel usa o fuso do navegador; o backend precisa do fuso da empresa.
    timezone            varchar(64)   not null default 'America/Sao_Paulo',
    average_ticket      numeric(12,2) not null default 0 check (average_ticket >= 0),
    agent_count         integer       not null default 1 check (agent_count > 0),
    whatsapp_connected  boolean       not null default false,
    created_at          timestamptz   not null,
    constraint ck_companies_business_hours check (business_start < business_end)
);

create table users (
    id             uuid primary key,
    company_id     uuid         not null references companies (id),
    name           varchar(120) not null default '',
    email          varchar(160) not null,
    password_hash  varchar(100) not null,
    role           varchar(10)  not null default 'member' check (role in ('owner', 'member')),
    active         boolean      not null default true,
    created_at     timestamptz  not null
);

create unique index ux_users_email on users (lower(email));
create index ix_users_company on users (company_id);

create table automation_rules (
    id           uuid primary key,
    company_id   uuid    not null references companies (id) on delete cascade,
    delay_hours  integer not null check (delay_hours in (24, 72, 168)),
    enabled      boolean not null default false,
    constraint ux_automation_rules_company_delay unique (company_id, delay_hours)
);

create table subscriptions (
    id           uuid primary key,
    company_id   uuid         not null unique references companies (id) on delete cascade,
    plan         varchar(40)  not null default 'demo',
    status       varchar(40)  not null default 'inactive',
    provider_id  varchar(120),
    created_at   timestamptz  not null
);
