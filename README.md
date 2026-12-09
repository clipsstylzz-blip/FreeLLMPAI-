# Notes Master Pro

Notes Master Pro is a free, Android-first notes workspace delivered as a responsive installable Progressive Web App (PWA). The interface is English/Urdu-ready and uses a premium dark purple and electric blue design. It does not need an account, paid API, or backend.

## Run it

Serve the repository as a static site over HTTPS (or localhost during development), then open `index.html`. On Android, open the HTTPS site in Chrome and choose **Install app** or **Add to Home screen**. The app shell and saved notes work offline after the first visit. The current repository is a web app/PWA; it does not contain a compiled native APK/AAB. A Play Store release requires a maintained Trusted Web Activity or native Android wrapper and the required Play Console setup and review.

## Features

- Create and edit notes with automatic local saving, title/content, and folders.
- Favorites, pinned notes, searchable notes, and recent/title sorting.
- To-do notes with individually checkable tasks and a combined task list.
- Voice-to-text notes through device/browser speech recognition where supported. Microphone access and recognition availability vary by browser/device; speech services may need internet.
- English and Urdu interface selection, including right-to-left layout; user-written note text is preserved as entered.
- Dark/light themes and three accent palettes.
- JSON backup export and restore, local storage details, and delete controls.
- Responsive Android/mobile layout, installable PWA manifest, and offline app-shell caching.

## Storage and privacy

Notes, folders, theme, and language are kept in browser `localStorage` on the current device. There is no cloud sync, account, analytics, or server in this project. Browser data clearing or uninstalling the browser/PWA may erase local notes. Export backups regularly and store them safely. Avoid using browser local storage as the only copy of critical information.

## Beginner-friendly Android / Google Play path

1. Host the site on a static HTTPS host.
2. Test the installed PWA on Android, including offline behavior and backup/restore.
3. For Google Play distribution, package the HTTPS PWA with a maintained Android Trusted Web Activity or other compliant wrapper, configure signing and application identity, and prepare Play listing assets and privacy disclosures.
4. Test the packaged app and follow current Google Play policies before submitting. Packaging and Play Console publication are not performed by this repository.

The app uses browser APIs and plain HTML, CSS, and JavaScript; there are no paid dependencies or build tools.