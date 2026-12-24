# Notification Forwarder (Android)

Android app to listen for incoming notifications and forward them to a configurable webhook API.

## Features

- Notification capture using `NotificationListenerService`
- Webhook forwarding with configurable URL, HTTP method, auth mode, custom headers, query params, and payload template
- Compatible with Telegram Bot API, Discord webhooks, and any custom API
- Queue system with Room (durable local storage)
- Retry system with WorkManager (network constraints + backoff)
- Background support
- Auto queue scheduling after reboot (`BOOT_COMPLETED`)

## Perubahan untuk AppHub (fork)

- **Heartbeat:** bila URL webhook berakhiran `/notify`, aplikasi mengirim `POST …/heartbeat` tiap ~15 menit (batas WorkManager) berisi `battery` dan `listener` (apakah pembaca notifikasi terhubung). Memakai auth/header/query yang sama. Bila pembaca terputus, aplikasi meminta sistem menyambungkannya kembali.
- **Kunci notifikasi unik per kiriman:** `notificationKey` kini `key|postTime`. Sebelumnya aplikasi yang memakai ID notifikasi tetap membuat notifikasi berikutnya dianggap duplikat (indeks unik, `IGNORE`) dan tidak pernah terkirim.
- **Teks lengkap:** memakai `EXTRA_BIG_TEXT` bila ada (teks biasa sering terpotong).
- **HTTP 401/403/408/425/429 dicoba ulang** (sebelumnya 401/403 langsung dibuang permanen).
- **Pemulihan antrean:** item berstatus `SENDING` lebih dari 2 menit (proses dihentikan di tengah pengiriman) dikirim ulang.
- Template payload untuk AppHub: `{"event_id":"{notificationKey}","package":"{packageName}","title":"{title}","text":"{text}"}`

## Background Reliability Setup

1. Open app -> **Home**.
2. Tap **Open Access Settings** and enable Notification Access.
3. Tap **Open Battery Settings** and set app to no restriction if available.
4. On some OEM ROMs (MIUI/ColorOS/Funtouch), enable Auto Start for the app.

## Build

```bash
./gradlew assembleDebug
```

## Webhook Configuration

### Supported HTTP Methods
- `GET` — no request body, query params appended to URL
- `POST` — with JSON body
- `PUT` — with JSON body
- `PATCH` — with JSON body

### Authentication
- **None** — no auth header
- **Bearer** — adds `Authorization: Bearer <token>`
- **Custom** — define any headers manually

### Custom Query Params
Add per line as `key=value`:
```
chat_id=123456789
token=abc123
```

### Custom Payload Template
Use JSON with variable placeholders. Leave blank for default payload.

Available variables:
- `{deviceId}`
- `{packageName}`
- `{appName}`
- `{title}`
- `{text}`
- `{postedAt}`
- `{notificationKey}`

#### Example: Telegram Bot API
- URL: `https://api.telegram.org/bot<token>/sendMessage`
- Method: `POST`
- Payload template:
```json
{"chat_id":"123456789","text":"*{appName}*\n*{title}*\n{text}","parse_mode":"Markdown"}
```

#### Example: Discord Webhook
- URL: `https://discord.com/api/webhooks/.../...`
- Method: `POST`
- Payload template:
```json
{"content":"**{appName}**\n**{title}**\n{text}"}
```

#### Example: Custom GET API
- URL: `https://example.com/api/alert`
- Method: `GET`
- Query params:
```
device={deviceId}
msg={title}
```

## Local Webhook API (`webhook/`)

This repository includes a Node.js webhook receiver in `webhook/` for local testing.

### Setup

```bash
cd webhook
npm install
cp .env.example .env
```

### Run

```bash
npm run start
```

Default endpoint:

- `POST /webhook`

Health check:

- `GET /health`

Environment config (`webhook/.env`):

| Key | Description |
|-----|-------------|
| `HOST` | Server host |
| `PORT` | Server port |
| `WEBHOOK_PATH` | Webhook endpoint path |
| `WEBHOOK_BEARER_TOKEN` | Optional bearer token |
| `WEBHOOK_LOG_FILE` | Log file path |
| `JSON_LIMIT` | Max JSON body size |

## Screenshots

### Home & Webhook Page

<img src="screenshots/home.jpg" alt="Home" width="240" />
<img src="screenshots/webhook.jpg" alt="Webhook" width="240" />

### Filter & Queue Page

<img src="screenshots/filter.jpg" alt="Filter" width="240" />
<img src="screenshots/queue.jpg" alt="Queue" width="240" />

## License

This project is licensed under the MIT License.
See [LICENSE](LICENSE) for details.

### 1.2.1-apphub
- Judul/teks notifikasi dibaca dari banyak kolom (judul besar, teks panjang, baris, pesan, ticker) dan dari tampilan kustom (RemoteViews), karena notifikasi Merchant BCA tidak mengisi kolom standar.
- Jika tetap kosong, teks berisi `[diagnostik: tanpa teks] extras=...` agar penyebabnya terlihat di panel Hub.
