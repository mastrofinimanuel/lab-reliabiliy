(async () => {
  const BASE = "http://127.0.0.1:8082";
  const RUN_ID = `showcase-${new Date().toISOString().replace(/[:.]/g, "-")}`;
  const sleep = ms => new Promise(resolve => setTimeout(resolve, ms));
  const localTime = () => new Date().toLocaleString("it-IT", { hour12: false });
  const results = [];

  function log(message) {
    console.log(`[${localTime()}] ${message}`);
  }

  async function send(phase) {
    const key = `${RUN_ID}-${crypto.randomUUID()}`;
    const body = {
      deviceId: "showcase-device",
      areaId: "showcase-area",
      measuredAt: new Date().toISOString(),
      value: Number((18 + Math.random() * 12).toFixed(2)),
      unit: "C"
    };

    try {
      const response = await fetch(`${BASE}/measures`, {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          "Idempotency-Key": key
        },
        body: JSON.stringify(body)
      });

      results.push({ phase, status: response.status });
      return response.status;
    } catch (error) {
      results.push({ phase, status: "FETCH_ERROR" });
      console.warn(`[${localTime()}] ${phase}: errore di rete`, error);
      return "FETCH_ERROR";
    }
  }

  async function phase(name, durationMs, concurrency, intervalMs) {
    const started = Date.now();
    const ends = started + durationMs;
    const before = results.length;

    log(`INIZIO ${name}`);

    while (Date.now() < ends) {
      const batch = Math.min(concurrency, 20);
      await Promise.all(Array.from({ length: batch }, () => send(name)));
      const remaining = ends - Date.now();
      if (remaining > 0) await sleep(Math.min(intervalMs, remaining));
    }

    const counts = {};
    for (const result of results.slice(before)) {
      counts[result.status] = (counts[result.status] || 0) + 1;
    }

    log(`FINE ${name} — esiti: ${JSON.stringify(counts)}`);
  }

  try {
    const health = await fetch(`${BASE}/actuator/health`);
    if (!health.ok) {
      throw new Error(`Actuator health ha risposto HTTP ${health.status}`);
    }

    log("Questa simulazione può essere avviata dall'indirizzo: http://127.0.0.1:8082/actuator/health")
    log(`Avvio simulazione ${RUN_ID}`);
    log("La console deve rimanere aperta durante la simulazione.");

    await phase("BASELINE-1", 25_000, 1, 1_000);

    // Burst per consumare il RateLimiter e produrre risposte 429.
    await phase("RATE-LIMITER-BURST", 18_000, 18, 3_000);

    // Lascia spazio per vedere la fine del burst e il rinnovo dei permessi.
    await phase("RECUPERO-DOPO-BURST", 15_000, 1, 2_000);

    // Richieste concorrenti: osserva i permessi Bulkhead e gli eventuali 503.
    await phase("BULKHEAD-BURST", 25_000, 16, 2_000);

    await phase("BASELINE-2", 15_000, 1, 1_500);

    log("DB OUTAGE: ORA esegui 'docker compose stop postgres', aspetta circa 20 secondi e poi esegui il comando 'docker compose start postgres'.");
    log("La fase dura 50 secondi; riavvia postgres dopo circa 20 secondi.");
    await phase("DB-OUTAGE", 50_000, 10, 2_000);

    log("RECOVERY: postgres dovrebbe essere in avvio o già disponibile.");
    await phase("RECOVERY-AND-CIRCUIT-PROBES", 50_000, 1, 2_000);

    const totals = {};
    for (const result of results) {
      totals[result.status] = (totals[result.status] || 0) + 1;
    }

    log(`SIMULAZIONE COMPLETATA — ${results.length} richieste`);
    console.table(totals);
    console.log(`ID simulazione: ${RUN_ID}`);
    console.log("Usa gli orari INIZIO/FINE delle fasi per restringere l’intervallo in Grafana.");
  } catch (error) {
    console.error("Simulazione interrotta:", error);
  }
})();