# CityEstates Changelog

## [1.0.0] - Initial Release

### Added
- **Zoning and Boundaries:** Advanced property creation. Server admins can use a Zoning Tool to claim specific regions (even complex non-square polygons) as a rental property.
- **Automated Protections:** Built-in safeguards that prevent non-tenants from breaking blocks, placing blocks, or opening chests in properties they do not lease.
- **Lease Agreement Signatures:** Rent signs (`RentSignBlock`) can be linked to properties. Clicking them presents a highly-polished GUI to sign your life away.
- **Debt and 0.5% Interest System:** Players who fail to checkout of hotel properties or pay rent fall into debt.
  - A scheduled `RentCollectionSystem` sweeps properties.
  - Adds 0.5% daily interest dynamically calculated on the `playerDebtCents` value.
- **Hotel Ecosystem:** Properties can be specifically tagged as hotels using `/cityestates sethotel <propertyId> <hotelId>`. This allows `CityNPCs` to identify hotel rooms and distribute them to players during conversations.
- **Admin Commands:** 
  - `/cityestates setup <id>`, `/cityestates addregion`, `/cityestates finishsetup`
  - `/cityestates linksign <id>`
  - `/cityestates sethotel <id> <hotelId>`

### Fixed
- Fixed block entity builder arguments for 1.21.1 compliance.
- Removed deprecated `Bus` parameter from `EventBusSubscriber`.
