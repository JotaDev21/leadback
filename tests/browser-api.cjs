// Roteiro do painel ligado na API Java. Precisa da API no ar e do painel com NEXT_PUBLIC_API_URL.
const { chromium } = require("@playwright/test");
const assert = require("node:assert/strict");
const panel = process.env.PANEL_URL ?? "http://127.0.0.1:3000";
(async () => {
  const browser = await chromium.launch({ channel: "msedge", headless: true });
  const page = await browser.newPage({ viewport: { width: 1512, height: 1100 } });
  const errors = [];
  page.on("pageerror", (e) => errors.push(e.message));
  const email = `teste-${Date.now()}@exemplo.com`;
  const password = "senhaForte123";
  const button = (name) => page.getByRole("button", { name, exact: true });

  // Sem login, vai para a tela de entrada.
  await page.goto(panel);
  await page.getByText("Bom ter você de volta.").waitFor();
  await button("Criar conta").click();
  await page.getByLabel("Seu nome").fill("Pessoa de Teste");
  await page.getByLabel("E-mail de trabalho").fill(email);
  await page.getByLabel("Senha").fill(password);
  await page.locator("form").getByRole("button", { name: "Criar conta" }).click();

  // Onboarding grava a empresa e carrega as conversas de exemplo pela API.
  await page.getByText("Cada negócio tem seu jeito.").waitFor();
  await page.getByLabel("Nome da empresa").fill("Estúdio Teste");
  await page.getByLabel("Segmento").fill("Arquitetura");
  await page.getByLabel("Ticket médio (R$)").fill("2000");
  await button("Continuar").click();
  await button("Simular conexão e começar").click();
  await page.getByText("Boas conversas merecem continuar.").waitFor();
  await page.getByText("Identificamos 8 oportunidades").waitFor();
  await page.getByText("Workspace conectado").waitFor();
  await page.screenshot({ path: "test-results/api-dashboard.png", fullPage: true });

  // Contato novo, com erro da API na tela e depois o cadastro certo.
  await page.getByRole("link", { name: "Explorar oportunidades" }).click();
  await button("Novo contato").click();
  await page.getByLabel("Nome", { exact: true }).fill("Cliente Novo");
  await page.getByLabel("Telefone com DDD").fill("123");
  await page.getByLabel("O que o cliente escreveu").fill("Dá para parcelar? Quero fechar.");
  await page.getByRole("button", { name: "Cadastrar e analisar" }).click();
  await page.locator(".error[role=alert]").waitFor();
  await page.getByLabel("Telefone com DDD").fill("(41) 90000-1234");
  await page.getByRole("button", { name: "Cadastrar e analisar" }).click();
  await page.getByText("Contato cadastrado e conversa analisada.").waitFor();
  const lead = page.getByRole("button", { name: /Cliente Novo.*\+55/ });
  await lead.click();

  // Sugestão, envio com retorno agendado pela regra de 24h, resposta que cancela.
  await button("Gerar follow-up").click();
  const draft = page.getByLabel("Mensagem de follow-up");
  await draft.waitFor();
  assert.match(await draft.inputValue(), /Cliente/);
  await draft.fill("Oi! Dá sim, em até 6 vezes.");
  await button("Simular envio").click();
  await page.locator(".message.outbound", { hasText: "em até 6 vezes" }).waitFor();
  await button("Simular resposta do cliente").click();
  await page.locator(".message.inbound", { hasText: "Obrigado pelo retorno" }).waitFor();

  // Agendamento manual.
  await button("Gerar follow-up").click();
  await draft.waitFor();
  await button("Agendar").click();
  const future = new Date(Date.now() + 3 * 86400000);
  future.setMinutes(future.getMinutes() - future.getTimezoneOffset());
  await page.locator("input[type=datetime-local]").fill(future.toISOString().slice(0, 16));
  await button("Confirmar agendamento").click();
  await page.getByText("Follow-up agendado.", { exact: true }).waitFor();
  await page.screenshot({ path: "test-results/api-lead.png", fullPage: true });
  await page.getByRole("button", { name: "Marcar como recuperada" }).click();
  await button("Recuperadas").click();
  await lead.waitFor();

  // Follow-ups: um cancelado pela resposta, regra de 72h ligada.
  await page.getByRole("link", { name: "Follow-ups", exact: true }).click();
  await page.getByRole("button", { name: /Cancelados 1/ }).click();
  await page.getByText("Oi! Dá sim, em até 6 vezes.").waitFor();
  const rule = page.getByRole("switch", { name: "Follow-up após 72 horas" });
  await rule.click();
  await page.locator('[role=switch][aria-label="Follow-up após 72 horas"][aria-checked=true]').waitFor();

  // Recarregar mantém tudo: está no Postgres, não na memória.
  await page.reload();
  await page.locator('[role=switch][aria-label="Follow-up após 72 horas"][aria-checked=true]').waitFor();
  await page.getByText("Estúdio Teste").first().waitFor();
  await page.getByRole("link", { name: "Analytics", exact: true }).click();
  await page.getByText("Cada retorno conta.").waitFor();
  assert.match(await page.locator(".stat-card", { hasText: "Valor recuperado" }).innerText(), /2\.000/);

  // Sair, errar a senha e entrar de novo.
  await page.getByRole("button", { name: "Abrir conta" }).click();
  await page.getByRole("button", { name: "Sair da conta" }).click();
  await page.getByRole("button", { name: "Sair da conta" }).waitFor({ state: "detached" });
  await page.getByLabel("E-mail de trabalho").fill(email);
  await page.getByLabel("Senha").fill("senhaErrada123");
  await button("Entrar").click();
  await page.locator(".error[role=alert]").waitFor();
  await page.getByLabel("Senha").fill(password);
  await button("Entrar").click();
  await page.getByText("Identificamos 8 oportunidades").waitFor();

  // Token inválido volta para o login.
  await page.evaluate(() => sessionStorage.setItem("leadback.token", "invalido"));
  await page.reload();
  await page.getByText("Bom ter você de volta.").waitFor();

  assert.deepEqual(errors, []);
  console.log(JSON.stringify({ email, browserErrors: errors, api: "passed" }));
  await browser.close();
})().catch((e) => {
  console.error(e);
  process.exit(1);
});
