# Séjoura — Android (Kotlin + Jetpack Compose)

Native Android application for **Séjoura**, the hospitality and residence management platform designed for hotels, furnished residences, and guesthouses across West and Central Africa.

## Features Ported
- **Multi-Role Authentication**: Manager login/signup (`Espace Gérant`), Staff 4-digit PIN portal (`Portail Staff PIN`), and quick role switching (`Admin`, `Réceptionniste`, `Ménagère`).
- **Real-Time Dashboard**: Live occupancy rate, daily revenue, arrivals/departures movements with interactive Client Drawer, overstay alerts, and incoming Guest Portal requests.
- **Bookings & Stay Lifecycle**: Search & status filters, double-booking conflict detection, dynamic pricing engine (seasons, weekends, Côte d'Ivoire public holidays, occupancy rate), check-in ID verification, partial/full payments (`Espèces`, `Wave`, `Orange Money`, `MTN MoMo`, `Pi-SPI`, `Virement`), stay extensions, and automatic check-out cleaning task creation.
- **Operations (Rooms, Smart Cleaning, Shifts & Residences)**: Room status board, smart housekeeping duration estimates & workload balance, cash register shift open/close with variance tracking, and multi-residence management.
- **Finance & Audit**: P&L summary, invoices, expenses CRUD, and chronological audit log.
- **Team, HR, Trouvetou & Settings**: Staff accounts & HR contracts, Trouvetou listings & Boost Express, subscription plan tiers (`Essentiel`, `Croissance`, `Entreprise`), multi-currency converter, FR/EN language support, dark/light theme, and Guest Stay Portal (`/stay`).

## Architecture
- **UI**: Jetpack Compose + Material 3 (`SejouraTheme` with Navy `#0C1C33` & Gold `#C2944E`)
- **State & Navigation**: `SejouraViewModel` (`StateFlow`) + type-safe Navigation Compose (`@Serializable` routes)
- **Persistence**: Room (`AppDatabase` with seeded West African hospitality dataset) + DataStore (`PreferencesStore`)
