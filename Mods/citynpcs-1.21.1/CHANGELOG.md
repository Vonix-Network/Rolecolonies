# CityNPCs Changelog

## [1.0.0] - Initial Release

### Added
- **AI Integration via FastAPI:** Connected to an external Python microservice (`city-ai-service`) for fully dynamic, LLM-powered NPC conversations.
- **Smart Chat GUI:** A beautiful right-click UI for chatting with NPCs, featuring a live typing indicator (`...`) while waiting for server responses.
- **Task System:** Players can be handed tasks by NPCs. Handing an item to the NPC completes the task automatically via server payloads.
- **Reflection Inter-Mod Communication:** Added runtime reflection hooks into `cityestates` and Saro's Money Mod without compile-time dependencies, ensuring high modularity.
- **Hotel AI Receptionists:** NPCs can now act as Hotel Receptionists. You can link them to a hotel using `/citynpcs sethotel <npcUuid> <hotelId>`. They will natively process check-ins, check-outs, and rent payments.
- **Employment System:** Added `/citynpcs clockin <storeId>` command for jobs.
- **Short-Term Memory System:** Conversations are persisted in an internal buffer for context handling.

### Fixed
- Addressed NeoForge 1.21.1 `EventBusSubscriber` deprecation warnings.
- Fixed `DirectionalPayloadHandler` generics implementation by replacing it with strict `playToServer` and `playToClient` logic.
- Removed deprecated `.tick()` calls on UI components (`EditBox`) for standard 1.21.1 compatibility.
