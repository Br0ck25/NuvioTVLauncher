# Nuvio Launcher Privacy Policy

Last updated: January 1, 2027

Nuvio Launcher is a home screen and media player for content from sources you provide. It does not host, store or distribute media, and it ships with no channels, playlists or content sources.

**In short:** there are no ads, no tracking and no usage statistics, and we don't sell personal data. What you set up stays on your devices, apart from what this page lists. Most of it happens only when you turn a feature on.

Nuvio Launcher is an independent app. It uses services run by others, each with a privacy policy of its own. Any service the app contacts sees your internet address, as with any website.

## Your Nuvio account

You sign in with a Nuvio account, on Nuvio's own sign-in page. The launcher never sees your Nuvio password. It receives your account's ID and email address.

Nuvio's servers keep what belongs to your account, as with the official Nuvio app: your profiles, add-ons, library, watch history and progress, and settings. See [Nuvio's privacy policy](https://nuvio.tv/privacy-policy).

## Setup Sync (optional)

If you turn on Setup Sync, the app keeps a copy of your setup on our own server, so your devices stay the same: playlists and guides, favorites, groups, sports and calendar choices, look and layout, Discover ratings and saved questions, Music's playlists and liked songs, and settings. Your logins are part of it too: IPTV, media servers such as Plex and Jellyfin, Spotify, network folders, Usenet and VPN. You choose what is synced, and can leave the logins out.

**It is locked on your device before it is sent.** Our server never gets the key, so neither we nor the company that runs the server for us (Cloudflare) can open your setup.

The key is kept on your devices and in your own Nuvio account, so that signing in on a new device is enough to get your setup back. Whoever can sign in to your Nuvio account can therefore open your setup, so use a good password there. Nuvio has the key but not your setup; we have your locked setup but not the key.

What our server keeps:

- your setup and the list of your devices, both locked, with their size and version
- your Nuvio account's ID, scrambled so that the database alone doesn't show whose it is
- a public key for each device, and the last day it synced
- check values that show a device has the right key, but don't open anything

It does not keep your email address, your Nuvio login, or the names of your devices or profiles. When a device joins, the app shows the server your current Nuvio login once, so it can check the account is yours. The login isn't stored. Your internet address is counted for a short time to stop floods of requests, and isn't stored with your setup.

You can turn Setup Sync off, remove a device, or delete the saved copy at any time in Settings → Account & Profiles → Sync to Your Other Devices. Deleting takes it off the server at once. Cloudflare can bring back an earlier state of the database for up to 30 days, so it is gone for good after that. A device you remove can't open the saved copy any more, but it keeps the setup it already has.

If you use your own Nuvio server, Setup Sync uses your Google Drive instead: the setup is stored there, protected by your Google account, and the app adds no lock of its own.

## Google Drive (optional)

If you connect Google Drive, the app asks Google to show which account is connected, and for access to the files it creates itself. It cannot see your other Drive files. It uses this to back up and restore your setup, and for Music uploads, which go to a folder the app creates.

Sign-in tokens are kept on your device. The files go to your own Google Drive and nowhere else: we don't receive, store or see your Google data. It is not shared with, sold to or transferred to anyone, and is not used for advertising. You can disconnect Google Drive in the app at any time, and take away its access at [myaccount.google.com/permissions](https://myaccount.google.com/permissions). Files already in your Drive stay there until you delete them.

Nuvio Launcher's use of information received from Google APIs adheres to the [Google API Services User Data Policy](https://developers.google.com/terms/api-services-user-data-policy), including the Limited Use requirements.

## YouTube and Music

nuTube and Music talk to YouTube directly. If you sign in, YouTube gets what you watch, like, search for and follow there, as in its own app. Translating captions sends their text to Google Translate, or to MyMemory if that fails.

- **SponsorBlock and DeArrow** are asked about the videos you see, to skip sponsors and show better titles.
- **Lyrics** are looked up by song and artist at LRCLIB and similar services.
- **Spotify, Last.fm and ListenBrainz** get what you play or like only if you connect them.
- **Radio** stations come from Radio Browser.

## Tracking services (optional)

If you connect Trakt, Simkl, MDBList or WeTrakr, the app sends them what you watch and the changes you make to your lists, and reads your lists from them. Disconnecting stops this. Nuvio Launcher uses Trakt but is not endorsed or certified by Trakt.

## Your own sources

Playlists, guides, add-ons, debrid services, Usenet, media servers, network folders and VPNs are contacted with the details you enter, and see what you play from them. We don't get any of it.

## Discover's questions (optional)

Asking Discover a question works only with your own key for an AI service (ChatGPT, Claude, Gemini, Groq or OpenRouter). That service then gets your question, titles you liked or didn't, titles it can pick from, genres you leave out, and what you wrote about your taste. It doesn't get your name, account or logins. The key stays on your device.

## Voice

When you use the microphone button, your TV's or phone's own speech service turns what you say into text, which for most is Google's. The app gets only the words and doesn't keep the sound.

## Weather

To show the weather, the app finds your rough location once from your internet address (ipapi.co, or ipwho.is if that fails), keeps it on your device, and asks Open-Meteo for the weather there. You can type a city instead: search for Weather Location in Settings.

## Titles, pictures, skip times and scores

To fill its pages, the app asks public services about the titles, teams and channels you look at. They get the title or team, not who you are. Among them are TMDB, TVmaze, JustWatch, IntroDB, AniSkip, ESPN, TheSportsDB, and our own sports server and that of Nuvio + IPTV. Updates come from GitHub.

## Things you can turn on that send something

- **Share Found Openings** (off unless you turn it on) sends the times and sound fingerprint of a show's opening to a public database, with the episode, and the file's size, length and scrambled name.
- **Seekr seek pictures**, with your own key: Seekr (seekr.tv) gets the key, the title, its season and episode, its length and how far in you are. The key stays on your device.
- **Playback Webhooks** send titles and playback times to the address you enter, such as Home Assistant.
- **Watch Party** goes through Nuvio's servers. Everyone in the party sees your profile's name and picture, what is playing, and the chat.
- **Listening Party, phone remote and setup from your phone** work over your own network, between your devices.

## Access the app asks for

- **Accessibility:** to open Nuvio when you press Home, and for the buttons you set up. It sees which button was pressed and which app is in front. It can't read what is on your screen.
- **Notifications:** to show your other apps' notifications and what is playing. They stay on your device.
- **Microphone:** only for voice search and questions.
- **Files:** for recordings, downloads, backups and your own music.

All of these are optional, and can be taken away in Android's settings.

## Reports

Crash reports are off until you turn them on, in Settings or when the app asks after a crash. When they are on, a crash sends the kind of error, where in the app it happened, the app version, your device model and your Android version. It never includes your playlists, server addresses, logins, what you watch, your name or your account. Sentry (sentry.io) receives and keeps these reports for us. You can turn them off again at any time.

The app sends no usage reports. If something goes wrong you can share a report yourself; usernames and passwords are hidden in it. What you post on GitHub or Discord is public there.

## Deleting your data

Delete the saved setup in Settings → Account & Profiles → Sync to Your Other Devices, and uninstall the app to remove what is on your device. Files you saved to a drive or to Google Drive stay until you delete them. Your Nuvio account is deleted with Nuvio.

## Changes and contact

When this page changes, the date at the top changes too. Earlier versions are in this page's [history on GitHub](https://github.com/Br0ck25/NuvioTVLauncher/commits/dev/PRIVACY.md).

For privacy questions, open an issue at https://github.com/Br0ck25/NuvioTVLauncher/issues. Issues are public, so leave out anything private.
