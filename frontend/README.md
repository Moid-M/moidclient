# Dashboard frontend build

The dashboard (`src/main/resources/webroot/`) is plain HTML/CSS/JS with no
runtime dependencies - except one: Tailwind utilities used to load from
`https://cdn.tailwindcss.com`, which phoned home on every open and broke
offline use. They are now compiled into `webroot/tailwind.css` (committed).

## Rebuilding Tailwind

If you add/change Tailwind classes in `index.html` or `app.js`, regenerate
the stylesheet (needs Node, one-time npx download):

```sh
cd frontend
npx tailwindcss@3.4.17 -c tailwind.config.js -i tailwind.input.css -o ../src/main/resources/webroot/tailwind.css --minify
```

Then bump `?v=` on the `tailwind.css` link in `index.html` so browsers pick
it up. The Gradle build does **not** run this on purpose: the committed CSS
keeps the game build Node-free.

3.4.17 is pinned because that is what the old CDN served - output is
byte-comparable with what the dashboard was designed against.

## Fonts

`webroot/fonts/*.woff2` are self-hosted copies of Outfit and JetBrains Mono
from Google Fonts (variable fonts, one file per subset). Nothing to rebuild;
they were downloaded once and are served from disk.
