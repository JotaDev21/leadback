"use client";
import {
  createContext,
  useContext,
  useState,
  useEffect,
  useCallback,
  useRef,
} from "react";
import { Company, Data, Message, Opportunity } from "@/lib/types";
import { api, ApiUser } from "@/lib/api";
import { mockIntelligence } from "@/lib/classifier";
import { createDemo } from "@/lib/demo";
import { supabase } from "@/lib/supabase";
import { nextBusinessTime } from "@/lib/scheduling";
type Context = {
  data: Data;
  demo: boolean;
  /** Painel ligado na API Java (NEXT_PUBLIC_API_URL). */
  connected: boolean;
  /** WhatsApp simulado: vale para a demo e para a API, que usa o provedor simulado. */
  simulated: boolean;
  account: ApiUser | null;
  ready: boolean;
  user: string | null;
  notice: string;
  notify: (s: string) => void;
  update: (
    table: keyof Pick<
      Data,
      "contacts" | "messages" | "opportunities" | "followups" | "rules"
    >,
    id: string,
    patch: Record<string, unknown>,
  ) => Promise<void>;
  saveCompany: (patch: Record<string, unknown>) => Promise<void>;
  addFollowup: (
    contact_id: string,
    message: string,
    scheduled_at: string,
  ) => Promise<void>;
  receiveReply: (contact_id: string) => Promise<void>;
  sendDemo: (contact_id: string, message: string) => Promise<void>;
  reload: () => Promise<void>;
  signIn: (email: string, password: string) => Promise<void>;
  signUp: (name: string, email: string, password: string) => Promise<void>;
  signOut: () => Promise<void>;
  suggest: (o: Opportunity, messages: Message[], name: string) => Promise<string>;
  addContact: (name: string, phone: string, message: string) => Promise<void>;
  loadSamples: () => Promise<void>;
};
function emptyData(company: Company): Data {
  return {
    company: {
      ...company,
      id: "",
      name: "Minha empresa",
      whatsapp_connected: false,
    },
    contacts: [],
    messages: [],
    opportunities: [],
    followups: [],
    rules: [],
  };
}
const Ctx = createContext<Context | null>(null);
export function Provider({ children }: { children: React.ReactNode }) {
  const [data, setData] = useState<Data>(() => {
    const d = createDemo();
    return api || supabase ? emptyData(d.company) : d;
  });
  const [user, setUser] = useState<string | null>(null);
  const [ready, setReady] = useState(false);
  const [notice, notify] = useState("");
  const [account, setAccount] = useState<ApiUser | null>(null);
  const lastLoad = useRef(0);
  const connected = !!api;
  const demo = !api && !supabase;
  const simulated = demo || connected;
  const closeSession = useCallback(() => {
    lastLoad.current++;
    setUser(null);
    setAccount(null);
    setData((d) => emptyData(d.company));
  }, []);
  const reload = useCallback(async () => {
    if (api) {
      // Só a carga mais nova vale: uma resposta atrasada não desfaz uma ação recente.
      const load = ++lastLoad.current;
      if (!api.hasSession()) {
        closeSession();
        setReady(true);
        return;
      }
      try {
        const me = await api.me();
        const next = await api.load(me);
        if (load !== lastLoad.current) return;
        setData(next);
        setAccount(me);
        setUser(me.email);
        setReady(true);
      } catch (e) {
        if (!api.hasSession()) closeSession();
        throw e;
      }
      return;
    }
    if (!supabase) {
      setReady(true);
      return;
    }
    const {
      data: { user: u },
    } = await supabase.auth.getUser();
    setUser(u?.email ?? null);
    if (!u) {
      setReady(true);
      return;
    }
    const { data: profile, error: pe } = await supabase
      .from("users")
      .select("company_id")
      .eq("id", u.id)
      .single();
    if (pe) throw pe;
    const cid = profile.company_id;
    const tables = [
      "companies",
      "contacts",
      "messages",
      "opportunities",
      "followups",
      "automation_rules",
    ];
    const rows = await Promise.all(
      tables.map((t) =>
        supabase!
          .from(t)
          .select("*")
          .eq(t === "companies" ? "id" : "company_id", cid),
      ),
    );
    const error = rows.find((r) => r.error)?.error;
    if (error) throw error;
    setData({
      company: rows[0].data![0],
      contacts: rows[1].data!,
      messages: rows[2].data!,
      opportunities: rows[3].data!,
      followups: rows[4].data!,
      rules: rows[5].data!,
    });
    setReady(true);
  }, [closeSession]);
  useEffect(() => {
    reload().catch((e) => {
      notify(`Não foi possível carregar sua empresa: ${e.message}`);
      setReady(true);
    });
    if (api) {
      // O worker da API envia follow-ups sozinho; a tela acompanha.
      const timer = setInterval(() => {
        if (document.visibilityState === "visible" && api!.hasSession())
          reload().catch((e) => notify(e.message));
      }, 30000);
      return () => clearInterval(timer);
    }
    const sub = supabase?.auth.onAuthStateChange(() => {
      setTimeout(() => reload().catch((e) => notify(e.message)), 0);
    });
    return () => sub?.data.subscription.unsubscribe();
  }, [reload]);
  useEffect(() => {
    if (!notice) return;
    const t = setTimeout(() => notify(""), 5000);
    return () => clearTimeout(t);
  }, [notice]);
  /** Na API quem decide é o servidor: executa a ação e busca o estado de novo. */
  async function viaApi(action: () => Promise<unknown>) {
    try {
      await action();
    } catch (e) {
      if (!api!.hasSession()) closeSession();
      throw e;
    }
    await reload();
  }
  async function update(
    table: Parameters<Context["update"]>[0],
    id: string,
    patch: Record<string, unknown>,
  ) {
    if (api) {
      const client = api;
      return viaApi(async () => {
        if (table === "opportunities")
          return client.setOpportunityStatus(id, String(patch.status));
        if (table === "followups" && patch.status === "cancelled")
          return client.cancelFollowup(id);
        const rule = data.rules.find((r) => r.id === id);
        if (table === "rules" && rule)
          return client.toggleRule(rule.delay_hours, !!patch.enabled);
        throw Error("Esta alteração não está disponível na API.");
      });
    }
    if (supabase) {
      const { error } = await supabase
        .from(table === "rules" ? "automation_rules" : table)
        .update(patch)
        .eq("id", id);
      if (error) throw error;
    }
    setData((d) => ({
      ...d,
      [table]: d[table].map((r) => (r.id === id ? { ...r, ...patch } : r)),
    }));
  }
  async function saveCompany(patch: Record<string, unknown>) {
    if (
      patch.business_start &&
      patch.business_end &&
      String(patch.business_start) >= String(patch.business_end)
    )
      throw Error("O fim do expediente deve ser depois do início.");
    if (api) {
      const client = api;
      return viaApi(() =>
        "name" in patch
          ? client.saveCompany({ ...data.company, ...patch })
          : client.connectWhatsapp(!!patch.whatsapp_connected),
      );
    }
    if (supabase) {
      const allowed = [
        "name",
        "segment",
        "business_start",
        "business_end",
        "average_ticket",
        "agent_count",
      ];
      const safe = Object.fromEntries(
        Object.entries(patch).filter(([key]) => allowed.includes(key)),
      );
      const { error } = await supabase
        .from("companies")
        .update(safe)
        .eq("id", data.company.id);
      if (error) throw error;
    }
    setData((d) => ({ ...d, company: { ...d.company, ...patch } }));
  }
  async function addFollowup(
    contact_id: string,
    message: string,
    scheduled_at: string,
  ) {
    if (!message.trim()) throw Error("Escreva uma mensagem.");
    if (new Date(scheduled_at).getTime() <= Date.now())
      throw Error("Escolha um horário no futuro.");
    if (api) {
      const client = api;
      if (!contact_id) throw Error("Cadastre um contato antes de agendar.");
      return viaApi(() =>
        client.addFollowup(contact_id, message.trim(), scheduled_at),
      );
    }
    const row = {
      id: crypto.randomUUID(),
      company_id: data.company.id,
      contact_id,
      message: message.trim(),
      scheduled_at,
      status: "scheduled" as const,
    };
    if (supabase) {
      const { error } = await supabase.from("followups").insert(row);
      if (error) throw error;
    }
    setData((d) => ({ ...d, followups: [...d.followups, row] }));
  }
  async function receiveReply(contact_id: string) {
    const body =
      "Oi! Obrigado pelo retorno. Podemos conversar sobre os próximos passos?";
    if (api) {
      const client = api;
      const open = data.opportunities.some(
        (o) => o.contact_id === contact_id && o.status === "open",
      );
      await viaApi(async () => {
        await client.receive(contact_id, body);
        if (open) await client.analyze(contact_id);
      });
      notify("Resposta recebida. Os follow-ups pendentes foram cancelados.");
      return;
    }
    if (!demo)
      throw Error("Esta simulação está disponível apenas na demonstração.");
    const now = new Date().toISOString();
    setData((d) => ({
      ...d,
      messages: [
        ...d.messages,
        {
          id: crypto.randomUUID(),
          company_id: d.company.id,
          contact_id,
          conversation_id: `conversation-${contact_id.split("-")[1]}`,
          direction: "inbound",
          body,
          created_at: now,
        },
      ],
      followups: d.followups.map((f) =>
        f.contact_id === contact_id && f.status === "scheduled"
          ? { ...f, status: "cancelled" }
          : f,
      ),
    }));
    notify("Resposta recebida. Os follow-ups pendentes foram cancelados.");
  }
  async function sendDemo(contact_id: string, message: string) {
    if (api) {
      const client = api;
      return viaApi(() => client.send(contact_id, message));
    }
    if (!demo) throw Error("Configure o provedor de WhatsApp.");
    if (!data.company.whatsapp_connected)
      throw Error("Ative a conexão demonstrativa nas configurações.");
    const now = new Date();
    setData((d) => {
      const conversation_id =
        d.messages.find((m) => m.contact_id === contact_id)?.conversation_id ??
        crypto.randomUUID();
      const rows = d.rules
        .filter((r) => r.enabled)
        .map((r) => ({
          id: crypto.randomUUID(),
          company_id: d.company.id,
          contact_id,
          message,
          scheduled_at: nextBusinessTime(now, r.delay_hours, d.company),
          status: "scheduled" as const,
        }));
      return {
        ...d,
        messages: [
          ...d.messages,
          {
            id: crypto.randomUUID(),
            company_id: d.company.id,
            contact_id,
            conversation_id,
            direction: "outbound",
            body: message,
            created_at: now.toISOString(),
          },
        ],
        followups: [
          ...d.followups.map((f) =>
            f.contact_id === contact_id && f.status === "scheduled"
              ? { ...f, status: "cancelled" as const }
              : f,
          ),
          {
            id: crypto.randomUUID(),
            company_id: d.company.id,
            contact_id,
            message,
            scheduled_at: now.toISOString(),
            sent_at: now.toISOString(),
            status: "sent",
          },
          ...rows,
        ],
        opportunities: d.opportunities.map((o) =>
          o.contact_id === contact_id
            ? { ...o, last_interaction: now.toISOString() }
            : o,
        ),
      };
    });
  }
  async function signIn(email: string, password: string) {
    await api!.signIn(email, password);
    await reload();
  }
  async function signUp(name: string, email: string, password: string) {
    await api!.signUp(name, email, password);
    await reload();
  }
  async function signOut() {
    if (api) {
      api.signOut();
      closeSession();
    } else await supabase?.auth.signOut();
  }
  async function suggest(o: Opportunity, messages: Message[], name: string) {
    // Analisar um contato já recuperado ou ignorado abriria outra oportunidade na API.
    if (api && o.status === "open") {
      const client = api;
      let text = "";
      await viaApi(async () => {
        text = (await client.analyze(o.contact_id)).suggested_followup;
      });
      return text;
    }
    return (await mockIntelligence.analyze(messages, name, o.estimated_value))
      .suggested_followup;
  }
  async function addContact(name: string, phone: string, message: string) {
    const client = api!;
    await viaApi(async () => {
      const contact = await client.addContact(name, phone);
      await client.receive(contact.id, message);
      await client.analyze(contact.id);
    });
  }
  async function loadSamples() {
    await viaApi(() => api!.loadSamples());
  }
  return (
    <Ctx.Provider
      value={{
        data,
        demo,
        connected,
        simulated,
        account,
        ready,
        user,
        notice,
        notify,
        update,
        saveCompany,
        addFollowup,
        receiveReply,
        sendDemo,
        reload,
        signIn,
        signUp,
        signOut,
        suggest,
        addContact,
        loadSamples,
      }}
    >
      {children}
      <div role="status" className={`toast ${notice ? "visible" : ""}`}>
        {notice}
      </div>
    </Ctx.Provider>
  );
}
export function useApp() {
  const c = useContext(Ctx);
  if (!c) throw Error("Provider ausente");
  return c;
}
