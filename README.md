# SteamTracker

A full-stack application that pulls your Steam library, enriches each game with store metadata, time-to-beat data (via HLTB and IGDB), and presents everything in a clean dashboard with playtime tracking.

```
steamtracker/
├── backend/    # Spring Boot + MongoDB
└── frontend/   # React + Vite + Tailwind CSS
```

---

## Features

- **Library Sync** — pulls all owned games from the Steam API into MongoDB
- **Playtime Sync** — lightweight update of playtime fields only, without touching metadata
- **Store Enrichment** — fetches cover images, descriptions, genres, developers, Metacritic scores from the Steam Store
- **HLTB Integration** — maps games to HowLongToBeat entries via the codepotatoes proxy API
- **IGDB Enrichment** — fallback time-to-beat data for games not found on HLTB
- **Manual TTB Override** — edit Main Story / Main + Extras / Completionist hours per game directly in the UI, with source tracking (`HLTB`, `IGDB`, `MANUAL`)
- **Game Detail View** — per-game page with playtime bar charts, TTB breakdown, synopsis, and store link
- **24h Caffeine Cache** — Steam and store API responses are cached to avoid redundant calls on re-sync

---

## Prerequisites

| Tool | Version |
|---|---|
| Java | 17+ |
| Maven | 3.8+ |
| Node.js | 18+ |
| npm | 9+ |
| MongoDB | 6+ (running locally) |
| Steam API Key | [Get one here](https://steamcommunity.com/dev/apikey) |

---

## Getting Started

### 1. Clone the repository

```bash
git clone https://github.com/your-username/steamtracker.git
cd steamtracker
```

---

### 2. MongoDB

Make sure MongoDB is running locally on the default port:

```bash
# Windows (if installed as a service)
net start MongoDB

# macOS / Linux
mongod --dbpath /your/data/path
```

The application will automatically create a database called `steam_tracker` on first run. No manual setup required.

---

### 3. Backend

#### 3a. Configure application.properties

```bash
cp backend/src/main/resources/application.properties.example \
backend/src/main/resources/application.properties
```

Open `backend/src/main/resources/application.properties` and fill in all credentials:

```properties
spring.application.name=backend
spring.data.mongodb.uri=mongodb://localhost:27017/steam_tracker

# Steam
steam.api.key=YOUR_STEAM_API_KEY_HERE

# Cache
spring.cache.type=caffeine
spring.cache.cache-names=ownedGames,appDetails,hltbData
spring.cache.caffeine.spec=maximumSize=500,expireAfterWrite=24h

# IGDB (Twitch)
igdb.client-id=YOUR_TWITCH_CLIENT_ID_HERE
igdb.client-secret=YOUR_TWITCH_CLIENT_SECRET_HERE
```

---

#### Getting your Steam API key

1. Go to [steamcommunity.com/dev/apikey](https://steamcommunity.com/dev/apikey)
2. Log in and enter any domain name (e.g. `localhost`)
3. Copy the generated key into `steam.api.key`

> Your Steam profile and game library must be set to **Public** for the API to return data.

---

#### Getting your IGDB credentials (Twitch)

IGDB is owned by Twitch and requires a Twitch Developer app to access.

1. Go to [dev.twitch.tv/console](https://dev.twitch.tv/console) and log in (create a free Twitch account if needed)
2. Click **Register Your Application**
3. Fill in the form:
    - **Name** — anything, e.g. `SteamTracker`
    - **OAuth Redirect URL** — `http://localhost`
    - **Category** — `Application Integration`
4. Click **Create**, then open the app and click **New Secret**
5. Copy the **Client ID** into `igdb.client-id`
6. Copy the **Client Secret** into `igdb.client-secret`

The application exchanges these credentials for a bearer token automatically at startup using Twitch's OAuth endpoint — you don't need to handle token refresh manually.

#### 3b. Build and run

```bash
cd backend
mvn spring-boot:run
```

The API will start at `http://localhost:8080`.

To build a standalone JAR instead:

```bash
mvn clean package
java -jar target/backend-0.0.1-SNAPSHOT.jar
```

---

### 4. Frontend

```bash
cd frontend
npm install
npm run dev
```

The app will start at `http://localhost:5173`.

> The frontend expects the backend at `http://localhost:8080`. If you change the backend port, update `src/api.js` accordingly.

---

## Using the Application

### Finding your Steam ID

You need your **64-bit SteamID** (e.g. `76561198xxxxxxxxx`), not your vanity username.

Look it up at [steamid.io](https://steamid.io) — paste your profile URL and copy the **SteamID64** value.

---

### Step-by-step workflow

#### 1. Open the app
Navigate to `http://localhost:5173`. Enter your Steam ID and click **Explore**.

#### 2. Full Sync
Click **Full Sync** on the library page. This will:
- Fetch all owned games from Steam
- Pull store metadata (cover image, description, genres, Metacritic) from the Steam Store
- Attempt to match each game with HLTB data via the codepotatoes API
- Save everything to MongoDB

> For large libraries (300+ games) this may take a few minutes due to Steam Store rate limits.

#### 3. Enrich time-to-beat data
- Click **HLTB** to re-run the HLTB API pass for all games
- Click **IGDB** to fill in time-to-beat data for games HLTB couldn't match

#### 4. Sync Playtime only
Click **Sync Playtime** to update playtime hours for all existing games without re-fetching store or TTB data. Use this for regular playtime updates after the initial full sync.

> If you've purchased new games since the last full sync, **Sync Playtime** will not add them. Run **Full Sync** to pick up new games.

#### 5. Browse your library
- Search by name using the search bar
- Sort by most played, alphabetical, or HLTB hours
- Click any game card to open the detail view

#### 6. Game detail page
Each game's detail page shows:
- Cover image and store metadata
- Your playtime vs recent 2-week playtime
- Time-to-beat breakdown (Main Story / Main + Extras / Completionist) with visual bars
- The data source (`HLTB`, `IGDB`, or `MANUAL`)
- Full game description

#### 7. Manual TTB override
On any game's detail page, click **Edit** in the Time to Beat section to manually enter hours and set the source. Useful when automated sources have missing or inaccurate data.

---

## API Reference

All endpoints are prefixed with `/api/steam`.

| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/{steamId}/sync` | Full sync — Steam + store metadata + HLTB |
| `POST` | `/{steamId}/sync/playtime` | Playtime-only update for existing games |
| `GET` | `/{steamId}/summary` | Account stats (total games, hours, most played) |
| `GET` | `/{steamId}/games` | All games as DTO list |
| `GET` | `/{steamId}/games/{appId}` | Single game DTO |
| `GET` | `/{steamId}/games/{appId}/description` | Full HTML description (fetched separately) |
| `POST` | `/{steamId}/hltb/refresh` | Re-run HLTB API for all games |
| `POST` | `/{steamId}/igdb` | IGDB enrichment for games missing TTB data |
| `PATCH` | `/{steamId}/games/{appId}/timetobeat` | Manually update TTB fields + source |
| `DELETE` | `/{steamId}/data` | Remove all game data for an account |

### Manual TTB update — request body

```json
{
  "hltbMainStory": 12.5,
  "hltbMainWithExtras": 18.0,
  "hltbCompletionist": 30.0,
  "timeToBeatSource": "MANUAL"
}
```

`timeToBeatSource` accepts: `HLTB`, `IGDB`, `MANUAL`.  
All time fields are optional — only provided fields are updated.

---

## Data Model

Each game stored in MongoDB contains:

| Field | Description |
|---|---|
| `steamId` | Owner's 64-bit Steam ID |
| `appId` | Steam app identifier |
| `name` | Game title |
| `playtimeForever` | Total playtime in minutes (raw from Steam) |
| `playtimeHours` | Total playtime in hours (derived) |
| `playtimeTwoWeeks` | Playtime in last 2 weeks, in minutes |
| `headerImageUrl` | Steam CDN cover image |
| `shortDescription` | Brief synopsis |
| `detailedDescription` | Full HTML description |
| `genres` | List of genres |
| `developers` / `publishers` | Studio names |
| `releaseDate` | Release date string |
| `metacriticScore` | Metacritic score if available |
| `hltbMainStory` | Main story hours |
| `hltbMainWithExtras` | Main + extras hours |
| `hltbCompletionist` | 100% completionist hours |
| `timeToBeatSource` | Source of TTB data: `HLTB`, `IGDB`, `MANUAL`, `UNKNOWN` |
| `lastSyncedAt` | Timestamp of last sync |

---

## Common Issues

**Steam API returns empty game list**  
Your Steam profile or game library visibility must be set to **Public**. Check at `steamcommunity.com/id/yourname/edit/settings`.

**Store enrichment is slow**  
The Steam Store `/appdetails` endpoint rate-limits to roughly 200 requests per 5 minutes. The 24h Caffeine cache prevents redundant calls on subsequent syncs.

**HLTB returns no data for some games**  
Not all games are tracked on HowLongToBeat — niche, multiplayer-only, or very new games often have no entry. Use the IGDB enrichment or manual override for these.

**MongoDB connection refused**  
Ensure MongoDB is running on `localhost:27017` before starting the backend. The URI can be changed in `application.properties`.

**Frontend can't reach the backend**  
Check that the backend is running on port 8080 and that `CrossOrigin` in `GameController.java` includes `http://localhost:5173`.

---

## Tech Stack

**Backend**
- Java 17, Spring Boot 3.2
- Spring Data MongoDB
- Spring Cache + Caffeine
- Jackson (with JavaTimeModule for `Instant` serialization)

**Frontend**
- React 18, Vite
- Tailwind CSS 3
- React Router v6
- Axios
- Lucide React (icons)

**Database**
- MongoDB 6 (local)

**External APIs**
- Steam Web API — owned games, playtime
- Steam Store API — metadata, descriptions, images
- HowLongToBeat (via [hltbapi.codepotatoes.de](https://hltbapi.codepotatoes.de)) — time to beat
- IGDB (via Twitch auth) — fallback time to beat