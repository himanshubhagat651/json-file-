# ScreenScape CloudStream 3 Repository

CloudStream 3 extension repository for [https://web.screenscape.fun/](https://web.screenscape.fun/).

## Features
- **14 Home Categories**: Trending Movies/TV, Popular Movies/TV, Now Playing, Top Rated, Anime Series & Movies, K-Drama & Korean, Hindi Movies & Web Series, Marvel Universe, and DC Universe.
- **Full Search & Multi-Page Pagination**: Powered by `/api/search` and paginated catalog endpoints.
- **TV Seasons & Episodes**: Loads all seasons and episodes concurrently from `/api/tv/{id}` and `/api/tv/{id}/season/{season}` with episode thumbnails, runtimes, air dates, and descriptions.
- **Streams & Subtitles**: Fetches multi-language subtitles (`/api/servers/xprime/subs` and `/api/servers/rivestream/subs`) and resolves playable streams from `https://web.screenscape.fun/embed` using CloudStream's built-in `WebViewResolver`.

## How to Publish & Install in CloudStream

CloudStream requires a compiled `.cs3` plugin binary alongside `repo.json` and `plugins.json`.

### 1. GitHub Repo & Auto-Builds (`.cs3` + `plugins.json`)
- Repository: `https://github.com/himanshubhagat651/json-file-`
- Pushing to `main` (or `master`) triggers `.github/workflows/build.yml`, which compiles `ScreenScapeProvider.cs3`, `ScreenScapeProvider.jar`, and `plugins.json` onto the `builds` branch.

### 2. Local Build (Optional, requires JDK 17 + Android SDK)
```bash
./gradlew make makePluginsJson
```
Compiled outputs appear in `ScreenScapeProvider/build/ScreenScapeProvider.cs3` and `build/plugins.json`.

### 3. Add to CloudStream App
> Note: The GitHub repository must be **Public** so CloudStream can fetch the raw `repo.json`, `plugins.json`, and `.cs3` URLs.

1. Open **CloudStream** -> **Settings** -> **Extensions** -> **Add Repository**.
2. Paste your raw `repo.json` URL:
   ```text
   https://raw.githubusercontent.com/himanshubhagat651/json-file-/main/repo.json
   ```
3. Install **ScreenScape** from the repository list.
