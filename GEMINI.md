# Gemini Assistant Guidelines
*This file acts as a context provider when Gemini is working in this repository.*

## Project Context
This is a **NeoForge 1.21.1** custom roleplay ecosystem:
1. `citynpcs`: AI interactions & jobs.
2. `cityshops`: Dynamic storefronts.
3. `cityestates`: Real estate & rent.

There are also two external services:
1. `city-ai-service`: Python FastAPI wrapper for OpenAI.
2. `city-ai-dashboard`: React Admin UI.

## Rules
- **Java/NeoForge:** strictly adhere to NeoForge 1.21.1 event and registry standards. Remember that network payloads use `StreamCodec` and `CustomPacketPayload`.
- **Economy:** use `SarosMoneyHelper.java` via reflection. Never import Saro's Money directly.
- **Docs:** Read `Documentations/index.html` to understand system flows.
- **Web:** The dashboard is React + Vite + Tailwind CSS. Keep the UI aesthetic and premium.
