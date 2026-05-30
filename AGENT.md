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
Full system documentation can be found in `Documentations/index.html`.

## Code Guidelines
- Minecraft mods use Java 21 and the NeoForge 1.21.1 mapping standards.
- Never write hard dependencies on Saro's Money; always use the `SarosMoneyHelper` reflection class.
- The React dashboard uses Tailwind CSS for styling and `lucide-react` for icons. Do not use component libraries like Material UI unless requested.
