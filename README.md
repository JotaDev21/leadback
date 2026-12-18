# LeadBack CRM

Painel comercial para recuperar vendas perdidas em conversas de WhatsApp: mostra quem pediu orçamento e sumiu, quem ficou sem resposta e quem estava perto de fechar, sugere o texto do retorno, agenda os follow-ups e cancela os pendentes quando o cliente responde.

O repositório tem duas partes do mesmo produto:

| Parte | Pasta | Stack | Papel |
| --- | --- | --- | --- |
| Painel | raiz | Next.js, TypeScript, Supabase | A cara do produto: telas, demo pública e cadastro com Supabase. |
| Backend corporativo | [`backend-java/`](backend-java/README.md) | Java 21, Spring Boot 3, PostgreSQL | A mesma lógica no servidor, para um cliente que exige backend próprio: regras em transação, worker que envia os follow-ups, testes contra Postgres real. |

Os dois usam o mesmo modelo de dados (empresas, contatos, conversas, oportunidades e follow-ups) e as mesmas regras de classificação e de cancelamento por resposta. O painel não depende do backend Java: a demo e o deploy funcionam sozinhos. Com uma variável de ambiente, ele passa a usar a API (veja [Painel ligado na API Java](#painel-ligado-na-api-java)).

[Abrir a demonstração no navegador](https://jotadev21.github.io/demos/leadback/)

## Por que existem os dois

O painel nasceu em Next.js + Supabase para validar o produto rápido: parte das regras roda no navegador, parte em triggers e políticas do Postgres. Funciona para demo e para um piloto, mas deixa coisas de fora, como o envio automático dos follow-ups agendados.

O backend em `backend-java/` é a versão que eu colocaria atrás do painel num cliente maior: as regras ficam no servidor, enviar uma mensagem é uma transação só, o worker envia os follow-ups vencidos e confere de novo se o cliente respondeu, e cada regra tem teste. Os detalhes estão no [README do backend](backend-java/README.md).

## Como testar a demo

1. Abra **Oportunidades** e selecione Mariana Costa.
2. Leia a conversa, gere um follow-up, edite o texto e agende um retorno.
3. Use **Simular envio** para registrar uma mensagem e criar uma sequência de retornos.
4. Use **Simular resposta do cliente** para cancelar os retornos pendentes.
5. Marque a oportunidade como recuperada e confira o resultado na lista **Recuperadas**.

Os contatos e as conversas são fictícios. A demo guarda as mudanças em memória. A conexão com WhatsApp e os envios são simulados. A sugestão de texto e a classificação seguem regras locais, sem chamadas a um modelo de IA. O modo de demonstração oferece uma ferramenta de leitura WebMCP em navegadores compatíveis para listar as oportunidades fictícias.

## Rode o painel localmente

Com Node.js 22 ou superior e npm, execute os comandos na raiz do projeto.

```sh
npm ci
npm run dev
```

Abra `http://127.0.0.1:3000`. O modo de demonstração funciona sem configurar variáveis de ambiente.

```sh
npm test
npm run build
```

Os testes cobrem os dados de demonstração, a classificação e as regras de follow-up. O build gera o site estático em `out/`.

## Estrutura

| Pasta | Conteúdo |
| --- | --- |
| `app/` | Rotas, estilos e layout da aplicação Next.js. |
| `components/` | Telas em React, componentes de interface e estado da aplicação. |
| `lib/` | Tipos TypeScript, dados fictícios, regras de classificação e agendamento, e interface do provedor de WhatsApp. |
| `supabase/migrations/` | Esquema PostgreSQL, políticas de acesso por empresa e gatilho para cancelar retornos após uma resposta. |
| `tests/` | Testes de domínio e do cliente da API, e roteiros de navegação da demo e do painel ligado na API. |
| `backend-java/` | Backend em Java 21/Spring Boot com Dockerfile, docker-compose, testes e README próprios. |

## Rode o backend Java

Com Docker, dentro de `backend-java/`:

```sh
cd backend-java
cp .env.example .env    # troque POSTGRES_PASSWORD e JWT_SECRET
docker compose up --build
```

A API sobe em `http://localhost:8080`, com Swagger em `/swagger-ui.html`. Os testes rodam com `./mvnw verify` (os de integração precisam do Docker para o Testcontainers). Variáveis, endpoints e decisões estão no [README do backend](backend-java/README.md).

## Painel ligado na API Java

Com a API no ar, crie um `.env.local` na raiz com o endereço dela e reinicie o painel:

```sh
echo "NEXT_PUBLIC_API_URL=http://localhost:8080" > .env.local
npm run dev
```

Crie uma conta em `/login/`. O onboarding pode carregar oito conversas fictícias para a conta não começar vazia, e **Novo contato**, em Oportunidades, cadastra e analisa uma conversa. Login, contatos, mensagens, análise, follow-ups, regras e dados da empresa vão para o Postgres pela API. O envio de WhatsApp é simulado.

O painel guarda o token no `sessionStorage`: fechar a aba encerra a sessão, e o token vence em 60 minutos. Se o painel rodar em outro endereço, inclua-o em `CORS_ALLOWED_ORIGINS` no `.env` da API. Sem `NEXT_PUBLIC_API_URL`, nada muda na demo.

O roteiro desse modo no navegador (Microsoft Edge), com painel e API no ar:

```sh
node tests/browser-api.cjs
```

## Ambiente de teste com Supabase

Para explorar cadastro, login e persistência, crie um projeto de teste no Supabase e aplique `supabase/migrations/001_initial.sql` em um banco vazio. Configure as URLs autorizadas e a confirmação de e-mail no Supabase Auth. Copie `.env.example` para `.env.local`, informe a URL do projeto e a chave pública `anon`, depois reinicie o aplicativo. Mantenha chaves privilegiadas fora do frontend. O cadastro cria uma empresa com dados inicialmente vazios.

O projeto inclui a estrutura para isolar dados por empresa. A configuração do banco e as políticas de acesso precisam ser validadas com contas de empresas diferentes antes de receber dados reais. No painel, a integração com WhatsApp Business, o processamento automático de envios e a cobrança permanecem pendentes. O backend Java já faz o processamento automático dos envios, com o provedor de WhatsApp ainda simulado.
