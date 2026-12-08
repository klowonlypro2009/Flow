export interface Env {
  AI: Ai;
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

    try {
      const result = await env.AI.run("@cf/meta/llama-3.1-8b-instruct", {
        messages: [{ role: "user", content: body.prompt }],
        max_tokens: 512,
        temperature: 0.7,
      }) as { response?: string };
      const text = result.response?.trim();
      if (!text) return json({ error: "The cloud model returned an empty response." }, 502);
      return json({ text });
    } catch {
      return json({ error: "Cloud AI is busy or its free daily allowance has been reached. Try again later." }, 503);
    }
  },
};
