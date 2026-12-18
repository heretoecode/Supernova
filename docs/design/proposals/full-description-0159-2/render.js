// R224 (owner, 18 Dec 2026): the full description made easier to read. Built on Details v3 frame 10
// (details-v3/render-2.js). 01 recommended: a heading (title, then year · runtime · genres), more space between lines
// and a narrower column. 02 the same with the first sentence as a slightly larger lead line.
// Run: FONT_DIR=<dir with roboto-latin-*-normal.woff2> node render.js
const fs = require('fs');
const path = require('path');
const DV = path.join(__dirname, '../details-v3');
let src = fs.readFileSync(path.join(DV, 'render-2.js'), 'utf8');
src = src.slice(0, src.lastIndexOf("const FRAMES = [['"));
src = src.replace("const { chromium } = require('playwright');", '');
const m = new Function('require', '__dirname', `${src}
return { css, details, speckle };`)(require, DV);
const { chromium } = require('playwright');
const { css, details, speckle } = m;

const TITLE = 'The Last Crossing';
const LINE = '<span class="age">15</span>2025 · 1 h 52 min · Drama, Thriller';
const LEAD = 'A ferryman who knows every current of the strait agrees to carry one last passenger across.';
const REST = 'He finds the whole town waiting on the other side. Over one long night on the water, the passenger\'s'
  + ' past and the ferryman\'s own come to the surface, and by morning neither of them can go back to the shore'
  + ' they left.';

const STYLE = `<style>
  .fd { width: 960px; padding: 48px 56px 52px; }
  .fd .t { font-size: 36px; line-height: 44px; font-weight: 700; color: #fff; }
  .fd .m { margin-top: 10px; font-size: 24px; line-height: 32px; color: #C9D3E6; display: flex; align-items: center; }
  .fd .age { border: 2px solid #C9D3E6; border-radius: 4px; padding: 0 7px; margin-right: 12px; font-size: 21px;
    line-height: 28px; }
  .fd .gap { height: 30px; }
  .fd .p { font-size: 28px; line-height: 46px; color: #fff; }
  .fd .lead { font-size: 32px; line-height: 46px; font-weight: 500; color: #fff; margin-bottom: 14px; }
</style>`;

function box(lead) {
  const text = lead
    ? `<div class="lead">${LEAD}</div><div class="p">${REST}</div>`
    : `<div class="p">${LEAD} ${REST}</div>`;
  return details('') + STYLE + `<div class="blur"></div><div class="pop fd"><div class="t">${TITLE}</div>
    <div class="m">${LINE}</div><div class="gap"></div>${text}</div>`;
}

const FRAMES = [['01-heading-and-spacing', () => box(false)], ['02-with-lead-line', () => box(true)]];

(async () => {
  const browser = await chromium.launch();
  const pg = await browser.newPage({ viewport: { width: 1920, height: 1080 }, deviceScaleFactor: 1 });
  for (const [name, fn] of FRAMES) {
    const html = `<!doctype html><html><head><meta charset="utf-8"><style>${css}</style></head><body>
      <div class="screen">${fn()}<div class="border"></div></div>${speckle()}</body></html>`;
    await pg.setContent(html);
    await pg.evaluate(() => document.fonts.ready);
    await pg.screenshot({ path: path.join(__dirname, 'tv', `${name}.png`) });
  }
  await browser.close();
})();
