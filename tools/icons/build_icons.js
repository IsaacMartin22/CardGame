// Renders the game's node/icon/status/card/button art from game-icons.net SVGs (CC BY 3.0, see src/LICENSE-game-icons.txt).
// Style: flat single-color glyph + thick dark outline on a transparent background.
// Nodes additionally sit on a shared round badge. Usage: npm install && npm run build
const { Resvg } = require('@resvg/resvg-js');
const fs = require('fs');
const path = require('path');

const ASSETS = path.resolve(__dirname, '../../assets');
const SRC = path.join(__dirname, 'src');

const INK = '#1b1b26';
const BADGE = '#2a2d3e';
const C = { red: '#e85d5d', orange: '#f0913a', purple: '#b565e0', teal: '#4cc9b0', amber: '#ffb347',
  gold: '#f4cf4a', blue: '#6fa8e8', green: '#8fcf7a', steel: '#e4e7ef', grey: '#a7aec0' };

const NODE_SIZE = 256, ICON_SIZE = 128;

// out path (relative to assets/), source icon, color, kind
const JOBS = [
  ['nodes/enemy.png',    'lorc_crossed-swords',   C.red,    'node'],
  ['nodes/elite.png',    'lorc_horned-skull',     C.orange, 'node'],
  ['nodes/boss.png',     'lorc_crowned-skull',    C.purple, 'node'],
  ['nodes/event.png',    'lorc_uncertainty',      C.teal,   'node'],
  ['nodes/campfire.png', 'lorc_campfire',         C.amber,  'node'],
  ['nodes/merchant.png', 'lorc_swap-bag',         C.gold,   'node'],
  ['nodes/ancient.png',  'delapouite_sperm-whale', C.blue,  'node'],
  ['icons/gold.png',     'delapouite_coins',      C.gold,   'icon'],
  ['icons/health.png',   'skoll_hearts',     C.red,    'icon'],
  ['status/vulnerable.png', 'lorc_cracked-shield', C.red,   'icon'],
  ['status/weak.png',    'lorc_feather',          C.grey,   'icon'],
  ['status/wobble.png',  'lorc_vibrating-ball',   C.teal,   'icon'],
  ['status/slippery.png', 'delapouite_banana-peel', C.gold, 'icon'],
  ['status/rattle.png',  'lorc_broken-bone',      C.grey,   'icon'],
  ['buttons/end_turn.png', 'lorc_hourglass',      C.gold,   'icon'],
  ['cards/strike.png',   'lorc_pointy-sword',     C.steel,  'icon'],
  ['cards/defend.png',   'willdabeast_round-shield', C.blue, 'icon'],
  ['cards/shelter.png',  'delapouite_camping-tent', C.green, 'icon'],
  ['cards/skewer.png',   'lorc_piercing-sword',   C.steel,  'icon'],
  ['cards/search.png',   'lorc_magnifying-glass', C.gold,   'icon'],
];

function glyphPaths(name) {
  const svg = fs.readFileSync(path.join(SRC, name + '.svg'), 'utf8');
  const ds = [...svg.matchAll(/<path[^>]*\sd="([^"]+)"/g)].map(m => m[1]).filter(d => d !== 'M0 0h512v512H0z');
  return ds;
}

// Glyph centered in a 512 box, scaled to `fit` units wide/tall, with outline.
function glyph(name, color, fit) {
  const ds = glyphPaths(name);
  const s = fit / 512, off = (512 - fit) / 2;
  const outline = 28 / s * 0.5; // stroke width in glyph units => ~14 box units of outline beyond the shape
  const p = ds.map(d => `<path d="${d}"/>`).join('');
  return `<g transform="translate(${off} ${off}) scale(${s})">
    <g fill="${INK}" stroke="${INK}" stroke-width="${outline * 2}" stroke-linejoin="round">${p}</g>
    <g fill="${color}">${p}</g></g>`;
}

function render(kind, name, color) {
  let body, px;
  if (kind === 'node') {
    px = NODE_SIZE;
    body = `<circle cx="256" cy="256" r="246" fill="${INK}"/>
      <circle cx="256" cy="256" r="222" fill="${BADGE}" stroke="${color}" stroke-width="20"/>
      ${glyph(name, color, 300)}`;
  } else {
    px = ICON_SIZE;
    body = glyph(name, color, 440);
  }
  const svg = `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 512 512" width="${px}" height="${px}">${body}</svg>`;
  return new Resvg(svg, { fitTo: { mode: 'width', value: px } }).render().asPng();
}

for (const [out, name, color, kind] of JOBS) {
  const file = path.join(ASSETS, out);
  fs.mkdirSync(path.dirname(file), { recursive: true });
  fs.writeFileSync(file, render(kind, name, color));
  console.log('wrote', out);
}
