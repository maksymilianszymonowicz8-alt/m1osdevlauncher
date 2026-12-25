const http = require("node:http");

const PORT = Number(process.env.PORT || 8080);
const ANTHROPIC_API_KEY = process.env.ANTHROPIC_API_KEY;
const M1_CLIENT_TOKEN = process.env.M1_CLIENT_TOKEN;
const CLAUDE_MODEL = process.env.CLAUDE_MODEL;
const ANTHROPIC_VERSION = process.env.ANTHROPIC_VERSION || "2026-10-21";
const MAX_BODY_BYTES = 32 * 1024;
const MAX_MESSAGES = 14;
const MAX_MESSAGE_CHARS = 6000;
const MAX_OUTPUT_TOKENS = 1200;

const buckets = new Map();
const WINDOW_MS = 60_000;
const MAX_REQUESTS_PER_WINDOW = 12;

function json(res, status, value) {
  const body = JSON.stringify(value);
  res.writeHead(status, {
    "content-type": "application/json; charset=utf-8",
    "content-length": Buffer.byteLength(body),
    "cache-control": "no-store",
    "x-content-type-options": "nosniff"
  });
  res.end(body);
}

function readJson(req) {
  return new Promise((resolve, reject) => {
    let size = 0;
    const chunks = [];
    req.on("data", chunk => {
      size += chunk.length;
      if (size > MAX_BODY_BYTES) {
        reject(Object.assign(new Error("Request too large"), { status: 413 }));
        req.destroy();
        return;
      }
      chunks.push(chunk);
    });
    req.on("end", () => {
      try {
        resolve(JSON.parse(Buffer.concat(chunks).toString("utf8")));
      } catch {
        reject(Object.assign(new Error("Invalid JSON"), { status: 400 }));
      }
    });
    req.on("error", reject);
  });
}

function allowedByRateLimit(ip) {
  const now = Date.now();
  let bucket = buckets.get(ip);
  if (!bucket || now - bucket.start >= WINDOW_MS) {
    bucket = { start: now, count: 0 };
    buckets.set(ip, bucket);
  }
  bucket.count += 1;
  return bucket.count <= MAX_REQUESTS_PER_WINDOW;
}

function safeMessages(input) {
  if (!Array.isArray(input) || input.length < 1 || input.length > MAX_MESSAGES) {
    throw Object.assign(new Error("Send between 1 and 14 messages"), { status: 400 });
  }
  const messages = [];
  let system = "You are M1 AI, the helpful assistant built into M1OS. Be clear, friendly, and concise.";
  for (const item of input) {
    if (!item || typeof item.content !== "string" ||
        item.content.length < 1 || item.content.length > MAX_MESSAGE_CHARS) {
      throw Object.assign(new Error("Invalid message content"), { status: 400 });
    }
    if (item.role === "system") {
      system += "\n\n" + item.content.slice(0, MAX_MESSAGE_CHARS);
    } else if (item.role === "user" || item.role === "assistant") {
      messages.push({ role: item.role, content: item.content });
    } else {
      throw Object.assign(new Error("Unsupported message role"), { status: 400 });
    }
  }
  if (!messages.length || messages[messages.length - 1].role !== "user") {
    throw Object.assign(new Error("The last message must be from the user"), { status: 400 });
  }
  return { system, messages };
}

async function handleChat(req, res) {
  if (!ANTHROPIC_API_KEY || !M1_CLIENT_TOKEN || !CLAUDE_MODEL) {
    return json(res, 503, { error: { message: "M1 AI backend is not configured" } });
  }

  const auth = req.headers.authorization || "";
  const supplied = auth.startsWith("Bearer ") ? auth.slice(7) : "";
  if (!supplied || supplied.length !== M1_CLIENT_TOKEN.length ||
      !require("node:crypto").timingSafeEqual(Buffer.from(supplied), Buffer.from(M1_CLIENT_TOKEN))) {
    return json(res, 401, { error: { message: "Unauthorized" } });
  }

  const ip = req.socket.remoteAddress || "unknown";
  if (!allowedByRateLimit(ip)) {
    return json(res, 429, { error: { message: "Too many requests. Please wait a minute." } });
  }

  try {
    const incoming = await readJson(req);
    const { system, messages } = safeMessages(incoming.messages);
    const controller = new AbortController();
    const timeout = setTimeout(() => controller.abort(), 55_000);
    let upstream;
    try {
      upstream = await fetch("https://api.anthropic.com/v1/messages", {
        method: "POST",
        headers: {
          "content-type": "application/json",
          "x-api-key": ANTHROPIC_API_KEY,
          "anthropic-version": ANTHROPIC_VERSION
        },
        body: JSON.stringify({
          model: CLAUDE_MODEL,
          max_tokens: MAX_OUTPUT_TOKENS,
          system,
          messages
        }),
        signal: controller.signal
      });
    } finally {
      clearTimeout(timeout);
    }

    if (!upstream.ok) {
      // Do not forward provider response bodies or credentials to the app.
      const status = upstream.status === 429 ? 429 : 502;
      return json(res, status, { error: { message: "Claude service request failed" } });
    }

    const result = await upstream.json();
    const answer = Array.isArray(result.content)
      ? result.content.filter(part => part && part.type === "text").map(part => part.text).join("\n")
      : "";
    if (!answer) return json(res, 502, { error: { message: "Claude returned no text response" } });

    return json(res, 200, {
      id: result.id || "m1-ai-response",
      object: "chat.completion",
      model: CLAUDE_MODEL,
      choices: [{ index: 0, message: { role: "assistant", content: answer }, finish_reason: "stop" }]
    });
  } catch (error) {
    const status = error.status || (error.name === "AbortError" ? 504 : 500);
    return json(res, status, {
      error: { message: status === 504 ? "Claude request timed out" : (status < 500 ? error.message : "M1 AI request failed") }
    });
  }
}

const server = http.createServer(async (req, res) => {
  if (req.method === "GET" && req.url === "/health") {
    return json(res, 200, { ok: true, service: "m1-ai-backend" });
  }
  if (req.method === "POST" && req.url === "/v1/chat/completions") {
    return handleChat(req, res);
  }
  return json(res, 404, { error: { message: "Not found" } });
});

server.listen(PORT, "0.0.0.0", () => {
  console.log("M1 AI backend listening on port " + PORT);
});
