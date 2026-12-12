const SESSION_TTL_MS = 10 * 60 * 1000;
const MAX_BODY_BYTES = 16 * 1024;
const RATE_WINDOW_MS = 10 * 60 * 1000;
const RATE_LIMIT = 5;

function json(data, status = 200) {
  return new Response(JSON.stringify(data), { status, headers: {
    "Content-Type": "application/json; charset=utf-8",
    "Cache-Control": "no-store, no-cache, must-revalidate",
    "X-Content-Type-Options": "nosniff",
    "Referrer-Policy": "no-referrer"
  }});
}
function html(body, status = 200) {
  return new Response(body, { status, headers: {
    "Content-Type": "text/html; charset=utf-8",
    "Cache-Control": "no-store, no-cache, must-revalidate",
    "X-Content-Type-Options": "nosniff",
    "Referrer-Policy": "no-referrer",
    "Content-Security-Policy": "default-src 'none'; style-src 'unsafe-inline'; script-src 'unsafe-inline'; connect-src 'self'; form-action 'self'; base-uri 'none'; frame-ancestors 'none'"
  }});
}
function randomToken() {
  const bytes = new Uint8Array(32);
  crypto.getRandomValues(bytes);
  return Array.from(bytes, b => b.toString(16).padStart(2, "0")).join("");
}
async function sha256(value) {
  const digest = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(value));
  return Array.from(new Uint8Array(digest), b => b.toString(16).padStart(2, "0")).join("");
}
function safeEqual(a, b) {
  if (typeof a !== "string" || typeof b !== "string" || a.length !== b.length) return false;
  let mismatch = 0;
  for (let i = 0; i < a.length; i++) mismatch |= a.charCodeAt(i) ^ b.charCodeAt(i);
  return mismatch === 0;
}
function validSubscription(value) {
  if (!value || typeof value !== "object" || Array.isArray(value)) return false;
  const allowed = new Set(["name", "type", "server", "username", "password", "mac"]);
  if (Object.keys(value).some(key => !allowed.has(key))) return false;
  const name = typeof value.name === "string" ? value.name.trim() : "";
  const type = typeof value.type === "string" ? value.type.toUpperCase() : "";
  const server = typeof value.server === "string" ? value.server.trim() : "";
  const username = typeof value.username === "string" ? value.username : "";
  const password = typeof value.password === "string" ? value.password : "";
  const mac = typeof value.mac === "string" ? value.mac.trim().toUpperCase() : "";
  if (!name || name.length > 80 || server.length > 2048 || username.length > 256 ||
      password.length > 256 || mac.length > 32) return false;
  if (!["M3U", "M3U8", "XTREAM", "STALKER"].includes(type)) return false;
  let parsed;
  try { parsed = new URL(server); } catch { return false; }
  if (!["http:", "https:"].includes(parsed.protocol) || !parsed.hostname) return false;
  if (type === "XTREAM" && (!username.trim() || !password)) return false;
  if (type === "STALKER" && !/^([0-9A-F]{2}:){5}[0-9A-F]{2}$/.test(mac)) return false;
  return true;
}
function page(token) {
  return "<!doctype html><html lang=\"fr\"><meta charset=\"utf-8\"><meta name=\"viewport\" content=\"width=device-width,initial-scale=1\">" +
    "<title>LILI8K — Ajouter un abonnement</title><body style=\"font-family:Arial,sans-serif;background:#100d08;color:#fff;padding:22px;max-width:560px;margin:auto\">" +
    "<h2>LILI8K — Ajouter un abonnement</h2><p>Envoyez uniquement un nouvel abonnement vers votre téléviseur LILI8K. Ce lien expire après 10 minutes et ne peut être utilisé qu'une fois.</p>" +
    "<form method=\"post\" action=\"/api/submit\"><input type=\"hidden\" name=\"token\" value=\"" + token + "\">" +
    "<label>Nom de l'abonnement</label><input name=\"name\" maxlength=\"80\" required>" +
    "<label>Type</label><select name=\"type\"><option>M3U</option><option>M3U8</option><option>XTREAM</option><option>STALKER</option></select>" +
    "<label>URL du serveur / playlist / portail</label><input name=\"server\" maxlength=\"2048\" type=\"url\" placeholder=\"https://\" required>" +
    "<label>Nom d'utilisateur (Xtream)</label><input name=\"username\" maxlength=\"256\" autocomplete=\"off\">" +
    "<label>Mot de passe (Xtream)</label><input name=\"password\" maxlength=\"256\" type=\"password\" autocomplete=\"new-password\">" +
    "<label>Adresse MAC (Stalker)</label><input name=\"mac\" maxlength=\"32\" placeholder=\"00:1A:79:XX:XX:XX\">" +
    "<button type=\"submit\">Envoyer vers le téléviseur</button></form>" +
    "<style>input,select,button{box-sizing:border-box;width:100%;padding:12px;margin:7px 0 15px;border-radius:10px;border:1px solid #C49A35}button{background:#C49A35;color:#100d08;font-weight:bold}label{display:block;color:#d5cdbb}</style></body></html>";
}

export class PairingStore {
  constructor(state, env) { this.state = state; this.env = env; }

  async fetch(request) {
    const url = new URL(request.url);

    if (url.pathname === "/__rate" && request.method === "POST") {
      const now = Date.now();
      const prior = (await this.state.storage.get("rateHits")) || [];
      const recent = prior.filter(time => now - time < RATE_WINDOW_MS);
      if (recent.length >= RATE_LIMIT) return json({ error: "Rate limit exceeded" }, 429);
      recent.push(now);
      await this.state.storage.put("rateHits", recent);
      await this.state.storage.setAlarm(now + RATE_WINDOW_MS);
      return json({ ok: true });
    }

    if (url.pathname === "/__init" && request.method === "POST") {
      if (await this.state.storage.get("expiresAt")) return json({ error: "Already initialized" }, 409);
      const body = await request.json().catch(() => null);
      if (!body || typeof body.phoneToken !== "string" || typeof body.tvSecret !== "string")
        return json({ error: "Invalid initialization" }, 400);
      const expiresAt = Date.now() + SESSION_TTL_MS;
      await this.state.storage.put({
        phoneTokenHash: await sha256(body.phoneToken),
        tvSecretHash: await sha256(body.tvSecret),
        expiresAt,
        submitted: false
      });
      await this.state.storage.setAlarm(expiresAt);
      return json({ ok: true, expiresAt });
    }

    const state = Object.fromEntries(await this.state.storage.get(["phoneTokenHash", "tvSecretHash", "expiresAt", "submitted", "subscription"]));
    if (!state.expiresAt || Date.now() >= state.expiresAt) return json({ error: "Session expired" }, 410);

    if (url.pathname === "/__page-check" && request.method === "POST") {
      const body = await request.json().catch(() => null);
      const matches = body && safeEqual(await sha256(String(body.phoneToken || "")), state.phoneTokenHash);
      return matches && !state.submitted ? json({ ok: true }) : json({ error: "Invalid or used session" }, 403);
    }
    if (url.pathname === "/__submit" && request.method === "POST") {
      const body = await request.json().catch(() => null);
      if (!body || !safeEqual(await sha256(String(body.phoneToken || "")), state.phoneTokenHash))
        return json({ error: "Invalid session" }, 403);
      if (!validSubscription(body.subscription)) return json({ error: "Invalid subscription" }, 400);
      const outcome = await this.state.storage.transaction(async txn => {
        const current = Object.fromEntries(await txn.get(["phoneTokenHash", "expiresAt", "submitted"]));
        if (!current.expiresAt || Date.now() >= current.expiresAt) return "expired";
        if (!safeEqual(await sha256(String(body.phoneToken || "")), current.phoneTokenHash)) return "invalid";
        if (current.submitted) return "used";
        await txn.put({ submitted: true, delivered: false, subscription: body.subscription });
        return "stored";
      });
      if (outcome === "expired") return json({ error: "Session expired" }, 410);
      if (outcome === "invalid") return json({ error: "Invalid session" }, 403);
      if (outcome === "used") return json({ error: "Session already used" }, 409);
      return json({ success: true });
    }
    if (url.pathname === "/__take" && request.method === "POST") {
      const body = await request.json().catch(() => null);
      const outcome = await this.state.storage.transaction(async txn => {
        const current = Object.fromEntries(await txn.get(["tvSecretHash", "expiresAt", "submitted", "delivered", "subscription"]));
        if (!current.expiresAt || Date.now() >= current.expiresAt) return { kind: "expired" };
        if (!safeEqual(await sha256(String(body?.tvSecret || "")), current.tvSecretHash)) return { kind: "invalid" };
        if (current.delivered) return { kind: "delivered" };
        if (!current.submitted || !current.subscription) return { kind: "pending" };
        return { kind: "ready", subscription: current.subscription };
      });
      if (outcome.kind === "expired") return json({ error: "Session expired" }, 410);
      if (outcome.kind === "invalid") return json({ error: "Invalid receiver" }, 403);
      if (outcome.kind === "pending") return json({ pending: true }, 202);
      if (outcome.kind === "delivered") return json({ delivered: true }, 200);
      return json({ subscription: outcome.subscription });
    }

    if (url.pathname === "/__ack" && request.method === "POST") {
      const body = await request.json().catch(() => null);
      const outcome = await this.state.storage.transaction(async txn => {
        const current = Object.fromEntries(await txn.get(["tvSecretHash", "expiresAt", "submitted", "subscription"]));
        if (!current.expiresAt || Date.now() >= current.expiresAt) return "expired";
        if (!safeEqual(await sha256(String(body?.tvSecret || "")), current.tvSecretHash)) return "invalid";
        if (!current.submitted || !current.subscription) return "pending";
        await txn.put({ delivered: true });
        await txn.delete("subscription");
        return "ok";
      });
      if (outcome === "expired") return json({ error: "Session expired" }, 410);
      if (outcome === "invalid") return json({ error: "Invalid receiver" }, 403);
      if (outcome === "pending") return json({ error: "Nothing to acknowledge" }, 409);
      return json({ delivered: true });
    }

    if (url.pathname === "/__status" && request.method === "POST") {
      const body = await request.json().catch(() => null);
      const current = Object.fromEntries(await this.state.storage.get(["phoneTokenHash", "expiresAt", "submitted", "delivered"]));
      if (!current.expiresAt || Date.now() >= current.expiresAt) return json({ error: "Session expired" }, 410);
      if (!safeEqual(await sha256(String(body?.phoneToken || "")), current.phoneTokenHash))
        return json({ error: "Invalid session" }, 403);
      return json({ submitted: Boolean(current.submitted), delivered: Boolean(current.delivered) });
    }
    return json({ error: "Not found" }, 404);
  }

  async alarm() { await this.state.storage.deleteAll(); }
}


const WATCH_ROOM_TTL_MS = 3 * 60 * 60 * 1000;
const WATCH_CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
function randomRoomCode() {
  const bytes = new Uint8Array(8);
  crypto.getRandomValues(bytes);
  return Array.from(bytes, value => WATCH_CODE_ALPHABET[value % WATCH_CODE_ALPHABET.length]).join("");
}

export class WatchPartyRoom {
  constructor(state, env) { this.state = state; this.env = env; }

  async fetch(request) {
    const url = new URL(request.url);
    const body = request.method === "POST" ? await request.json().catch(() => null) : null;
    if (url.pathname === "/__init" && request.method === "POST") {
      if (await this.state.storage.get("expiresAt")) return json({ error: "Room already exists" }, 409);
      if (!body || typeof body.hostToken !== "string" || typeof body.title !== "string" ||
          typeof body.mediaKey !== "string") return json({ error: "Invalid room" }, 400);
      const expiresAt = Date.now() + WATCH_ROOM_TTL_MS;
      await this.state.storage.put({
        hostTokenHash: await sha256(body.hostToken),
        title: body.title.slice(0, 180),
        mediaKey: body.mediaKey.slice(0, 256),
        positionMs: 0,
        isPlaying: false,
        updatedAt: Date.now(),
        guestTokenHashes: [],
        expiresAt
      });
      await this.state.storage.setAlarm(expiresAt);
      return json({ ok: true, expiresAt });
    }

    const current = Object.fromEntries(await this.state.storage.get([
      "hostTokenHash", "title", "mediaKey", "positionMs", "isPlaying",
      "updatedAt", "guestTokenHashes", "expiresAt"
    ]));
    if (!current.expiresAt || Date.now() >= current.expiresAt) return json({ error: "Room expired" }, 410);

    if (url.pathname === "/__join" && request.method === "POST") {
      if (!body || typeof body.guestToken !== "string") return json({ error: "Invalid guest" }, 400);
      const hashes = current.guestTokenHashes || [];
      if (hashes.length >= 12) return json({ error: "Room is full" }, 409);
      hashes.push({ hash: await sha256(body.guestToken), name: String(body.displayName || "ضيف").slice(0, 40) });
      await this.state.storage.put("guestTokenHashes", hashes);
      return json({ ok: true, title: current.title, mediaKey: current.mediaKey });
    }

    if (url.pathname === "/__poll" && request.method === "POST") {
      if (!body || typeof body.token !== "string") return json({ error: "Invalid token" }, 403);
      const tokenHash = await sha256(body.token);
      const isHost = safeEqual(tokenHash, current.hostTokenHash);
      const isGuest = (current.guestTokenHashes || []).some(item => safeEqual(tokenHash, item.hash));
      if (!isHost && !isGuest) return json({ error: "Invalid token" }, 403);
      return json({
        title: current.title, mediaKey: current.mediaKey, positionMs: current.positionMs,
        isPlaying: current.isPlaying, updatedAt: current.updatedAt,
        expiresAt: current.expiresAt, role: isHost ? "host" : "guest"
      });
    }

    if (url.pathname === "/__update" && request.method === "POST") {
      if (!body || typeof body.token !== "string" ||
          !safeEqual(await sha256(body.token), current.hostTokenHash)) return json({ error: "Host only" }, 403);
      const positionMs = Number(body.positionMs);
      if (!Number.isFinite(positionMs) || positionMs < 0 || positionMs > 7 * 24 * 60 * 60 * 1000 ||
          typeof body.isPlaying !== "boolean") return json({ error: "Invalid playback state" }, 400);
      const patch = {
        positionMs: Math.floor(positionMs), isPlaying: body.isPlaying,
        updatedAt: Date.now()
      };
      if (typeof body.title === "string" && body.title.trim()) patch.title = body.title.slice(0, 180);
      if (typeof body.mediaKey === "string" && body.mediaKey.trim()) patch.mediaKey = body.mediaKey.slice(0, 256);
      await this.state.storage.put(patch);
      return json({ ok: true });
    }

    if (url.pathname === "/__leave" && request.method === "POST") {
      if (!body || typeof body.token !== "string") return json({ error: "Invalid token" }, 403);
      const tokenHash = await sha256(body.token);
      if (safeEqual(tokenHash, current.hostTokenHash)) {
        await this.state.storage.deleteAll();
        return json({ ok: true, closed: true });
      }
      const guests = (current.guestTokenHashes || []).filter(item => !safeEqual(tokenHash, item.hash));
      await this.state.storage.put("guestTokenHashes", guests);
      return json({ ok: true, closed: false });
    }
    return json({ error: "Not found" }, 404);
  }

  async alarm() { await this.state.storage.deleteAll(); }
}

export default {
  async fetch(request, env) {
    const url = new URL(request.url);

    if (url.pathname === "/health" && request.method === "GET")
      return json({ service: "LILI8K QR Relay", status: "ready" });

    if (url.pathname === "/api/sessions" && request.method === "POST") {
      const ip = request.headers.get("CF-Connecting-IP");
      if (!ip) return json({ error: "Client address unavailable" }, 400);
      const rateId = env.PAIRING.idFromName("rate:" + ip);
      const rateResult = await env.PAIRING.get(rateId).fetch("https://pairing.internal/__rate", { method: "POST" });
      if (!rateResult.ok) return json({ error: "Too many pairing sessions. Try again later." }, 429);

      const phoneToken = randomToken();
      const tvSecret = randomToken();
      const id = env.PAIRING.idFromName(phoneToken);
      const initialized = await env.PAIRING.get(id).fetch("https://pairing.internal/__init", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ phoneToken, tvSecret })
      });
      if (!initialized.ok) return json({ error: "Could not create pairing session" }, 500);
      return json({ phoneToken, tvSecret, expiresIn: SESSION_TTL_MS / 1000, url: url.origin + "/?t=" + phoneToken }, 201);
    }

    if (url.pathname === "/" && request.method === "GET") {
      const phoneToken = url.searchParams.get("t") || "";
      if (!/^[a-f0-9]{64}$/.test(phoneToken))
        return html("<h2>LILI8K QR Relay</h2><p>Ouvrez le lien QR affiché sur votre téléviseur.</p>");
      const id = env.PAIRING.idFromName(phoneToken);
      const check = await env.PAIRING.get(id).fetch("https://pairing.internal/__page-check", {
        method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify({ phoneToken })
      });
      if (!check.ok) return html("<h2>QR expiré ou déjà utilisé.</h2><p>Générez un nouveau QR depuis LILI8K.</p>", 410);
      return html(page(phoneToken));
    }

    if (url.pathname === "/api/submit" && request.method === "POST") {
      const declaredLength = Number(request.headers.get("Content-Length") || 0);
      if (declaredLength > MAX_BODY_BYTES) return html("<h2>Formulaire trop volumineux.</h2>", 413);
      let form;
      try {
        const rawBody = await request.arrayBuffer();
        if (rawBody.byteLength > MAX_BODY_BYTES) return html("<h2>Formulaire trop volumineux.</h2>", 413);
        form = await new Request(request.url, { method: "POST", headers: request.headers, body: rawBody }).formData();
      } catch { return html("<h2>Formulaire invalide.</h2>", 400); }
      const phoneToken = String(form.get("token") || "");
      if (!/^[a-f0-9]{64}$/.test(phoneToken)) return html("<h2>Session invalide.</h2>", 403);
      const subscription = {
        name: String(form.get("name") || "").trim(),
        type: String(form.get("type") || "").toUpperCase(),
        server: String(form.get("server") || "").trim(),
        username: String(form.get("username") || ""),
        password: String(form.get("password") || ""),
        mac: String(form.get("mac") || "").trim().toUpperCase()
      };
      if (!validSubscription(subscription))
        return html("<h2>Informations invalides.</h2><p>Vérifiez les champs et réessayez.</p>", 400);
      const id = env.PAIRING.idFromName(phoneToken);
      const result = await env.PAIRING.get(id).fetch("https://pairing.internal/__submit", {
        method: "POST", headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ phoneToken, subscription })
      });
      if (!result.ok)
        return html("<h2>QR expiré ou déjà utilisé.</h2><p>Générez un nouveau QR depuis LILI8K.</p>", result.status);
      return html("<h2>Abonnement transmis à LILI8K.</h2><p>Gardez cette page ouverte pendant que le téléviseur confirme l’enregistrement…</p><p id='delivery'>En attente de confirmation du téléviseur.</p><script>const token=" + JSON.stringify(phoneToken) + ";const status=document.getElementById('delivery');let attempts=0;async function check(){try{const r=await fetch('/api/status',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({phoneToken:token})});if(r.ok){const s=await r.json();if(s.delivered){status.textContent='Abonnement reçu et enregistré sur votre téléviseur LILI8K. Vous pouvez fermer cette page.';return;}}}catch(e){}if(++attempts<150){setTimeout(check,2000);}else{status.textContent='Le téléviseur n’a pas encore confirmé. Vérifiez LILI8K.';}}check();</script>");
    }


    if (url.pathname === "/api/watch/create" && request.method === "POST") {
      const body = await request.json().catch(() => null);
      if (!body || typeof body.title !== "string" || typeof body.mediaKey !== "string" ||
          !body.title.trim() || !body.mediaKey.trim()) return json({ error: "Invalid watch party" }, 400);
      const roomCode = randomRoomCode();
      const hostToken = randomToken();
      const id = env.WATCH_PARTY.idFromName(roomCode);
      const initialized = await env.WATCH_PARTY.get(id).fetch("https://watch.internal/__init", {
        method: "POST", headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ hostToken, title: body.title, mediaKey: body.mediaKey })
      });
      if (!initialized.ok) return json({ error: "Could not create watch party" }, 500);
      return json({ roomCode, token: hostToken, expiresIn: WATCH_ROOM_TTL_MS / 1000 }, 201);
    }

    if (url.pathname === "/api/watch/join" && request.method === "POST") {
      const body = await request.json().catch(() => null);
      const roomCode = String(body?.roomCode || "").toUpperCase().trim();
      if (!/^[A-HJ-NP-Z2-9]{8}$/.test(roomCode)) return json({ error: "Invalid room code" }, 400);
      const guestToken = randomToken();
      const id = env.WATCH_PARTY.idFromName(roomCode);
      const joined = await env.WATCH_PARTY.get(id).fetch("https://watch.internal/__join", {
        method: "POST", headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ guestToken, displayName: body.displayName || "ضيف" })
      });
      if (!joined.ok) return joined;
      const room = await joined.json();
      return json({ roomCode, token: guestToken, title: room.title, mediaKey: room.mediaKey }, 201);
    }

    if (url.pathname.startsWith("/api/watch/") &&
        ["POST"].includes(request.method) &&
        ["/api/watch/poll", "/api/watch/update", "/api/watch/leave"].includes(url.pathname)) {
      const body = await request.json().catch(() => null);
      const roomCode = String(body?.roomCode || "").toUpperCase().trim();
      if (!/^[A-HJ-NP-Z2-9]{8}$/.test(roomCode) || typeof body?.token !== "string")
        return json({ error: "Invalid watch request" }, 400);
      const action = url.pathname.endsWith("/poll") ? "__poll" :
        url.pathname.endsWith("/update") ? "__update" : "__leave";
      const id = env.WATCH_PARTY.idFromName(roomCode);
      return env.WATCH_PARTY.get(id).fetch("https://watch.internal/" + action, {
        method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify(body)
      });
    }

    if (url.pathname === "/api/ack" && request.method === "POST") {
      const body = await request.json().catch(() => null);
      if (!body || !/^[a-f0-9]{64}$/.test(String(body.phoneToken || "")) || !/^[a-f0-9]{64}$/.test(String(body.tvSecret || "")))
        return json({ error: "Invalid receiver request" }, 400);
      const id = env.PAIRING.idFromName(body.phoneToken);
      return env.PAIRING.get(id).fetch("https://pairing.internal/__ack", { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify({ tvSecret: body.tvSecret }) });
    }
    if (url.pathname === "/api/status" && request.method === "POST") {
      const body = await request.json().catch(() => null);
      if (!body || !/^[a-f0-9]{64}$/.test(String(body.phoneToken || ""))) return json({ error: "Invalid session" }, 400);
      const id = env.PAIRING.idFromName(body.phoneToken);
      return env.PAIRING.get(id).fetch("https://pairing.internal/__status", { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify({ phoneToken: body.phoneToken }) });
    }

    if (url.pathname === "/api/take" && request.method === "POST") {
      const declaredLength = Number(request.headers.get("Content-Length") || 0);
      if (declaredLength > 2048) return json({ error: "Request too large" }, 413);
      const rawBody = await request.arrayBuffer();
      if (rawBody.byteLength > 2048) return json({ error: "Request too large" }, 413);
      const body = await (async () => { try { return JSON.parse(new TextDecoder().decode(rawBody)); } catch { return null; } })();
      if (!body || !/^[a-f0-9]{64}$/.test(String(body.phoneToken || "")) ||
          !/^[a-f0-9]{64}$/.test(String(body.tvSecret || "")))
        return json({ error: "Invalid receiver request" }, 400);
      const id = env.PAIRING.idFromName(body.phoneToken);
      return env.PAIRING.get(id).fetch("https://pairing.internal/__take", {
        method: "POST", headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ tvSecret: body.tvSecret })
      });
    }
    return json({ error: "Not found" }, 404);
  }
};
