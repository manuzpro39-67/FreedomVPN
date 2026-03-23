# FreedomVPN - Android VPN Client

Native Android VPN client application built with Kotlin, targeting API 33+ (Android 13+).

## Features

- **VPN Service**: Captures all device traffic through local VPN interface (TUN)
- **Subscription Parser**: Fetches and parses server configs from subscription URL (supports ss://, vmess://, vless://, trojan://, wireguard://)
- **DPI Bypass**: Routes traffic through proxy servers, mimicking legitimate HTTPS traffic
- **Protocol Support**: Shadowsocks, WireGuard, Custom TLS (VLESS/VMess/Trojan) — switchable in settings
- **Traffic Monitoring**: Real-time download/upload speed, session traffic counter, daily/weekly/all-time statistics
- **Traffic Limits**: Set daily traffic limits with auto-disconnect or push notification
- **Split Tunneling**: Exclude specific apps from VPN connection
- **Session Timer**: HH:MM:SS timer for current VPN session
- **Statistics**: Charts and session history with traffic usage details
- **Room Database**: Persistent local storage for traffic records and session history
- **Foreground Service**: Stable background operation with notification
- **Dark Theme**: Modern dark UI with Material Design components

## Project Structure

```
app/src/main/java/com/freedom/vpn/
├── FreedomVpnApp.kt          # Application class (notification channels, database init)
├── MainActivity.kt           # Main activity with bottom navigation
├── data/
│   ├── db/                   # Room database, DAOs, entities
│   ├── model/                # Data models (ServerConfig, ConnectionState, etc.)
│   ├── prefs/                # SharedPreferences wrapper
│   └── repository/           # Repositories for traffic and subscription data
├── service/
│   ├── FreedomVpnService.kt  # VPN service with TUN interface and tunnel
│   └── TrafficMonitor.kt     # Real-time traffic speed monitoring
├── subscription/
│   └── SubscriptionParser.kt # Parses Base64-encoded subscription URLs
├── ui/
│   ├── home/                 # Main screen (connect button, status, speed)
│   ├── stats/                # Statistics screen (charts, session history)
│   ├── settings/             # Settings (server, protocol, limits, split tunneling)
│   ├── about/                # About screen with disclaimer
│   └── adapter/              # RecyclerView adapters
└── util/                     # Utility classes (TrafficFormatter, Extensions)
```

## Building

1. Open the project in Android Studio (Hedgehog or newer)
2. Sync Gradle files
3. Build > Build Bundle(s) / APK(s) > Build APK(s)

## Configuration

Default subscription URL is pre-configured. You can change it in Settings > Subscription.

## Permissions

- `INTERNET` — Network access
- `FOREGROUND_SERVICE` — Background VPN service
- `FOREGROUND_SERVICE_SPECIAL_USE` — VPN foreground service type
- `POST_NOTIFICATIONS` — Traffic limit notifications
- `QUERY_ALL_PACKAGES` — Split tunneling app list
- `ACCESS_NETWORK_STATE` — Network state monitoring
- `BIND_VPN_SERVICE` — VPN service binding

## Disclaimer

All data is encrypted locally, logs are not transmitted to third parties.
Servers are used exclusively for optimizing data transfer speed.
This application is designed for accelerating file downloads (photos/videos)
and does not violate legislation, as it uses officially permitted encryption
methods for bypassing network technical restrictions (whitelists).
