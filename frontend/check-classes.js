#!/usr/bin/env node
/**
 * Guards against the classic Tailwind pitfall: adding a class in markup and
 * forgetting to rebuild webroot/tailwind.css (the stylesheet is compiled and
 * committed so the game build needs no Node - see README.md in this folder).
 *
 * Scans every class token used statically in index.html/app.js and fails if
 * a token is in neither tailwind.css nor style.css. Conditional hooks inside
 * ${...} templates (e.g. 'active', 'flipped') are covered too when they also
 * appear statically; known JS-only hooks are listed in KNOWN_HOOKS.
 *
 * Run: node frontend/check-classes.js   (exit 1 = missing classes)
 */
const fs = require('fs');
const path = require('path');

const base = path.join(__dirname, '..', 'src', 'main', 'resources', 'webroot');
const css = fs.readFileSync(path.join(base, 'tailwind.css'), 'utf8');
const style = fs.readFileSync(path.join(base, 'style.css'), 'utf8');
const html = fs.readFileSync(path.join(base, 'index.html'), 'utf8');
const js = fs.readFileSync(path.join(base, 'app.js'), 'utf8');

// Hooks only ever used as JS selectors (documented: styled via sibling
// utilities or defined nowhere on purpose).
const KNOWN_HOOKS = new Set(['tab-m', 'hud-preview-item', 'hud-editor-hint']);

const tokens = new Set();
const add = (s) => {
  if (!s) return;
  for (const t of s.split(/\s+/)) {
    // Skip interpolations like ${x?'a':'b'} - those are checked statically
    // at their assignment site instead.
    if (t && !t.includes('${')) tokens.add(t);
  }
};
for (const m of html.matchAll(/class="([^"]*)"/g)) add(m[1]);
for (const m of js.matchAll(/class="([^"]*)"/g)) add(m[1]);
for (const m of js.matchAll(/classList\.(?:add|remove|toggle)\('([^']+)'/g)) add(m[1]);
for (const m of js.matchAll(/classList\.(?:add|remove|toggle)\("([^"]+)"/g)) add(m[1]);
for (const m of js.matchAll(/className\s*=\s*['"]([^'"]+)['"]/g)) add(m[1]);
for (const m of js.matchAll(/setAttribute\('class','([^']+)'\)/g)) add(m[1]);

const esc = (t) => t.replace(/[^a-zA-Z0-9_-]/g, (c) => '\\' + c);
const missing = [];
for (const t of tokens) {
  if (KNOWN_HOOKS.has(t)) continue;
  if (css.includes('.' + esc(t)) || css.includes(t)) continue;
  if (style.includes('.' + esc(t)) || style.includes(t)) continue;
  missing.push(t);
}

if (missing.length) {
  console.error(`MISSING ${missing.length} class(es) from tailwind.css/style.css:`);
  missing.sort().forEach((t) => console.error('  ' + t));
  console.error('\nIf these are new Tailwind classes, rebuild (see frontend/README.md):');
  console.error('  npx tailwindcss@3.4.17 -c frontend/tailwind.config.js -i frontend/tailwind.input.css -o src/main/resources/webroot/tailwind.css --minify');
  process.exit(1);
}
console.log(`OK: ${tokens.size} class tokens all resolve to CSS.`);
