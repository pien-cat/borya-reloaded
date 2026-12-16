// Приёмник отчётов Borya Reloaded: мод шлёт POST /report (JSON), воркер пересылает отчёт файлом в Telegram.
// Токен бота и чат — только в секретах воркера (wrangler secret put), в моде их нет.
// Защита: размер, обязательные поля, лимит 3 отчёта в минуту и 20 в сутки с одного IP.

const МАКС_ТЕЛО = 256 * 1024;
const МАКС_ТЕКСТ = 2000;
const МАКС_ЛОГ = 200 * 1024;

function ответ(статус, тело) {
  return new Response(JSON.stringify(тело), { status: статус, headers: { "content-type": "application/json; charset=utf-8" } });
}

function строка(x, макс) {
  return typeof x === "string" ? x.slice(0, макс) : "";
}

async function лимит(env, ключ) {
  if (env.LIMIT_MINUTE) {
    const { success } = await env.LIMIT_MINUTE.limit({ key: ключ });
    if (!success) return false;
  }
  if (env.LIMIT_DAY) {
    // счётчик на сутки в KV: ключ живёт 24 ч
    const к = "day:" + ключ + ":" + new Date().toISOString().slice(0, 10);
    const было = parseInt((await env.LIMIT_DAY.get(к)) || "0", 10);
    if (было >= 20) return false;
    await env.LIMIT_DAY.put(к, String(было + 1), { expirationTtl: 90000 });
  }
  return true;
}

export default {
  async fetch(request, env) {
    const url = new URL(request.url);
    if (request.method === "GET" && url.pathname === "/") return new Response("Borya Reloaded reports: ok\n");
    if (url.pathname !== "/report") return ответ(404, { ok: false, error: "нет такого адреса" });
    if (request.method !== "POST") return ответ(405, { ok: false, error: "только POST" });
    if (!env.BOT_TOKEN || !env.CHAT_ID) return ответ(500, { ok: false, error: "приёмник не настроен" });

    const длина = parseInt(request.headers.get("content-length") || "0", 10);
    if (длина > МАКС_ТЕЛО) return ответ(413, { ok: false, error: "слишком большой отчёт" });
    const ip = request.headers.get("cf-connecting-ip") || "?";
    if (!(await лимит(env, ip))) return ответ(429, { ok: false, error: "слишком часто, попробуй позже" });

    let т;
    try {
      const сырое = await request.text();
      if (сырое.length > МАКС_ТЕЛО) return ответ(413, { ok: false, error: "слишком большой отчёт" });
      т = JSON.parse(сырое);
    } catch (e) {
      return ответ(400, { ok: false, error: "не JSON" });
    }
    if (т.app !== "borya-reloaded") return ответ(400, { ok: false, error: "не отчёт Бори" });

    const мод = строка(т.mod, 40), игра = строка(т.mc, 40), номер = строка(String(т.mark ?? ""), 10);
    const текст = строка(т.text, МАКС_ТЕКСТ).trim();
    const моды = строка(т.mods, 20000);
    const лог = строка(т.log, МАКС_ЛОГ);
    if (!лог && !текст) return ответ(400, { ok: false, error: "пустой отчёт" });

    const подпись = ("Borya Reloaded " + мод + " · MC " + игра + " · отметка " + номер + "\n\n" + (текст || "(без слов)")).slice(0, 1000);
    const файл = "Отметка " + номер + "\nмод: " + мод + "\nигра: " + игра + "\nтекст: " + (текст || "(без слов)") +
      "\n\n==== моды ====\n" + моды + "\n\n==== конец latest.log ====\n" + лог;

    const форма = new FormData();
    форма.append("chat_id", env.CHAT_ID);
    форма.append("caption", подпись);
    форма.append("document", new Blob([файл], { type: "text/plain" }), "borya-" + мод + "-otmetka-" + номер + ".txt");
    const база = env.TG_API || "https://api.telegram.org";
    let r;
    try {
      r = await fetch(база + "/bot" + env.BOT_TOKEN + "/sendDocument", { method: "POST", body: форма });
    } catch (e) {
      return ответ(502, { ok: false, error: "Telegram недоступен" });
    }
    if (!r.ok) return ответ(502, { ok: false, error: "Telegram ответил " + r.status });
    return ответ(200, { ok: true });
  },
};
