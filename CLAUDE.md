# Claude Assistant Guidelines
*This file acts as a context provider when Claude is working in this repository.*

## Project Context
You are working on a **NeoForge 1.21.1** custom roleplay suite. The mods are structured modularly:
1. `citynpcs`: AI interactions & jobs.
2. `cityshops`: Dynamic storefronts.
3. `cityestates`: Real estate & rent.

There are also two external services:
1. `city-ai-service`: Python FastAPI wrapper for OpenAI.
2. `city-ai-dashboard`: React Admin UI.

## Rules
- When editing the Minecraft mods, strictly adhere to NeoForge 1.21.1 event and registry standards (e.g., `DeferredRegister`, `RegisterPayloadHandlersEvent`).
- When dealing with money, use `SarosMoneyHelper.java` via reflection. Never import Saro's Money directly.
- Read `Documentations/index.html` and `Documentations/HowItWorks.md` if you need to understand the admin command structure or lease flow.

## Development Workflow
1. **Building Mods:** To compile a mod, change to its directory and run Gradle: `cd citynpcs-1.21.1; .\gradlew build`. The compiled `.jar` is deposited in `build/libs/`.
2. **Web Services:** 
   - `city-ai-service` runs via `uvicorn main:app --reload`.
   - `city-ai-dashboard` builds via `npm run build`.
3. **Reflection Calls:** Be mindful of `Class.forName` usages in `citynpcs`. If you change method signatures in `cityestates`, you must update the reflection invokers in `citynpcs`!
