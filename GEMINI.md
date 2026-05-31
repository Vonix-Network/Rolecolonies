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
- **Docs:** Read `Documentations/index.html` and `Documentations/HowItWorks.md` to understand system flows.
- **Web:** The dashboard is React + Vite + Tailwind CSS. Keep the UI aesthetic and premium.

## Development Workflow
- **Compilation:** Each mod directory is independent. Build them separately by navigating to their folder and running `.\gradlew build`. The output artifacts are generated in the `build/libs` folder.
- **Testing:** The Python backend requires `uvicorn` and FastAPI. The React dashboard requires `npm install` and `npm run dev`.
- **Dependencies & Inter-mod Comm:** `citynpcs` acts as the master AI layer, passing tool-calls down to `cityestates` using Java Reflection. Changes to method signatures in `cityestates` require manual updates in the `citynpcs` reflection classes to prevent `NoSuchMethodException`s.
