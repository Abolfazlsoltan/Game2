// Editor UI: pick a person, outfit, outfit colour, expression and move; share and export.

import { PEOPLE, OUTFITS, TOPS, TROUSERS, TINTS, EXPRESSIONS, MOVE_EXPRESSION, modelUrl, thumbUrl, sanitize, DEFAULT } from './catalog.js';
import { Stage } from './scene.js';
import { FORMATS, exportAvatar } from './export.js';

const STORAGE_KEY = 'avatar-studio:v2';
const $ = (sel) => document.querySelector(sel);

let stage;
let stageError = null;
try {
  stage = new Stage($('#scene'));
} catch (error) {
  stageError = error;
  console.error('3D stage initialization failed:', error);
  stage = {
    moves: [], move: 'Idle', expression: 'Neutral',
    controls: { autoRotate: false },
    hasModularOutfit: () => false,
    setOutfit: () => {}, playMove: () => {}, resetCamera: () => {},
    closeUp: () => {},
    load: async () => { throw new Error('این دستگاه نتوانست موتور سه‌بعدی را راه‌اندازی کند.'); }
  };
}

const PERSON_NAMES = {
  sophia:'سوفیا', mia:'میا', priya:'پریا', emma:'اما', aisha:'عایشه', olivia:'اولیویا',
  mei:'می', hannah:'هانا', daniel:'دنیل', marcus:'مارکوس', arjun:'آرجون', ryan:'رایان',
  james:'جیمز', kenji:'کنجی', leo:'لئو', ethan:'ایتن', noah:'نوآ', luca:'لوکا',
  carlos:'کارلوس', andre:'آندره'
};
const TOP_NAMES = { formal:'لباس رسمی', shirt:'پیراهن', tee:'تی‌شرت', original:'لباس اصلی' };
const TROUSER_NAMES = { black:'مشکی', blue:'آبی' };
const TINT_NAMES = {
  Original:'رنگ اصلی', Navy:'سرمه‌ای', Charcoal:'ذغالی', Brown:'قهوه‌ای',
  Stone:'کرم‌سنگی', Burgundy:'زرشکی', Forest:'سبز تیره', Blue:'آبی', Cream:'شیری'
};
const EXPRESSION_NAMES = {
  Neutral:'عادی', Smile:'لبخند', 'Big laugh':'خنده', Excited:'هیجان‌زده',
  Confident:'بااعتمادبه‌نفس', Serious:'جدی', Surprised:'متعجب', Angry:'عصبانی',
  Sad:'غمگین', Wink:'چشمک'
};
const MOVE_NAMES = {
  Idle:'ایستادن', Walk:'راه‌رفتن', Wave:'دست تکان‌دادن', Talk:'صحبت',
  Confident:'بااعتمادبه‌نفس', Argue:'بحث', Cheer:'تشویق', Laugh:'خندیدن',
  Drink:'نوشیدن', Clap:'دست‌زدن', Think:'فکرکردن', Shrug:'بی‌تفاوتی', Phone:'تلفن'
};
const EXPORT_NAMES = { glb:'مدل سه‌بعدی (GLB)', png:'تصویر (PNG)' };
const EXPORT_ABOUT = { glb:'همراه با اسکلت و انیمیشن‌ها', png:'تصویر از نمای فعلی شخصیت' };
let config = loadInitial();

function loadInitial() {
  const hash = new URLSearchParams(location.hash.slice(1)).get('a');
  if (hash) {
    try {
      return sanitize(JSON.parse(atob(hash)));
    } catch { /* bad link: fall through */ }
  }
  try {
    const saved = localStorage.getItem(STORAGE_KEY);
    if (saved) return sanitize(JSON.parse(saved));
  } catch { /* storage blocked */ }
  return { ...DEFAULT };
}

function save() {
  try {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(config));
  } catch { /* fine: just not remembered */ }
}

// ---------- loading ----------

let loadToken = 0;
async function showCharacter() {
  const token = ++loadToken;
  const overlay = $('#loading');
  overlay.hidden = false;
  $('#loading-text').textContent = `در حال بارگذاری ${PERSON_NAMES[config.person] ?? config.person}…`;
  try {
    await stage.load(modelUrl(config.person, config.outfit), (f) => {
      if (token === loadToken) $('#loading-bar').style.width = `${Math.round(f * 100)}%`;
    });
    if (token !== loadToken) return;
    stage.setOutfit(config);
    stage.expression = config.expression;
    stage.playMove(config.move, 0);
    renderMoves();
    render(); // the outfit options depend on what this model carries
  } catch (e) {
    console.error(e);
    toast(`Couldn't load this character: ${e.message}`);
  } finally {
    if (token === loadToken) overlay.hidden = true;
  }
}

function update(changes) {
  const before = config;
  config = sanitize({ ...config, ...changes });
  save();
  render();
  if (config.person !== before.person || config.outfit !== before.outfit) showCharacter();
  else {
    stage.setOutfit(config);
    stage.expression = config.expression;
    if (config.move !== stage.move) stage.playMove(config.move);
  }
}

// ---------- panel ----------

function chip(label, active, onClick) {
  const b = document.createElement('button');
  b.className = 'chip' + (active ? ' active' : '');
  b.textContent = label;
  b.setAttribute('aria-pressed', active);
  b.onclick = onClick;
  return b;
}

function section(title, ...children) {
  const box = document.createElement('section');
  box.className = 'option';
  const h = document.createElement('h3');
  h.textContent = title;
  box.append(h, ...children);
  return box;
}

function row(className, items) {
  const r = document.createElement('div');
  r.className = className;
  r.append(...items);
  return r;
}

function render() {
  document.querySelectorAll('.preset').forEach((b) => b.classList.toggle('active', b.dataset.id === config.person));

  const person = PEOPLE.find((p) => p.id === config.person);
  const modular = stage.hasModularOutfit();
  const colourTitle = { formal: 'رنگ لباس رسمی', original: 'رنگ لباس', shirt: 'رنگ پیراهن', tee: 'رنگ تی‌شرت' }[config.top];
  const ownIsFormal = person.outfits.includes('formal');

  const tops = row('chips', Object.entries(TOPS)
    .filter(([id]) => id === 'formal' || (id === 'original' ? !ownIsFormal : modular))
    .map(([id]) => chip(TOP_NAMES[id], config.top === id, () => update({ top: id }))));

  const trousers = row('chips', Object.entries(TROUSERS)
    .map(([id]) => chip(TROUSER_NAMES[id], config.trousers === id, () => update({ trousers: id }))));

  const tints = row('swatches', TINTS.map(([hex, label]) => {
    const b = document.createElement('button');
    b.className = 'swatch' + (config.tint === hex ? ' active' : '') + (hex ? '' : ' original');
    if (hex) b.style.background = hex;
    b.title = TINT_NAMES[label] ?? label;
    b.setAttribute('aria-label', TINT_NAMES[label] ?? label);
    b.onclick = () => update({ tint: hex });
    return b;
  }));

  const faces = row('chips', Object.keys(EXPRESSIONS)
    .map((e) => chip(EXPRESSION_NAMES[e] ?? e, config.expression === e, () => update({ expression: e }))));

  $('#options').replaceChildren(
    section('لباس', tops),
    ...(config.top !== 'original' ? [section('رنگ شلوار', trousers)] : []),
    section(colourTitle, tints),
    section('حالت چهره', faces),
  );
}

function renderPresets() {
  $('#presets').replaceChildren(...PEOPLE.map((p) => {
    const b = document.createElement('button');
    b.className = 'preset';
    b.dataset.id = p.id;
    b.title = PERSON_NAMES[p.id] ?? p.name;
    const img = document.createElement('img');
    img.src = thumbUrl(p.id);
    img.alt = PERSON_NAMES[p.id] ?? p.name;
    const name = document.createElement('span');
    name.textContent = PERSON_NAMES[p.id] ?? p.name;
    b.append(img, name);
    b.onclick = () => update({ person: p.id, outfit: p.outfits.includes(config.outfit) ? config.outfit : p.outfits[0] });
    return b;
  }));
}

function renderMoves() {
  $('#poses').replaceChildren(...stage.moves.map((m) => {
    const b = document.createElement('button');
    b.textContent = MOVE_NAMES[m] ?? m;
    b.dataset.pose = m;
    b.classList.toggle('active', m === stage.move);
    b.onclick = () => {
      update({ move: m, expression: MOVE_EXPRESSION[m] ?? config.expression });
      document.querySelectorAll('[data-pose]').forEach((x) => x.classList.toggle('active', x === b));
    };
    return b;
  }));
}

// ---------- toolbar ----------

function toast(msg) {
  const t = $('#toast');
  t.textContent = msg;
  t.classList.add('show');
  clearTimeout(toast.timer);
  toast.timer = setTimeout(() => t.classList.remove('show'), 2600);
}

const menu = $('#export-menu');
const exportBtn = $('#export');
function toggleMenu(open = menu.hidden) {
  menu.hidden = !open;
  exportBtn.setAttribute('aria-expanded', open);
}
for (const [id] of FORMATS.filter(([id]) => id === 'glb' || id === 'png')) {
  const item = document.createElement('button');
  item.setAttribute('role', 'menuitem');
  item.className = 'menu-item';
  const strong = document.createElement('strong');
  strong.textContent = EXPORT_NAMES[id] ?? id;
  item.append(strong);
  item.onclick = async () => {
    toggleMenu(false);
    toast('در حال آماده‌سازی خروجی…');
    try {
      await exportAvatar(stage, id, `${config.person}-${config.outfit}`);
      toast('فایل آماده شد');
    } catch (e) {
      console.error(e);
      toast('ساخت خروجی ناموفق بود');
    }
  };
  menu.insertBefore(item, menu.querySelector('.menu-note'));
}
exportBtn.onclick = (e) => {
  e.stopPropagation();
  toggleMenu();
};
document.addEventListener('click', (e) => !menu.contains(e.target) && toggleMenu(false));
document.addEventListener('keydown', (e) => e.key === 'Escape' && toggleMenu(false));

$('#spin').onclick = () => {
  stage.controls.autoRotate = !stage.controls.autoRotate;
  $('#spin').classList.toggle('active', stage.controls.autoRotate);
};
$('#recenter').onclick = () => stage.resetCamera();
$('#closeup').onclick = () => stage.closeUp();

renderPresets();
render();
if (stageError) {
  const t = $('#toast');
  t.textContent = 'موتور سه‌بعدی روی این دستگاه راه‌اندازی نشد؛ صفحهٔ انتخاب شخصیت در دسترس است.';
  t.classList.add('show');
} else {
  showCharacter();
}
