# Rolecolonies — Master Project Status
> Last updated: 2026-05-30 | For agents: read this file FIRST before touching any code.

---

## ✅ COMPLETED

### Documentation (`Documentations/`)
All 18 documentation files written. See `Documentations/README.md` for navigation.
- `README.md`, `HowItWorks.md`
- `architecture/` — overview, inter-mod-communication, data-persistence, economy
- `mods/` — citynpcs, cityshops, cityestates
- `services/` — ai-service, dashboard
- `gameplay/` — employment, real-estate, shops, pizza-delivery
- `development/` — setup, building, adding-features

### citynpcs-1.21.1 Java
| File | Status | Notes |
|------|--------|-------|
| `data/ConversationData.java` | ✅ Done | Added NPC role system: `setNpcRole()`, `getNpcRole()`, `getNpcRoleStore()`, `isManager()`. Maps: `npcRoleType`, `npcRoleStore`. NBT keys: `NpcRoleType`, `NpcRoleStore` |
| `NpcScheduleData.java` | ✅ Done | Full NPC commute state machine. Enum: `HOME_IDLE, COMMUTING_TO_WORK, AT_WORK_MOVING, AT_WORK_DWELLING, DELIVERING, RETURNING_FROM_DELIVERY, COMMUTING_HOME`. Fields: home pos, storeId, role, shiftStart/EndTick, waypointIndex, delivery target |
| `CityRegionData.java` | ✅ Done | City boundary zones (NPC nav only, ZERO player restrictions). AABB regions with names/descriptions. pos1/pos2 session selection. `randomWanderPoint()`, `buildCityContextString()`. NBT key: `citynpcs_regions` |

### city-ai-dashboard
| File | Status | Notes |
|------|--------|-------|
| `tailwind.config.js` | ✅ Done | Extended palette (dark-950→500), glow shadows, 8 new animations (shimmer, glowPulse, float, numberUp, barFill) |
| `src/index.css` | ✅ Done | Full design system: glass-panel, buttons, nav-item, badges (5 variants), data-table, progress-bar, tracker stages, skeleton loader |
| `package.json` (deps) | ✅ Done | `react-router-dom` installed |

---

## ❌ NOT STARTED — MUST BE DONE

### citynpcs-1.21.1 Java — New Files

| File | Priority | What it does |
|------|----------|--------------|
| `NpcPersonaData.java` | 🔴 HIGH | SavedData. Per-NPC: name, personality traits (`List<String>`), backstory, relationships (`Map<String,String>` npcUuid→opinion), currentMood (`String`), lastMoodUpdateEpoch (`long`). Has `buildPersonaSystemPrompt(npcUuid)→String`. NBT key: `citynpcs_personas` |
| `NpcBehaviorSystem.java` | 🔴 HIGH | `@SubscribeEvent` on `LevelTickEvent.Post`. Fires every 40 ticks (2s), OVERWORLD only. Iterates all NpcScheduleData schedules. State machine: check isWorkTime() → issue nav commands → check arrival (distanceTo < 2.5) → advance waypoint. Reads StoreWaypointData via reflection. Handles pizza delivery completion (distanceTo < 3.0 → give item → update PizzaOrderData). |
| `NpcNavigationHelper.java` | 🔴 HIGH | Static helper. `navigateTo(ServerLevel, String npcUuid, double x, double y, double z, double speed)→boolean`. Try cast to `PathfinderMob` first. Reflection fallback: `entity.getClass().getMethod("getNavigation")`. Also: `lookAt(entity, targetEntity)`, `stopNavigation(entity)`, `distanceTo(entity, x,y,z)→double`, `findEntityByUuid(ServerLevel, UUID)→Entity` |
| `NpcSummonSystem.java` | 🔴 HIGH | `/citynpcs summon wanderer\|worker <storeId>`. Uses `ServerLevel.sendCommand()` to execute Easy NPC creation commands. Generates name + personality via a background HTTP call to `/generate-persona` endpoint. Registers in NpcScheduleData + NpcPersonaData. For wanderers: picks random city region wander loop. |
| `CityRegionCommands.java` | 🔴 HIGH | Registers `/cityregion` command tree: `pos1`, `pos2` (saves player current pos), `define <name>`, `list`, `delete <name>`, `info <name>`, `describe <name> <text>`. Reads/writes `CityRegionData`. |
| `data/PizzaOrderData.java` | 🔴 HIGH | SavedData key `citynpcs_pizza_orders`. See schema below. |
| `PizzaDeliverySystem.java` | 🔴 HIGH | Called by NpcBehaviorSystem when delivery NPC arrives. Also called by `/pizzaorder confirm` to assign delivery NPC. Writes `city-ai-service/memory/pizza_{playerUuid}.json` for FastAPI. |

#### PizzaOrderData Schema
```
PizzaOrder fields:
  orderId (String UUID)
  playerUuid (String)
  storeId (String)
  itemId (String)          — e.g. "brewinandchewin:pizza"
  itemDisplayName (String) — e.g. "Margherita Pizza"
  quantity (int)
  pricePerItemCents (long)
  totalCents (long)
  status (enum): PENDING_CONFIRM, CONFIRMED, PREPARING, OUT_FOR_DELIVERY, DELIVERED, CANCELLED
  deliveryX, deliveryY, deliveryZ (int)
  deliveryDimension (String)
  deliveryNpcUuid (String, nullable)
  placedEpoch (long)
  confirmedEpoch (long)
  deliveredEpoch (long)

Per-player index:
  pendingConfirmOrderId (String) — awaiting /pizzaorder confirm
  deliveryAddressX, Y, Z, Dim   — saved delivery address

API:
  createOrder(...) → PizzaOrder
  confirmOrder(orderId) → void  — transitions PENDING_CONFIRM → CONFIRMED
  cancelOrder(orderId) → void
  updateStatus(orderId, PizzaOrderStatus) → void
  setDeliveryAddress(playerUuid, x, y, z, dim) → void
  getDeliveryAddress(playerUuid) → int[] or null
  getPendingConfirmOrder(playerUuid) → Optional<PizzaOrder>
  getOrdersForPlayer(playerUuid) → List<PizzaOrder>
  getActiveDeliveriesForStore(storeId) → List<PizzaOrder>
  writePlayerOrdersToJson(playerUuid, directory) → void
```

---

### citynpcs-1.21.1 Java — Modify Existing

| File | What to change |
|------|---------------|
| `network/ServerPacketHandler.java` | 🔴 CRITICAL. Replace ALL `indexOf` JSON parsing with `com.google.gson.JsonParser.parseString(responseBody).getAsJsonObject()`. Add `ConcurrentHashMap<UUID, Long> LAST_REQUEST` rate limiting (reject < 1500ms). Add context string cap (trim to 1800 chars max). Add role-based context injection: if `isManager(npcUuid)` → inject store's item pool + pending tasks + available AI actions (`assign_task`, `process_payroll`). Add `assign_task` action handler → calls `TaskData.createTask()` directly (no reflection, same mod). Add `process_payroll` action handler → `TaskData.processPayment()` + `SarosMoneyHelper.addFunds()`. Send player notification on task creation. |
| `data/TaskData.java` | Add to `ActiveTask`: `int deliveryX, deliveryY, deliveryZ; String deliveryDimension;` with NBT save/load. Add to `createTask()` overload that accepts coords. |
| `CityNPCsCommands.java` | Add subcommands: `setrole <npcUuid> <role> <storeId>`, `sethome <npcUuid>` (saves current NPC position via entity lookup), `setschedule <npcUuid> <startTick> <endTick>`, `setpersona <npcUuid> <trait>`, `setmood <npcUuid> <mood>`, `summon <type>`. Add top-level `/pizzaorder setaddress`, `/pizzaorder <storeId> <itemId> [qty]` (creates PENDING_CONFIRM with clickable confirm/cancel), `/pizzaorder confirm`, `/pizzaorder cancel`, `/pizzaorder status`. Add `/pizzaaccount` (sends clickable URL). |
| `CityNPCsConfig.java` | Add: `PIZZA_DELIVERY_DELAY_SECONDS` (default 180), `PIZZA_WEB_HOST` (default "localhost"), `PIZZA_WEB_PORT` (default 8000), `NPC_ARRIVAL_THRESHOLD` (default 2.5), `NPC_WANDER_DWELL_TICKS_MIN` (default 200), `NPC_WANDER_DWELL_TICKS_MAX` (default 1200), `NPC_NAV_SPEED_COMMUTE` (default 0.7), `NPC_NAV_SPEED_WORK` (default 0.5), `NPC_NAV_SPEED_DELIVERY` (default 0.8) |
| `CityNPCs.java` | Register: `NpcBehaviorSystem.class`, `CityRegionCommands.class`. Register `NpcScheduleData` and `CityRegionData` and `PizzaOrderData` and `NpcPersonaData` via server data storage (they load on demand). |

---

### cityshops-1.21.1 Java — New + Modify

| File | What to do |
|------|-----------|
| `StoreWaypointData.java` | NEW. SavedData key `cityshops_waypoints`. Per store: `List<Waypoint>`. Waypoint: `{ type: "oven"\|"register"\|"storage"\|"entrance"\|"idle_1"\|"idle_2"\|"idle_3"\|"counter", x, y, z, dimension }`. API: `addWaypoint(storeId, type, x, y, z, dim)`, `getWaypoints(storeId)→List`, `getWaypointsByType(storeId, type)→List`, `getWaypointsForRole(storeId, role)→List` (role→type mapping: chef=oven+storage, cashier=register+idle_1, manager=register+idle_1+idle_2, waiter=entrance+idle_1+idle_2, delivery=entrance) |
| `ShopAdminCommands.java` | Add: `/cityshops addwaypoint <storeId> <type> <x> <y> <z>`, `/cityshops removewaypoint <storeId> <type>`, `/cityshops listwaypoints <storeId>`, `/cityshops setwaypoint <storeId> <type>` (uses player current pos) |
| `CityShops.java` | Register `ShopAdminCommands` already done. Add registration of `StoreWaypointData` to be accessible. |

---

### city-ai-service/main.py — Modify

| What to add |
|-------------|
| `POST /generate-persona` endpoint — takes `{npc_type: str}`, returns `{name: str, traits: list[str], backstory: str, mood: str}` via GPT |
| `GET /api/pizza/orders/{player_uuid}` — reads `memory/pizza_{player_uuid}.json`, returns order list. Auth: `?token=<uuid>` (simple UUID check) |
| `GET /pizza-tracker` — serves HTML redirect to dashboard pizza page |
| Add to ChatRequest: `npc_role: str` is already there, add `npc_persona: Optional[str]` (injected persona string from Java) |
| Add to HOTEL_TOOLS list: `assign_task(item_id, quantity, reward_per_item_cents)` tool def, `process_payroll()` tool def |
| Tool selection: only provide employment tools to NPCs with role "manager". Only hotel tools to "receptionist" |
| NPC world memory: load `memory/npc_{npcUuid}_world.json`, append to enhanced_prompt |
| Update `summarize_background` to also update `npc_{npcUuid}_world.json` with events observed |

---

### city-ai-dashboard — All Pages (New Files)

| File | What it shows |
|------|--------------|
| `src/App.css` | CLEAR ALL CONTENT (template garbage) |
| `src/App.tsx` | React Router v6 `<BrowserRouter>`. Sidebar + main layout. Routes: `/`→Overview, `/shops`→CityShops, `/realestate`→RealEstate, `/employees`→Employees, `/npc-ai`→NpcAiTuning, `/pizza`→PizzaTracker |
| `src/components/Sidebar.tsx` | Left nav: logo + "City Roleplay Admin", nav items with icons (LayoutDashboard, Store, Home, Bot, Users, Pizza), active state, Settings at bottom |
| `src/pages/Overview.tsx` | 4 stat cards (Active NPCs, Properties, Sales, Pizza Orders). Recent AI convos panel. Properties awaiting rent. Active NPC schedules list. Server status indicator with live dot |
| `src/pages/CityShops.tsx` | Store list table with status, item count, last restock. Click store → show item pool + buy pool + waypoints |
| `src/pages/RealEstate.tsx` | Properties table: name, tenant, status badge, rent, debt. Hotel grouping. Debt summary card |
| `src/pages/Employees.tsx` | Active clock-ins table. Task assignments with progress bars (`handedIn/quantityRequired`). NPC schedule list (who's at work, commuting, etc.) |
| `src/pages/NpcAiTuning.tsx` | NPC roster table: UUID, role, store, mood, traits. Memory viewer (read memory JSON). Recent conversations with timestamps |
| `src/pages/PizzaTracker.tsx` | UUID input → calls `GET /api/pizza/orders/{uuid}` → shows: active order with tracker stages (pizza emoji progress bar), order history table with status badges. Polls every 15s. |

> [!IMPORTANT]
> PizzaTracker must make REAL API calls to `http://localhost:8000/api/pizza/orders/{uuid}`.
> Other pages use realistic mock data but structure with `useEffect(() => { fetch(...) }, [])` commented stubs ready for wiring.

---

## 🏗️ BUILD ORDER (for agents)

Do these in order to avoid blockers:

```
1. cityshops: StoreWaypointData.java → ShopAdminCommands.java additions
2. citynpcs: NpcPersonaData.java → PizzaOrderData.java → PizzaDeliverySystem.java
3. citynpcs: NpcNavigationHelper.java → NpcBehaviorSystem.java → NpcSummonSystem.java
4. citynpcs: CityRegionCommands.java
5. citynpcs: Modify TaskData.java → Modify ServerPacketHandler.java → Modify CityNPCsCommands.java → Modify CityNPCsConfig.java → Modify CityNPCs.java
6. city-ai-service: main.py additions
7. city-ai-dashboard: App.css → App.tsx → Sidebar → all pages
8. Build all mods: .\gradlew build in each mod dir
9. Update changelogs ✅ (see below)
```

---

## 📦 DATA FILES REFERENCE

```
World save data (NBT):
  citynpcs_conversations  → ConversationData (roles added)
  citynpcs_employment     → EmploymentData (unchanged)
  citynpcs_tasks          → TaskData (delivery coords to add)
  citynpcs_schedules      → NpcScheduleData (NEW)
  citynpcs_regions        → CityRegionData (NEW)
  citynpcs_personas       → NpcPersonaData (NEW - to build)
  citynpcs_pizza_orders   → PizzaOrderData (NEW - to build)
  cityshops_data          → ShopData (unchanged)
  cityshops_waypoints     → StoreWaypointData (NEW - to build)
  cityestates_data        → PropertyData (unchanged)

AI service memory files (JSON):
  memory/{npcUuid}_{playerUuid}.json  → per-player conversation summary
  memory/npc_{npcUuid}_world.json     → NPC world/event memory (NEW)
  memory/pizza_{playerUuid}.json      → pizza order history for tracker (NEW)
```

---

## 🔑 KEY DESIGN RULES (do not violate)

1. **Economy** — Always use `SarosMoneyHelper` (reflection). Never import Saro's Money directly. All amounts in cents (`long`).
2. **Inter-mod** — citynpcs never imports cityshops/cityestates at compile time. All cross-mod calls use `Class.forName()` + `ModList.get().isLoaded()` guard.
3. **CityRegion** — ZERO player restrictions. Only NPC pathfinding/wandering.
4. **JSON parsing** — Use `com.google.gson.JsonParser` (available via NeoForge transitive deps). Never use `indexOf` string slicing.
5. **Threading** — All `ServerLevel` modifications must be on the server thread. Use `level.getServer().execute(() -> {...})` when inside `CompletableFuture`.
6. **Navigation** — Cast entity to `PathfinderMob` first; reflection fallback if it fails. Speed: commute=0.7, work=0.5, delivery=0.8.
7. **NeoForge 1.21.1** — `StreamCodec` for network payloads. `LevelTickEvent.Post` for tick systems. `.build(null)` for `BlockEntityType`.
