# CityShops Changelog

## [1.0.0] - Initial Release

### Added
- **Dynamic Storefronts:** Introduced `ShopDisplayBlock` and `ShopDisplayBlockEntity` to allow players to set up visible items for sale.
- **Daily Restock Economy:** A "Living Economy" system where items on store shelves randomly rotate from a predefined pool of items on a daily schedule.
- **Configurable Restock Ticks:** Server admins can set the exact daytime tick (`RESTOCK_TICK`) when stores update (e.g., Midnight, Noon) in `cityshops-server.toml`.
- **Saro's Money Integration:** Purchases instantly deduct cash using `SarosMoneyHelper.java` if `USE_SAROS_MONEY` is enabled in config.
- **Performant Block Entity Tracking:** Introduced `LOADED_DISPLAYS` memory structure in `DailyRestockSystem` to entirely eliminate severe server lag typically caused by iterating through all block entities during restocks.
- **Admin Commands:** 
  - `/cityshops create <id> <name>`
  - `/cityshops addpool <storeId> <item> <price>`
  - `/cityshops forcerestock <storeId>`

### Fixed
- Fixed `BlockEntityType.Builder` null-datafixer issues in NeoForge 1.21.1.
