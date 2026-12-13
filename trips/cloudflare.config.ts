import { bindings, defineConfig, triggers } from "cf/config"
import * as entrypoint from "./src/index.ts" with { type: "cf-worker" }

export default defineConfig({
  worker: {
    name: "viaggio-trips",
    domains: ["viaggio.seebs.biz"],
    compatibilityDate: "2026-11-04",
    entrypoint,
    triggers: [triggers.scheduled({schedule: "17 * * * *"})],
    env: {
      DB: bindings.d1({name: "viaggio-trips"}),
      AI: bindings.ai({}),
      ART: bindings.rateLimit({namespace: "37628083", simple: {limit: 20, period: 60}}),
      ART_MISS: bindings.rateLimit({namespace: "37628084", simple: {limit: 2, period: 60}}),
      CREATE: bindings.rateLimit({namespace: "37628081", simple: {limit: 5, period: 60}}),
      ACCESS: bindings.rateLimit({namespace: "37628082", simple: {limit: 100, period: 60}})
    }
  }
})
