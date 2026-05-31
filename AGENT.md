# Project Overview: City Roleplay

This workspace contains a comprehensive custom Minecraft Roleplay server mod suite built for **NeoForge 1.21.1**.

## Mod Architecture
- **citynpcs**: Handles AI-driven NPC chat (via Easy NPCs) and an employment clock-in/task system. Connects via HTTP to the Python AI relay.
- **cityshops**: Handles "Animal Crossing" style daily shop rotations and physical display blocks for buying items.
- **cityestates**: Handles real estate, lease signing interfaces, and an automated rent collection/eviction system.
- **Saro's Money**: The core economy mod used. All transactions use reflection to avoid hard dependencies.

## Web Services Architecture
- **city-ai-service**: A Python FastAPI backend that receives chat packets from `citynpcs`, formats them with conversation history, and queries OpenAI (GPT-4o-mini) to return dynamic NPC responses.
- **city-ai-dashboard**: A React + Vite frontend using Tailwind CSS for server admins to monitor properties, shop inventories, and NPC conversation logs.

## Documentation
Full system documentation can be found in `Documentations/index.html` and `Documentations/HowItWorks.md`.

## Code Guidelines
- Minecraft mods use Java 21 and the NeoForge 1.21.1 mapping standards.
- Never write hard dependencies on Saro's Money; always use the `SarosMoneyHelper` reflection class.
- The React dashboard uses Tailwind CSS for styling and `lucide-react` for icons. Do not use component libraries like Material UI unless requested.

## Development Workflow
When developing or debugging within this codebase:
1. **Building the Mods:** Each mod is a standalone NeoForge project. To build them, change directory into the specific mod folder and run the gradle build:
   `cd citynpcs-1.21.1; .\gradlew build`
   The output `.jar` will be in `build/libs/`.
2. **Inter-Mod Communication:** The mods use Reflection to communicate with each other and with external mods like Saro's Money to prevent hard-crashes. E.g., `citynpcs` uses `Class.forName("network.vonix.cityestates...")` to trigger hotel checkout logic.
3. **Running the Web Services:**
   - **city-ai-service:** Ensure you are in a python virtual environment, install requirements, and run `uvicorn main:app --reload`.
   - **city-ai-dashboard:** Use `npm run dev` to test locally or `npm run build` to package.
4. **Releasing:** Use the GitHub CLI to create releases and attach `.zip` or `.jar` files when publishing changes.
