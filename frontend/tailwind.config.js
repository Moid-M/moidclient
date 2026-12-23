/**
 * Tailwind build config for the Moid dashboard.
 *
 * The old setup loaded https://cdn.tailwindcss.com at runtime - that leaked
 * every dashboard open to a CDN and broke offline use. We now compile a
 * static stylesheet and commit it to webroot/, so the game build needs no
 * Node and the dashboard makes zero network requests.
 *
 * Rebuild after changing classes in index.html/app.js (from this directory):
 *   npx tailwindcss@3.4.17 -c tailwind.config.js -i tailwind.input.css -o ../src/main/resources/webroot/tailwind.css --minify
 *
 * Pin 3.4.17 = the version https://cdn.tailwindcss.com served, so output
 * matches what the dashboard was designed against.
 */
module.exports = {
  content: [
    '../src/main/resources/webroot/index.html',
    '../src/main/resources/webroot/app.js',
  ],
};
