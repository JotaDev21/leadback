import { Company, Contact, Data, Followup, Message, Opportunity, Rule } from "./types";
import { createDemo } from "./demo";

/** URL da API Java (backend-java/). Sem ela, o painel segue em modo demonstração ou Supabase. */
export const apiUrl =
  process.env.NEXT_PUBLIC_API_URL?.replace(/\/+$/, "") || null;

export type ApiUser = {
  id: string;
  company_id: string;
  name: string;
  email: string;
  role: "owner" | "member";
};
type Page<T> = { content: T[]; page: number; total_pages: number };
type ErrorBody = {
  code?: string;
  message?: string;
  details?: { field: string; message: string }[];
};
export class ApiRequestError extends Error {
  constructor(
    message: string,
    readonly status: number,
    readonly code?: string,
  ) {
    super(message);
  }
}
/** Guarda só o token. Com sessionStorage ele some ao fechar a aba. */
export interface TokenStore {
  get(): string | null;
  set(token: string | null): void;
}
const KEY = "leadback.token";
export const browserTokens: TokenStore = {
  get: () =>
    typeof window === "undefined" ? null : window.sessionStorage.getItem(KEY),
  set: (token) =>
    token
      ? window.sessionStorage.setItem(KEY, token)
      : window.sessionStorage.removeItem(KEY),
};
/** A API devolve instantes com precisão variável; o painel compara datas como texto. */
const iso = (value: string) => new Date(value).toISOString();
const isoOrNull = (value?: string | null) => (value ? iso(value) : null);

export function createApi(
  baseUrl: string,
  tokens: TokenStore,
  request: typeof fetch = (...args) => fetch(...args),
) {
  async function call<T>(
    method: string,
    path: string,
    body?: unknown,
  ): Promise<T> {
    const token = tokens.get();
    let response: Response;
    try {
      response = await request(`${baseUrl}${path}`, {
        method,
        headers: {
          ...(body === undefined ? {} : { "Content-Type": "application/json" }),
          ...(token ? { Authorization: `Bearer ${token}` } : {}),
        },
        body: body === undefined ? undefined : JSON.stringify(body),
      });
    } catch {
      throw new ApiRequestError(
        `Não foi possível falar com a API em ${baseUrl}.`,
        0,
      );
    }
    const text = await response.text();
    let payload: unknown = null;
    try {
      payload = text ? JSON.parse(text) : null;
    } catch {
      // Um proxy pode responder HTML; o status abaixo já explica o erro.
    }
    if (!response.ok) {
      const error = (payload ?? {}) as ErrorBody;
      const expired = response.status === 401 && !!token;
      if (expired) tokens.set(null);
      throw new ApiRequestError(
        expired
          ? "Sua sessão expirou. Entre de novo."
          : error.details?.length
            ? error.details.map((d) => d.message).join("; ")
            : (error.message ?? `A API respondeu com erro ${response.status}.`),
        response.status,
        error.code,
      );
    }
    return payload as T;
  }
  async function all<T>(path: string): Promise<T[]> {
    const rows: T[] = [];
    for (let page = 0, pages = 1; page < pages; page++) {
      const result = await call<Page<T>>(
        "GET",
        `${path}${path.includes("?") ? "&" : "?"}page=${page}&size=100`,
      );
      rows.push(...result.content);
      pages = result.total_pages;
    }
    return rows;
  }
  async function authenticate(path: string, body: unknown) {
    tokens.set(null);
    const result = await call<{ access_token: string; user: ApiUser }>(
      "POST",
      path,
      body,
    );
    tokens.set(result.access_token);
    return result.user;
  }
  const api = {
    hasSession: () => !!tokens.get(),
    signIn: (email: string, password: string) =>
      authenticate("/api/auth/login", { email, password }),
    signUp: (name: string, email: string, password: string) =>
      authenticate("/api/auth/register", { name, email, password }),
    signOut: () => tokens.set(null),
    me: () => call<ApiUser>("GET", "/api/users/me"),
    async load(user: ApiUser): Promise<Data> {
      const [company, contacts, messages, open, recovered, ignored, followups, rules] =
        await Promise.all([
          call<Company>("GET", "/api/company"),
          all<Contact>("/api/contacts"),
          all<Message>("/api/messages"),
          all<Opportunity>("/api/opportunities?status=open"),
          all<Opportunity>("/api/opportunities?status=recovered"),
          all<Opportunity>("/api/opportunities?status=ignored"),
          all<Followup>("/api/followups"),
          // Só o owner vê e muda as regras de automação.
          user.role === "owner"
            ? call<Rule[]>("GET", "/api/automation-rules")
            : Promise.resolve([]),
        ]);
      // As listas vêm em chamadas separadas: um contato criado no meio delas fica para a próxima carga.
      const known = new Set(contacts.map((c) => c.id));
      const linked = <T extends { contact_id: string }>(rows: T[]) =>
        rows.filter((r) => known.has(r.contact_id));
      const unique = new Map(
        [...open, ...recovered, ...ignored].map((o) => [o.id, o]),
      );
      return {
        company: {
          ...company,
          segment: company.segment ?? "",
          business_start: company.business_start.slice(0, 5),
          business_end: company.business_end.slice(0, 5),
        },
        contacts,
        messages: linked(messages).map((m) => ({
          ...m,
          created_at: iso(m.created_at),
        })),
        opportunities: linked([...unique.values()]).map((o) => ({
          ...o,
          last_interaction: iso(o.last_interaction),
          recovered_at: isoOrNull(o.recovered_at),
        })),
        followups: linked(followups).map((f) => ({
          ...f,
          scheduled_at: iso(f.scheduled_at),
          sent_at: isoOrNull(f.sent_at),
        })),
        rules,
      };
    },
    saveCompany: (c: Company) =>
      call<Company>("PUT", "/api/company", {
        name: c.name,
        segment: c.segment,
        business_start: c.business_start,
        business_end: c.business_end,
        average_ticket: c.average_ticket,
        agent_count: c.agent_count,
      }),
    connectWhatsapp: (connected: boolean) =>
      call<Company>("PUT", "/api/company/whatsapp", { connected }),
    toggleRule: (delayHours: number, enabled: boolean) =>
      call<Rule>("PATCH", `/api/automation-rules/${delayHours}`, { enabled }),
    addContact: (name: string, phone: string) =>
      call<Contact>("POST", "/api/contacts", { name, phone }),
    receive: (contactId: string, body: string, receivedAt?: string) =>
      call("POST", `/api/contacts/${contactId}/messages/inbound`, {
        body,
        ...(receivedAt ? { received_at: receivedAt } : {}),
      }),
    send: (contactId: string, body: string) =>
      call("POST", `/api/contacts/${contactId}/messages`, { body }),
    analyze: (contactId: string) =>
      call<{ opportunity: Opportunity; suggested_followup: string }>(
        "POST",
        `/api/contacts/${contactId}/analysis`,
      ),
    setOpportunityStatus: (id: string, status: string) =>
      call("PATCH", `/api/opportunities/${id}/status`, { status }),
    addFollowup: (contactId: string, message: string, scheduledAt: string) =>
      call("POST", `/api/contacts/${contactId}/followups`, {
        message,
        scheduled_at: scheduledAt,
      }),
    cancelFollowup: (id: string) =>
      call("PATCH", `/api/followups/${id}/cancel`),
    /** Grava pela API oito conversas fictícias da demo, para a conta nova não começar vazia. */
    async loadSamples() {
      await api.connectWhatsapp(true);
      const demo = createDemo();
      for (const [i, sample] of demo.contacts.slice(0, 8).entries()) {
        const contact = await api.addContact(sample.name, sample.phone);
        const [request, reply, answer] = demo.messages.filter(
          (m) => m.contact_id === sample.id,
        );
        await api.receive(contact.id, request.body, request.created_at);
        // Uma em cada quatro para no envio (orçamento sem retorno); as outras terminam no cliente.
        if (i % 4 === 1) await api.send(contact.id, reply.body);
        else await api.receive(contact.id, answer.body, answer.created_at);
        await api.analyze(contact.id);
      }
    },
  };
  return api;
}
export type Api = ReturnType<typeof createApi>;
export const api = apiUrl ? createApi(apiUrl, browserTokens) : null;
