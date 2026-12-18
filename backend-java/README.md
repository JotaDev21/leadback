# LeadBack API

Backend em Java/Spring do LeadBack (o painel em Next.js está na [raiz do repositório](../README.md)), um sistema que acha venda perdida em conversa de WhatsApp: cliente que pediu orçamento e sumiu, gente que perguntou e ficou sem resposta, lead que estava quase fechando. Ele analisa a conversa, diz quanto vale tentar de novo, agenda o retorno no horário comercial e cancela sozinho se o cliente responder antes.

O painel é Next.js + Supabase, com a regra espalhada entre o navegador, triggers e policies do Postgres. Esta API é o mesmo produto com o mesmo schema, mas com as regras no servidor, em transação, testadas, e com a parte que lá ainda é pendência funcionando: o worker que de fato envia os follow-ups.

## O que ela faz

- **Analisa a conversa e classifica a oportunidade.** Intenção de compra ("quero começar", "parcelar", "fechar") vira *lead quente* com nota 91; última mensagem do cliente sem resposta vira *aguardando resposta*; proposta enviada sem retorno vira *orçamento enviado*; conversa parada há mais de 7 dias vira *esquecido*. O valor estimado é o ticket médio da empresa. Junto vem uma mensagem pronta para o retorno.
- **Uma oportunidade aberta por contato.** Analisar de novo atualiza a aberta. Marcar como recuperada grava a data e entra no valor recuperado; recuperada é final.
- **Retorno automático no horário comercial.** Ao enviar uma mensagem, a API agenda um follow-up para cada regra ligada (24h, 72h, 7 dias). Se o horário cair fora do expediente, vai para a próxima abertura, no fuso da empresa.
- **Cliente respondeu, retorno cancelado.** A resposta do cliente cancela os follow-ups agendados daquele contato. O worker ainda confere de novo antes de enviar.
- **Worker de envio.** A cada minuto pega os follow-ups vencidos, envia pelo provedor de WhatsApp e registra na conversa. Se o WhatsApp da empresa estiver desconectado, o follow-up fica agendado e aparece na lista de atrasados.
- **Cada empresa só vê o que é dela.** Toda consulta filtra pela empresa do token. Dado de outra empresa responde 404.

## Por que Java e Spring

Meu dia a dia é TypeScript. Fiz esta versão em Java/Spring porque é o que empresa grande usa para backend que precisa durar: tipagem forte do banco ao JSON, Spring Security, JPA, Flyway, e testes contra Postgres de verdade com Testcontainers. Também queria ver o LeadBack com as regras fora do navegador: no original, enviar uma mensagem são cinco inserts soltos feitos pelo front; aqui é uma transação.

## Arquitetura

Pacote por funcionalidade, com camadas dentro de cada um: controller (HTTP e validação), service (regra e transação), repository (Spring Data) e entidades. Entrada e saída são sempre DTOs.

```mermaid
flowchart LR
    Front[Painel LeadBack / Swagger] -->|JWT| Sec[Spring Security<br/>resource server]
    Sec --> C[Controllers<br/>DTO + Bean Validation]
    C --> S[Services<br/>regras + @Transactional]
    S --> D[Domínio<br/>Opportunity, Followup,<br/>BusinessHours, classificador]
    S --> R[Repositories<br/>Spring Data JPA]
    S --> W[WhatsAppProvider<br/>simulado por padrão]
    Job[FollowupDispatchJob<br/>a cada minuto] --> Disp[FollowupDispatcher<br/>FOR UPDATE SKIP LOCKED]
    Disp --> W
    Disp --> R
    R --> DB[(PostgreSQL<br/>Flyway V1..V3)]
    C -.erro.-> H[GlobalExceptionHandler<br/>formato único]
```

```
src/main/java/dev/jotadev/leadback/
├── auth/          cadastro (provisiona a empresa), login, JWT
├── user/          equipe, papéis owner e member
├── company/       empresa, horário comercial, regras de automação, assinatura
├── contact/       contatos, telefone normalizado
├── messaging/     conversas, mensagens, fronteira com o provedor de WhatsApp
├── opportunity/   classificador, oportunidades, valor recuperado
├── followup/      agendamento, worker de envio
├── outreach/      enviar e receber mensagem (orquestra os pacotes acima)
├── config/        segurança, OpenAPI, Clock
└── shared/        erro padronizado, usuário autenticado, request id, paginação, enums
```

### Modelo de dados

As tabelas são as de [`supabase/migrations/001_initial.sql`](../supabase/migrations/001_initial.sql) do painel, com as mesmas chaves compostas `(id, company_id)`: uma mensagem não consegue apontar para conversa de outra empresa nem que o código erre.

```mermaid
erDiagram
    companies ||--o{ users : tem
    companies ||--o{ automation_rules : "24h, 72h, 168h"
    companies ||--|| subscriptions : tem
    companies ||--o{ contacts : tem
    contacts ||--o{ conversations : tem
    conversations ||--o{ messages : tem
    contacts ||--o{ opportunities : tem
    contacts ||--o{ followups : tem

    companies {
        time business_start
        time business_end
        varchar timezone "novo: o original usava o fuso do navegador"
        numeric average_ticket
        boolean whatsapp_connected
    }
    messages {
        varchar direction "inbound | outbound"
        varchar provider_id "único: webhook repetido não duplica"
    }
    opportunities {
        varchar category "hot_lead, quote_sent, awaiting_reply..."
        int score "0 a 100"
        varchar status "open | recovered | ignored"
        timestamptz recovered_at "obrigatório se recovered"
    }
    followups {
        timestamptz scheduled_at
        varchar status "scheduled | sent | cancelled"
        timestamptz created_at "base do cancelamento por resposta"
    }
```

## Como rodar

Precisa de Docker. Os comandos rodam dentro de `backend-java/`.

```bash
git clone https://github.com/JotaDev21/leadback.git && cd leadback/backend-java
cp .env.example .env          # troque POSTGRES_PASSWORD e JWT_SECRET
docker compose up --build
```

A API sobe em `http://localhost:8080` depois que o Postgres fica saudável. O Flyway cria as tabelas na primeira subida.

- Swagger: http://localhost:8080/swagger-ui.html
- Health: http://localhost:8080/actuator/health

Fluxo pelo Swagger:

1. `POST /api/auth/register` cria a empresa e você como owner, e já devolve o token. Clique em **Authorize** e cole o `access_token`.
2. `PUT /api/company/whatsapp` com `{"connected": true}` liga o envio (simulado: nada sai para a rede).
3. `POST /api/contacts`, depois `POST /api/contacts/{id}/messages/inbound` com uma mensagem do cliente, por exemplo "Dá para parcelar?".
4. `POST /api/contacts/{id}/analysis` mostra a oportunidade e o texto sugerido.
5. `POST /api/contacts/{id}/messages` envia e agenda os retornos. `GET /api/followups` lista o que ficou agendado.

### Com o painel

Na raiz do repositório, `NEXT_PUBLIC_API_URL=http://localhost:8080` no `.env.local` faz o painel Next.js usar esta API. Os passos estão no [README da raiz](../README.md#painel-ligado-na-api-java).

### Sem Docker para a API

Com JDK 21 e um Postgres rodando:

```bash
export DB_URL=jdbc:postgresql://localhost:5432/leadback DB_USER=leadback DB_PASSWORD=... JWT_SECRET=...
./mvnw spring-boot:run
```

### Variáveis de ambiente

| Variável | Obrigatória | Para quê |
|---|---|---|
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | sim (o compose monta a partir do `.env`) | conexão com o Postgres |
| `JWT_SECRET` | sim, mínimo 32 caracteres | assinatura do token. A API não sobe sem ele |
| `JWT_EXPIRATION_MINUTES` | não (60) | validade do token |
| `WHATSAPP_PROVIDER` | não (`simulated`) | `simulated` ou `none` (recusa envios) |
| `FOLLOWUP_WORKER_ENABLED` | não (`true`) | liga o worker de envio |
| `FOLLOWUP_WORKER_INTERVAL` | não (`PT1M`) | intervalo do worker |
| `CORS_ALLOWED_ORIGINS` | não (`http://localhost:3000,http://127.0.0.1:3000`) | origens do front |
| `SWAGGER_ENABLED` | não (`true`) | desligar a documentação em produção |

Nenhum segredo tem valor padrão no código. O `.env` está no `.gitignore`.

## Testes

```bash
./mvnw test      # unitários, sem banco e sem Spring
./mvnw verify    # unitários + integração com Testcontainers (precisa do Docker rodando)
```

**Unitários** (44): os mesmos casos de [`tests/domain.test.ts`](../tests/domain.test.ts) do painel (prioridade da intenção de compra, cliente sem resposta, `maySendFollowup`) e mais as ramificações que lá não tinham teste: orçamento enviado, conversa esquecida, palavra de compra dita pela empresa não contar. Também horário comercial com fuso, transições de oportunidade, follow-up que só muda enquanto agendado, telefone e o provisionamento do cadastro.

**Integração** (27, `*IT`): a aplicação sobe inteira numa porta aleatória contra Postgres 16 e os testes falam com ela por HTTP. Um relógio controlado no lugar do `Clock` deixa testar vencimento sem esperar. Cobrem:

- cadastro com os defaults da empresa, papéis owner e member, usuário desativado;
- uma empresa tentando ler, alterar, apagar e listar dados de outra;
- telefone duplicado escrito de outro jeito;
- envio agendando retorno às 9h quando a mensagem sai às 19h30;
- resposta do cliente cancelando só os follow-ups daquele contato, e webhook atrasado não cancelando follow-up criado depois dele;
- `provider_id` repetido não gravando duas vezes;
- análise, recuperação e resumo do valor recuperado;
- worker enviando o vencido, cancelando quando o cliente respondeu, e segurando quando o WhatsApp está desconectado.

## Endpoints principais

| Método | Rota | Quem | O que faz |
|---|---|---|---|
| POST | `/api/auth/register` | público | cria empresa, owner, regras e assinatura demo; devolve token |
| POST | `/api/auth/login` | público | e-mail e senha → JWT |
| GET | `/api/users/me`, `/api/users` | todos | você e a equipe |
| POST | `/api/users` | owner | adiciona alguém à equipe |
| PATCH | `/api/users/{id}/deactivate` | owner | bloqueia o login |
| GET | `/api/company` | todos | empresa, horário comercial e assinatura |
| PUT | `/api/company` | owner | perfil, horário, fuso, ticket médio |
| PUT | `/api/company/whatsapp` | owner | conecta ou desconecta o WhatsApp |
| GET | `/api/automation-rules` | owner | regras de 24h, 72h e 7 dias |
| PATCH | `/api/automation-rules/{delay_hours}` | owner | liga ou desliga uma regra |
| POST / GET | `/api/contacts?q=&page=&size=` | todos | cadastra e busca por nome ou telefone |
| GET / PUT / DELETE | `/api/contacts/{id}` | todos | detalhe, edição, remoção com tudo do contato |
| GET | `/api/contacts/{id}/messages` | todos | conversa em ordem cronológica |
| POST | `/api/contacts/{id}/messages` | todos | envia e agenda os retornos |
| POST | `/api/contacts/{id}/messages/inbound` | todos | resposta do cliente; cancela os agendados |
| GET | `/api/messages` | todos | mensagens de todos os contatos da empresa; é o que o painel usa |
| POST | `/api/contacts/{id}/analysis` | todos | classifica e cria/atualiza a oportunidade |
| GET | `/api/opportunities?status=&category=` | todos | lista por nota, maior primeiro |
| PATCH | `/api/opportunities/{id}/status` | todos | `recovered`, `ignored` ou reabre |
| GET | `/api/opportunities/recovered-summary?days=` | todos | quantidade e valor recuperado, dia a dia |
| POST | `/api/contacts/{id}/followups` | todos | agenda por `scheduled_at` ou `delay_hours` |
| GET | `/api/followups?status=&contact_id=` | todos | follow-ups por horário |
| GET | `/api/followups/overdue` | todos | agendados que já passaram da hora |
| PUT | `/api/followups/{id}` | todos | edita mensagem e horário |
| PATCH | `/api/followups/{id}/cancel` | todos | cancela |
| POST | `/api/followups/dispatch` | owner | roda o worker agora para a sua empresa |

"Todos" segue as policies do schema original: qualquer pessoa da empresa trabalha contatos, conversas, oportunidades e follow-ups. Só o owner mexe na empresa, nas regras e na equipe.

O JSON é snake_case, o mesmo formato que o painel em TypeScript já consome. Exemplo de análise:

```json
{
  "opportunity": {
    "category": "hot_lead",
    "category_label": "Lead quente",
    "score": 91,
    "estimated_value": 1500.0,
    "reason": "Cliente demonstrou intenção de compra e perguntou sobre contratação.",
    "status": "open"
  },
  "suggested_followup": "Oi, Mariana! Tudo bem? Conseguiu avaliar a proposta que te enviei? Se tiver alguma dúvida, estou por aqui."
}
```

### Formato de erro

Todo erro, inclusive 401 e 403 do Spring Security, sai no mesmo formato. O front decide pelo `code`; a `message` é para gente ler.

```json
{
  "timestamp": "2026-12-18T20:57:31.900Z",
  "status": 422,
  "code": "WHATSAPP_NOT_CONNECTED",
  "message": "Conecte o WhatsApp da empresa antes de enviar mensagens.",
  "path": "/api/contacts/ae68fafa-.../messages",
  "request_id": "84c7fb4f-e430-47e2-a20c-85b63bb5d049"
}
```

Em erro de validação vem `details` com campo (no mesmo nome do JSON, `scheduled_at`, não `scheduledAt`) e mensagem. O `request_id` também volta no header `X-Request-Id` e aparece em todas as linhas de log da requisição.

## Decisões técnicas

**Espelhar o schema, não reinventar.** As tabelas, os enums em minúsculo e as regras vêm do LeadBack. O classificador é uma porta linha a linha do `mockIntelligence`, atrás de uma interface (`OpportunityClassifier`) para trocar por um modelo de IA sem mexer no resto.

**O que mudei em relação ao original, e por quê:**

- *Fuso da empresa.* O painel calcula o horário comercial no fuso do navegador; quem agenda de outro fuso erra o horário. Aqui `companies.timezone` (padrão `America/Sao_Paulo`) decide.
- *Telefone normalizado.* O original tem `unique (company_id, phone)` sobre o texto digitado, então `(11) 98765-4321` e `+55 11 98765 4321` viravam dois contatos. Aqui tudo vira E.164 antes de salvar.
- *Envio numa transação.* Enviar mensagem, cancelar agendados, registrar o envio, agendar os retornos e atualizar a oportunidade acontecem juntos ou não acontecem.
- *Worker de envio.* No original os follow-ups ficam agendados para sempre. Aqui saem.

**Cancelamento por resposta igual ao trigger.** `cancel_followups_on_reply` cancela os agendados com `created_at` até o horário da mensagem. Mantive a regra: um webhook que chega atrasado não cancela um follow-up criado depois da mensagem que ele traz.

**Worker que aguenta mais de uma instância.** Os vencidos são reservados com `FOR UPDATE SKIP LOCKED`: duas réplicas da API não enviam o mesmo follow-up. Antes de enviar, ele reconfere a regra do `maySendFollowup`, porque o cliente pode ter respondido entre o agendamento e o envio. A chave de idempotência mandada ao provedor é o id do follow-up.

**Webhook repetido não duplica.** `messages.provider_id` é único; receber de novo a mesma mensagem devolve a gravada, com `duplicate: true`.

**404 em vez de 403 para dado de outra empresa.** Um 403 confirmaria que aquele id existe.

**Owner e member como no original.** O JWT leva `company_id` e `role`. `@PreAuthorize("hasRole('OWNER')")` nos endpoints de empresa, regras e equipe; o resto é da empresa toda, como as policies de RLS.

**Login não revela quem tem conta.** E-mail inexistente, senha errada e usuário desativado dão a mesma resposta, e o caso "e-mail inexistente" roda um BCrypt contra um hash fixo para levar o mesmo tempo.

**`Clock` injetado.** "Agora" vem de um bean. É o que deixa testar vencimento de follow-up e horário comercial sem `sleep`.

**Flyway com `ddl-auto: validate`.** O Hibernate não altera schema; só confere se as entidades batem com as migrações.

**Lock otimista** em oportunidade e follow-up. O worker e uma pessoa editando o mesmo follow-up ao mesmo tempo: um dos dois recebe `409 CONCURRENT_MODIFICATION` em vez de sobrescrever calado.

## O que eu faria diferente em produção

- **Provedor oficial de WhatsApp.** O envio é simulado. O próximo passo é implementar `WhatsAppProvider` com a API oficial (Meta Cloud API ou um BSP), receber as respostas por webhook assinado em vez do endpoint `/inbound` autenticado por usuário, e respeitar a janela de 24h e os templates aprovados para mensagem fora dela.
- **Fila para o envio.** O worker por polling serve para começar. Com volume, o agendamento iria para uma fila com entrega atrasada e o envio teria retry com backoff e dead letter.
- **Classificador com IA.** As regras por palavra-chave são as do LeadBack. Um modelo de linguagem entra como outra implementação de `OpportunityClassifier`, com o resultado das regras como fallback.
- **Refresh token e revogação.** O JWT vale até expirar mesmo se o usuário for desativado. Em produção: access token curto, refresh token rotativo no banco, ou delegar a autenticação a um provedor e a API só validar.
- **RLS como segunda barreira.** O isolamento hoje está na aplicação, com testes cobrindo. O schema original tem Row Level Security; eu religaria isso no Postgres com `set_config` por transação.
- **Busca.** A busca por nome usa `LIKE '%termo%'`. Com volume, `pg_trgm` com índice GIN.
- **Observabilidade.** Logs em JSON, métricas do worker (enviados, cancelados, atrasados) no Micrometer e tracing com OpenTelemetry. O request id já está no MDC.
- **Rate limit** no login e no recebimento de mensagens.
- **CI** com `./mvnw verify` a cada PR e a imagem publicada num registry.
