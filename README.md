# Nimons360

A mobile application for real-time location sharing and family member tracking. Nimons360 allows users to create or join family groups, view the location of other family members on a map, and manage family profiles — all within one integrated platform.

---

## Library Used

| Library | Version | Purpose |
|---|---|---|
| Jetpack Compose BOM | 2025.01.00 | Declarative UI framework |
| Compose Material3 | - | Material Design 3 UI components |
| AndroidX Navigation Compose | 2.8.9 | Screen-to-screen navigation |
| Room | 2.7.0 | Local database (pin & favorite location storage) |
| Retrofit | 2.9.0 | HTTP client for REST API |
| OkHttp | 4.12.0 | HTTP networking & WebSocket |
| Gson | 2.10.1 | JSON serialization/deserialization |
| OSMDroid | 6.1.20 | OpenStreetMap map rendering |
| Coil | 2.6.0 | Async image loading |
| AndroidX Security Crypto | 1.1.0-alpha06 | Encrypted storage for sensitive data (JWT token) |
| ViewModel (Lifecycle) | 2.8.7 | UI state management |
| Fragment KTX | 1.8.5 | Fragment management |

---

## App Screenshots

| Login | Home | Map | Families | Profile |
|---|---|---|---|---|
| ![Login](screenshot/login.png) | ![Home](screenshot/home.png) | ![Map](screenshot/map.png) | ![Family](screenshot/family.png) | ![Profile](screenshot/profile.png) |

> Screenshots are stored in the [`screenshot/`](screenshot/) folder.

---

## Work Division

| Name | NIM | Tasks |
|---|---|---|
| Muhammad Farrel Wibowo | 13523153 | Setup Awal Project Structure, Auth (Login/Logout), Home screen, Profile screen, Header & Bottom Navbar, Network Sensing, openapi.yml (Auth & Profile endpoints) |
| Jonathan Kenan Budianto | 13523139 | Families list screen, Create Family, Family Detail (join/leave/copy code), Pinned Family (Room DB), Bonus: Search Family, Bonus: Mark Favorite Location, openapi.ym(Families endpoints) |
| Mahesa Fadhillah Andre | 13523140 | Map screen (osmdroid), WebSocket client, Phone orientation sensor, User info popup, Offline timeout logic, Bonus: Livestreaming, openapi.yml (Map/WebSocket documentation) |

---

## Preparation and Development Hours

| NIM | Name | Preparation (hrs) | Development (hrs) | Total |
|---|---|---|---|---|
| 13523153 | Muhammad Farrel Wibowo | 5 | 12 | 17 |
| 13523139 | Jonathan Kenan Budianto | 4 | 12 | 16 |
| 13523140 | Mahesa Fadhillah Andre | 8 | 8 | 16 |
