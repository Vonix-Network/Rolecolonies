# Changelog

All notable changes to this project will be documented in this file.

## [Unreleased]
### Added
- **Monolithic Next.js Web App**: Consolidated the Python FastAPI (`city-ai-service`) and React dashboard (`city-ai-dashboard`) into a unified Next.js 15+ application (`cityroleplay-web`).
- **Dashboard Authentication**: 
  - Implemented a secure, cookie-based authentication system mapping Minecraft UUIDs to Next.js sessions.
  - Added the `/roleplaylogin` command in `citynpcs` to generate temporary one-time PINs for dashboard access.
  - Added Next.js middleware routing to protect all player-facing routes (`/`, `/bank`, `/pizza`).
  - Added top navigation bar with User Display Name and Logout functionality.
- **Dynamic API Moding**: 
  - Introduced `STANDALONE` and `AIO` configuration modes for `citynpcs` to support legacy architectures and the new monolithic web app.
  - Updated Minecraft networking commands and chat requests to dynamically route to the correct endpoints based on API mode.
- **New Player Dashboard Views**: Integrated Saros Bank accounts and the Pizza Delivery Tracker into a unified layout for citizens at `/`.
- **Admin Dashboard Layout**: Segmented admin tools (Real Estate, AI Tuning, Shops) under `/admin` routes with a dedicated sidebar interface.

### Changed
- Reorganized project structure: Moved all NeoForge mods (`citynpcs`, `cityshops`, `cityestates`) into the `Mods/` directory.
- Reorganized web services into the `Webservices/` directory.
- Updated Next.js routing convention from `middleware.ts` to `proxy.ts` to satisfy Turbopack deprecation requirements.
- Changed Next.js `layout.tsx` to Server Components where applicable for direct cookie parsing.

### Fixed
- Fixed compilation error in `CityRegionCommands.java` involving trailing semicolons in lambda blocks.
- Fixed severe integration bugs in `citynpcs` caused by incomplete refactors of `NpcScheduleData`:
  - Migrated `waypointIndex` to `currentWaypointIndex`.
  - Migrated `AT_WORK_IDLE` to `AT_WORK_DWELLING`.
  - Updated `setSchedule` usages to the new discrete assignment methods (`setWork`, `setHome`, `setShift`).
  - Added missing dimension arguments to `assignDelivery` and `setHome`.
  - Fixed duplicate variable definitions in `ServerPacketHandler`.
