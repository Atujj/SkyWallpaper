# SkyWallpaper

A macOS live wallpaper that turns your desktop into an interactive aircraft-tracking map. SkyWallpaper uses a Spring Boot backend to retrieve aircraft state data from the OpenSky Network API, serves an interactive Leaflet map, and displays that map as a desktop-level window through a native Swift application.

![SkyWallpaper Desktop Preview](screenshots/wallpaper-preview.png)

> **Project Status:** Personal project / Active Development. API availability and aircraft coverage depend on the upstream data provider, its access limits, and the selected map area.

## Features

- Interactive map displaying aircraft positions.
- Select a geographic area to track aircraft within a chosen radius.
- Live aircraft updates delivered through WebSocket communication.
- Aircraft details and hover interactions on the map.
- Native macOS wallpaper application.
- Menu-bar controls to temporarily enable map interaction.

## Tech Stack

| Component | Technologies |
|---|---|
| Backend | Java 21, Spring Boot, Spring Web, Spring WebSocket |
| Map | JavaScript, Leaflet, OpenStreetMap |
| macOS Wallpaper | Swift, Swift Package Manager, AppKit, WebKit |
| Aircraft Data | OpenSky Network REST API |

## Architecture

```text
OpenSky Network API
        |
        v
Spring Boot Backend (Port 8080)
    |
    ├── AircraftService
    ├── AircraftCacheService
    └── AircraftWebSocketService
        |
        ├── HTTP REST: /api/aircraft
        |
        └── WebSocket/STOMP: /ws
                 |
                 ├── /topic/aircraft
                 └── /app/aircraft
        |
        v
Leaflet Interactive Map
        |
        v
Native macOS Wallpaper
(Swift + WKWebView)
```

The backend serves the active web interface from `backend/src/main/resources/static/`.

The top-level `frontend/` directory is also retained as a separate frontend snapshot. The macOS application currently loads the backend-served page at `http://localhost:8080/`.

## Requirements

- macOS 13 or later.
- Java 21 or later.
- Swift 6.2 toolchain / Xcode Command Line Tools.
- Internet connection for aircraft data and map tiles.

## Getting Started

### 1. Clone the Repository

```bash
git clone https://github.com/Atujj/SkyWallpaper.git
cd SkyWallpaper
```

### 2. Run the Backend

```bash
cd backend
./mvnw spring-boot:run
```

Once the backend starts, open:

[http://localhost:8080](http://localhost:8080)

The backend also exposes an aircraft REST endpoint:

```http
GET /api/aircraft?lat=<latitude>&lon=<longitude>&radius=50
```

### 3. Run the macOS Wallpaper

Keep the Spring Boot backend running.

Open another Terminal window and execute:

```bash
cd macos-wallpaper
swift run
```

The native application loads `http://localhost:8080/` inside a WebKit view.

Its menu-bar aircraft icon provides options to:

- Enable map interaction.
- Return to wallpaper mode.
- Quit the application.

## WebSocket Communication

The application uses Spring WebSocket with STOMP messaging.

| Purpose | Destination |
|---|---|
| WebSocket endpoint | `/ws` |
| Send selected area | `/app/aircraft` |
| Receive aircraft updates | `/topic/aircraft` |

## Optional Java Desktop Launcher

The `desktop/` directory contains an additional Java/JCEF desktop launcher. It is separate from the native Swift wallpaper application.

Its JCEF runtime is not committed to the repository and requires the appropriate Maven dependency and runtime setup.

## Data Source and Usage Notes

Aircraft state data is retrieved from the OpenSky Network API.

- API availability and aircraft coverage depend on the provider.
- Request frequency is subject to API rate limits.
- The application uses an in-memory cache to reduce repeated requests.
- Frequent refreshes or repeated area changes may result in HTTP 429 (Too Many Requests) responses.

If rate limits are reached, allow the provider's limit window to reset before testing again.

Map tiles are provided by OpenStreetMap. Please follow the [OpenStreetMap Tile Usage Policy](https://operations.osmfoundation.org/policies/tiles/) and maintain the required attribution.

This project is not affiliated with or endorsed by OpenSky Network or OpenStreetMap.

## Repository Structure

```text
SkyWallpaper/
├── backend/             # Spring Boot backend and served map
├── frontend/            # Separate frontend snapshot
├── desktop/             # Optional Java/JCEF launcher
├── macos-wallpaper/     # Native Swift macOS application
├── ss/                  # Project screenshots
│   └── wallpaper-preview.png
├── .gitignore
└── README.md
```

## Future Improvements

- Improve aircraft data caching and request management.
- Optimize aircraft updates and WebSocket broadcasting.
- Improve map interactions and aircraft information display.
- Enhance macOS wallpaper performance and user experience.

## Contributing

Suggestions, issues, and contributions are welcome.

Before submitting changes, please avoid committing API credentials, personal configuration files, generated build output, or downloaded runtime binaries.

---

**Built as a personal project to explore real-time data, backend development, interactive maps, and native macOS application development.**
