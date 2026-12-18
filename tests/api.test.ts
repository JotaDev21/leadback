import test from "node:test";
import assert from "node:assert/strict";
import { createApi, TokenStore } from "../lib/api";

type Call = { method: string; path: string; auth?: string; body?: unknown };
function setup(
  routes: (call: Call) => { status?: number; body?: unknown } | undefined,
  token: string | null = "token",
) {
  const calls: Call[] = [];
  let current = token;
  const tokens: TokenStore = { get: () => current, set: (t) => (current = t) };
  const request = (async (url: string, init: RequestInit) => {
    const call: Call = {
      method: init.method!,
      path: url.replace("http://api", ""),
      auth: (init.headers as Record<string, string>).Authorization,
      body: init.body ? JSON.parse(init.body as string) : undefined,
    };
    calls.push(call);
    const { status = 200, body = null } = routes(call) ?? { status: 404 };
    return new Response(body === null ? null : JSON.stringify(body), { status });
  }) as unknown as typeof fetch;
  return { api: createApi("http://api", tokens, request), calls, tokens };
}
const owner = { id: "u", company_id: "c", name: "Dona", email: "d@e.com", role: "owner" as const };
const page = (content: unknown[], n = 0, total_pages = 1) => ({
  body: { content, page: n, total_pages },
});
function workspace({ path }: Call) {
  if (path === "/api/company")
    return { body: { id: "c", name: "Estúdio", business_start: "09:00:00", business_end: "18:00:00" } };
  if (path === "/api/automation-rules")
    return { body: [{ id: "r", delay_hours: 24, enabled: true }] };
  if (path.startsWith("/api/contacts"))
    return path.includes("page=0") ? page([{ id: "a" }], 0, 2) : page([{ id: "b" }], 1, 2);
  if (path.startsWith("/api/messages"))
    return page([
      { id: "m", contact_id: "b", created_at: "2026-12-18T21:36:16.591431Z" },
      { id: "x", contact_id: "desconhecido", created_at: "2026-12-18T21:36:16Z" },
    ]);
  return page([]);
}
test("load reads every page, normalizes dates and drops rows without a contact", async () => {
  const { api, calls } = setup(workspace);
  const data = await api.load(owner);
  assert.deepEqual(data.contacts.map((c) => c.id), ["a", "b"]);
  assert.deepEqual(data.messages.map((m) => m.id), ["m"]);
  assert.equal(data.messages[0].created_at, "2026-12-18T21:36:16.591Z");
  assert.equal(data.company.business_start, "09:00");
  assert.equal(data.company.segment, "");
  assert.ok(calls.every((c) => c.auth === "Bearer token"));
});
test("members do not request the owner-only automation rules", async () => {
  const { api, calls } = setup(workspace);
  const data = await api.load({ ...owner, role: "member" });
  assert.deepEqual(data.rules, []);
  assert.ok(!calls.some((c) => c.path.includes("automation-rules")));
});
test("sign in stores the token; wrong password keeps the API message", async () => {
  const ok = setup(() => ({ body: { access_token: "novo", user: owner } }), null);
  await ok.api.signIn("d@e.com", "senha");
  assert.equal(ok.tokens.get(), "novo");
  const wrong = setup(() => ({ status: 401, body: { message: "E-mail ou senha inválidos." } }));
  await assert.rejects(wrong.api.signIn("d@e.com", "x"), /E-mail ou senha inválidos/);
});
test("an expired token ends the session", async () => {
  const { api, tokens } = setup(() => ({ status: 401, body: { message: "Token inválido." } }));
  await assert.rejects(api.me(), /Sua sessão expirou/);
  assert.equal(tokens.get(), null);
});
test("validation errors show the field messages and network errors name the API", async () => {
  const invalid = setup(() => ({
    status: 400,
    body: { message: "Dados inválidos.", details: [{ field: "phone", message: "telefone inválido" }] },
  }));
  await assert.rejects(invalid.api.addContact("Ana", "1"), /^Error: telefone inválido$/);
  const offline = createApi("http://api", invalid.tokens, (async () => {
    throw new TypeError("fetch failed");
  }) as unknown as typeof fetch);
  await assert.rejects(offline.me(), /Não foi possível falar com a API em http:\/\/api/);
});
