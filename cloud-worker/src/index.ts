export interface Env {
  GEMINI_API_KEY: string;
  FLOW_ACCESS_TOKEN: string;
}

const cors = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
  "Access-Control-Allow-Headers": "Content-Type, Authorization",
  "Content-Type": "application/json; charset=utf-8",
};

function json(data: unknown, status = 200): Response {
  return new Response(JSON.stringify(data), { status, headers: cors });
}

export default {
  async fetch(request: Request, env: Env): Promise<Response> {
    if (request.method === "OPTIONS") return new Response(null, { status: 204, headers: cors });
    if (request.method !== "POST") return json({ error: "Use POST." }, 405);

    const supplied = request.headers.get("Authorization") || "";
    if (!env.FLOW_ACCESS_TOKEN || supplied !== `Bearer ${env.FLOW_ACCESS_TOKEN}`) {
      return json({ error: "Unauthorized." }, 401);
    }

    let body: { prompt?: unknown };
    try { body = await request.json() as { prompt?: unknown }; }
    catch { return json({ error: "Invalid JSON." }, 400); }

    if (typeof body.prompt !== "string" || !body.prompt.trim()) {
      return json({ error: "A prompt is required." }, 400);
    }
    if (body.prompt.length > 16000) return json({ error: "Prompt is too long." }, 413);
    if (!env.GEMINI_API_KEY) return json({ error: "Cloud AI is not configured on the server." }, 503);

    try {
      const upstream = await fetch(
        "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=" +
          encodeURIComponent(env.GEMINI_API_KEY),
        {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({
            contents: [{ role: "user", parts: [{ text: body.prompt }] }],
            generationConfig: { temperature: 0.7, maxOutputTokens: 512 },
          }),
        },
      );
      const result = await upstream.json() as {
        candidates?: Array<{ content?: { parts?: Array<{ text?: string }> } }>;
        error?: { message?: string };
      };
      if (!upstream.ok) {
        return json({ error: result.error?.message || "The AI provider rejected the request." }, upstream.status);
      }
      const text = result.candidates?.[0]?.content?.parts?.map(part => part.text || "").join("").trim();
      if (!text) return json({ error: "The AI provider returned an empty response." }, 502);
      return json({ text });
    } catch {
      return json({ error: "Could not reach the AI provider. Please try again." }, 502);
    }
  },
};
