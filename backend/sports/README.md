# Sports backend

A small Cloudflare Worker. The app asks it when its main sources fail (`SportsBackend.kt`), and first for the leagues only it has (`SportsOwnFeeds.kt`). Every hour it saves the main public files that changed (each league's once a day), and it answers from that copy when a file's own address doesn't.

| The app wants | First | Then | Last: this backend |
|---|---|---|---|
| Scores | Nuvio One's shared copy, or ESPN | the other of the two | `/v1/espn/<league>.json`, from ESPN (yesterday to tomorrow) |
| Other leagues' games | Nuvio One | | `/v1/sportsdb/index.json`, `/v1/sportsdb/<id>.json` |
| Team colours, live rugby | Nuvio One | | `/v1/colors.json`, `/v1/rugby-live.json` |
| Wrestling and boxing | NuvioPlusIPTV | Nuvio One | `/v1/wrestling.json`, the best of both |

**Swedish Hockey League** (`/v1/shl.json`, `src/shl.js`): the season from shl.se, which isn't an official service and may change. It asks the site every 2 minutes while a game is on and every 30 otherwise, and answers from the saved copy when the site fails. Another league from one site can work the same way: a file here, and a line with `ours/<name>` in `SportsCatalog.kt`.

`/health` says how old the saved copies are. Players and single games' details have no spare.

- **Test:** `npm test`
- **Deploy:** `npm run deploy` (sign in once with `npx wrangler@4 login`)
- **Leagues added to the app:** `python tools/leagues.py`, then deploy
- **Free plan:** 100,000 requests and 1,000 saves a day for the **whole Cloudflare account**, so this one saves under 200 times a day, and up to 200 more on days with Swedish hockey, and the app limits how often it asks. Past the limit the app carries on with what it has saved.

## TheSportsDB (off)

The code is in `src/sportsdb.js`: channels by country, wrestling, team search and tables. To use it, set `TSDB_ON` to `"true"` in `wrangler.jsonc`, run `npx wrangler@4 secret put TSDB_KEY` with a paid key, and deploy. Wrestling then uses it straight away. The app doesn't ask for the rest yet: add `sportsdb/tv.json` to `SportsBackend.kt`, and point `SportsTsdbApi.kt` at `/v1/tsdb/`.
