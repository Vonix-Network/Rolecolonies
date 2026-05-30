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
- Read `Documentations/index.html` if you need to understand the admin command structure or lease flow.
