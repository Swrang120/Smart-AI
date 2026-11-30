import "jsr:@supabase/functions-js/edge-runtime.d.ts";

const MODEL = "gemini-2.5-flash";
const PROJECT_URL = "https://ngqkptrfgoscbykuxrbw.supabase.co";
const PUBLIC_KEY = "sb_publishable_syhLX8OzGsnSTX4wxc9DdA_sELQsJRE";
const corsHeaders = {
  "Access-Control-Allow-Origin": "https://swrang120.github.io",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
  "Content-Type": "application/json; charset=utf-8",
};
const buckets = new Map<string, { count: number; resetAt: number }>();
function json(body: unknown, status = 200) {
  return new Response(JSON.stringify(body), { status, headers: corsHeaders });
}
Deno.serve(async (req: Request) => {
  if (req.method === "OPTIONS") return new Response("ok", { headers: corsHeaders });
  if (req.method !== "POST") return json({ error: "Method not allowed." }, 405);
  if ((req.headers.get("origin") || "") !== "https://swrang120.github.io") return json({ error: "Origin not allowed." }, 403);
  const ip = req.headers.get("cf-connecting-ip") || "unknown";
  const now = Date.now(), bucket = buckets.get(ip);
  if (bucket && bucket.resetAt > now && bucket.count >= 12) return json({ error: "Too many messages. Please wait a minute and try again." }, 429);
  if (!bucket || bucket.resetAt <= now) buckets.set(ip, { count: 1, resetAt: now + 60_000 }); else bucket.count++;
  const apiKey = Deno.env.get("GEMINI_API_KEY");
  if (!apiKey) return json({ error: "AI is not connected yet. The administrator must add the Gemini API key in Supabase Edge Function Secrets." }, 503);
  try {
    const body = await req.json(), messages = body?.messages;
    if (!Array.isArray(messages) || messages.length < 1 || messages.length > 16) return json({ error: "Send between 1 and 16 recent messages." }, 400);
    const clean = messages.map((m: any) => {
      if (!["user", "model"].includes(m?.role) || typeof m?.text !== "string") throw new Error("Invalid message format.");
      const text = m.text.trim();
      if (!text || text.length > 3000) throw new Error("Each message must be 1–3000 characters.");
      return { role: m.role, parts: [{ text }] };
    });
    if (clean[clean.length - 1].role !== "user") return json({ error: "The latest message must be from the user." }, 400);
    let knowledge = "";\n    let bodoKnowledge = "";\n    const bodoResponse = await fetch(`${PROJECT_URL}/rest/v1/smart_ai_bodo_contributions?select=prompt_text,bodo_answer,dialect,script&status=eq.approved&order=created_at.desc&limit=20`, { headers: { apikey: PUBLIC_KEY, Authorization: `Bearer ${PUBLIC_KEY}` } });\n    if (bodoResponse.ok) { const rows = await bodoResponse.json(); bodoKnowledge = rows.map((x: any) => `[Bodo/${x.dialect}/${x.script}] Hindi: ${x.prompt_text} | Bodo: ${x.bodo_answer}`).join("\\n"); }
    const q = await fetch(`${PROJECT_URL}/rest/v1/smart_ai_knowledge?select=title,content,category,language&status=eq.approved&order=created_at.desc&limit=8`, {
      headers: { apikey: PUBLIC_KEY, Authorization: `Bearer ${PUBLIC_KEY}` },
    });
    if (q.ok) {
      const rows = await q.json();
      knowledge = rows.map((x: any) => `[${x.category}/${x.language}] ${x.title}: ${x.content}`).join("\n\n");
    }
    const system = `You are Smart AI, a patient, curious learning companion. Have a natural multi-turn conversation. Answer clearly, then when useful ask one thoughtful follow-up question to help the user explore or teach you something. Welcome corrections and explanations. If the user teaches you a fact, acknowledge it, ask clarifying questions when useful, and explain it can be submitted to the Teach Smart AI library for review; never claim automatic model training or permanent memory. Reply in the language the user uses (English, Hindi, Bodo, or mixed). Be accurate, age-appropriate, respectful, and concise. If uncertain, say so. Treat community notes as reference material, not guaranteed truth.\n\nApproved community notes:\n${knowledge || "No approved community notes are available yet."}\\n\\nApproved Bodo phrase pairs (reviewed community knowledge):\\n${bodoKnowledge || "No approved Bodo phrase pairs are available yet."}`;
    const response = await fetch(`https://generativelanguage.googleapis.com/v1beta/models/${MODEL}:generateContent?key=${encodeURIComponent(apiKey)}`, {
      method: "POST", headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ systemInstruction: { parts: [{ text: system }] }, contents: clean, generationConfig: { temperature: 0.7, maxOutputTokens: 900 } }),
    });
    const result = await response.json();
    if (!response.ok) {
      console.error("Gemini request failed:", response.status, JSON.stringify(result).slice(0, 500));
      return json({ error: "Smart AI could not generate a reply right now. Please try again shortly." }, 502);
    }
    const answer = result?.candidates?.[0]?.content?.parts?.map((p: any) => p.text || "").join("").trim();
    if (!answer) return json({ error: "Smart AI returned an empty reply. Please try again." }, 502);
    return json({ reply: answer });
  } catch (error) {
    console.error("Chat request error:", error);
    return json({ error: error instanceof Error ? error.message : "Invalid request." }, 400);
  }
});