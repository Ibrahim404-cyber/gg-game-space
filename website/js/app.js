/* GG Game Space — vanilla JS app logic */

const state = {
  tab: 'games',
  loggedIn: false,
  nickname: '',
  level: 1,
  points: Number(localStorage.getItem('gg_points') || 120),
  checkedIn: localStorage.getItem('gg_checkin') === today(),
  drawerOpen: false,
  games: load('gg_games', [
    { name: 'Free Fire', icon: '🎯' },
    { name: 'PUBG Mobile', icon: '🪖' },
    { name: 'COD Mobile', icon: '🔫' },
    { name: 'BGMI', icon: '🛡️' },
    { name: 'Genshin Impact', icon: '⚔️' },
    { name: 'Minecraft', icon: '⛏️' },
  ]),
  selected: -1,
};

const plugs = [
  { t: 'Edit keymap', i: '🎮' }, { t: 'Macro', i: '⏺️' },
  { t: 'Virtual crosshair', i: '➕' }, { t: 'FPS Booster', i: '🚀' },
  { t: 'Vision Booster', i: '🔍' }, { t: 'FF Sensitivity', i: '🎯' },
  { t: 'Recoil control', i: '📉' }, { t: 'Device info', i: '📊' },
  { t: 'CPS Statistics', i: '🖱️' }, { t: 'Game timer', i: '⏱️' },
  { t: 'Do not disturb', i: '🔕' }, { t: 'Sound effect', i: '🎚️' },
  { t: 'Screen stretch', i: '↔️' }, { t: 'Resolution', i: '🖥️' },
  { t: 'Screen off', i: '🌙' }, { t: 'Memory booster', i: '🧹' },
  { t: 'Process info', i: '📋' }, { t: 'Unit converter', i: '🔄' },
];

const fakeApps = [
  ['Free Fire MAX', '🎮'], ['Arena Breakout', '🔫'], ['PUBG New State', '🪖'],
  ['Clash Royale', '👑'], ['Mobile Legends', '⚔️'], ['Stumble Guys', '🫎'],
  ['Asphalt 9', '🏎️'], ['eFootball', '⚽'], ['Honor of Kings', '🐉'],
];

const $ = (s, r = document) => r.querySelector(s);
const $$ = (s, r = document) => [...r.querySelectorAll(s)];

function today() { return new Date().toDateString(); }
function load(k, d) { try { return JSON.parse(localStorage.getItem(k)) ?? d; } catch { return d; } }
function save(k, v) { localStorage.setItem(k, JSON.stringify(v)); }

/* ---------- toast ---------- */
let toastT;
function toast(msg) {
  const t = $('#toast'); t.textContent = msg; t.hidden = false;
  clearTimeout(toastT); toastT = setTimeout(() => (t.hidden = true), 2200);
}

/* ---------- tab navigation ---------- */
function setTab(tab) {
  state.tab = tab;
  $$('.page').forEach(p => p.classList.toggle('active', p.dataset.page === tab));
  $$('.tab').forEach(b => b.classList.toggle('active', b.dataset.nav === tab));
  $('#pages').scrollTop = 0;
  closeDrawer();
  if (tab === 'account') $('#accountDot').classList.remove('show');
}

$$('.tab').forEach(b => b.addEventListener('click', () => setTab(b.dataset.nav)));

/* ---------- games ---------- */
function renderGames() {
  const grid = $('#gameGrid'); grid.innerHTML = '';
  state.games.forEach((g, idx) => {
    const c = document.createElement('div');
    c.className = 'game-card' + (state.selected === idx ? ' selected' : '');
    c.innerHTML = `<div class="gc-icon">${g.icon}</div><div class="gc-name">${g.name}</div><button class="gc-remove" data-i="${idx}">✕</button>`;
    c.addEventListener('click', () => { state.selected = idx; renderGames(); });
    c.querySelector('.gc-remove').addEventListener('click', (e) => {
      e.stopPropagation(); state.games.splice(idx, 1);
      if (state.selected === idx) state.selected = -1;
      if (state.selected > idx) state.selected--;
      save('gg_games', state.games); renderGames();
    });
    grid.appendChild(c);
  });
  const add = document.createElement('div');
  add.className = 'game-card is-add';
  add.innerHTML = `<div class="gc-icon">＋</div><div class="gc-name">Add Game</div>`;
  add.addEventListener('click', openAddGame);
  grid.appendChild(add);
}

function openAddGame() {
  openSheet('Add Game',
    `<p class="sheet-note">Click the game you wish to add, then click Apply to confirm.</p>
     <div class="sheet-list">${fakeApps.map((a, i) =>
       `<div class="sheet-row" data-i="${i}"><span class="sr-icon">${a[1]}</span>${a[0]}</div>`).join('')}</div>
     <div class="quick-row"><button class="btn-start" id="applyAdd">Apply</button></div>`);
  $$('#sheet .sheet-row').forEach(r => r.addEventListener('click', () => {
    $$('#sheet .sheet-row').forEach(x => x.classList.remove('selected'));
    r.classList.add('selected');
  }));
  $('#applyAdd').addEventListener('click', () => {
    const sel = $('#sheet .sheet-row.selected');
    if (!sel) return toast('Select a game first');
    const [name, icon] = fakeApps[sel.dataset.i];
    state.games.push({ name, icon }); save('gg_games', state.games);
    closeModal(); renderGames(); toast(name + ' added');
  });
}

function startGame() {
  if (state.selected < 0) { toast('Select a game to start'); setTab('games'); return; }
  const btn = $('#startGameBtn'); const orig = btn.innerHTML;
  btn.disabled = true; btn.innerHTML = '<span class="spin">◌</span><span> Launching…</span>';
  toast('Activating overlay for ' + state.games[state.selected].name + '…');
  setTimeout(() => {
    btn.disabled = false; btn.innerHTML = orig;
    toast('🎮 ' + state.games[state.selected].name + ' launched — floating overlay ready');
  }, 1400);
}

/* ---------- account ---------- */
function renderAccount() {
  const name = $('#profileName'), sub = $('#profileSub'), login = $('#loginBtn');
  $('#pointsVal').textContent = String(state.points);
  $('#checkInSub').textContent = state.checkedIn ? 'Completed ✓' : 'Tap to claim today\'s reward';
  if (state.loggedIn) {
    name.textContent = state.nickname; sub.textContent = `Level ${state.level} · Bronze`;
    login.textContent = 'Logout';
  } else {
    name.textContent = 'Please login your account';
    sub.textContent = 'Level 1 · Bronze'; login.textContent = 'Login';
  }
  $$('.lv').forEach((el, i) => el.classList.toggle('have', i < state.level));
}

function doLogin() {
  if (state.loggedIn) {
    state.loggedIn = false; state.nickname = ''; state.level = 1;
    renderAccount(); toast('Logged out'); return;
  }
  openSheet('Login',
    `<div class="sheet-list" style="gap:12px">
       <input class="field" id="liEmail" type="email" placeholder="Email" autocomplete="email">
       <input class="field" id="liCode" type="text" placeholder="Email Verification Code" inputmode="numeric">
       <input class="field" id="liInvite" type="text" placeholder="Invitation code (Not required)">
     </div>
     <div class="quick-row" style="margin-top:16px">
       <button class="btn-soft" id="sendCode">Send Code</button>
       <button class="btn-start" id="doLoginBtn">Login</button>
     </div>`);
  $('#sendCode').addEventListener('click', () => toast('Verification code sent to ' + ($('#liEmail').value || 'your email')));
  $('#doLoginBtn').addEventListener('click', () => {
    const e = $('#liEmail').value;
    if (!e.includes('@')) return toast('Enter a valid email');
    state.loggedIn = true; state.nickname = e.split('@')[0].slice(0, 12);
    closeModal(); renderAccount(); toast('Welcome back, ' + state.nickname + ' 👋');
  });
}

function checkIn() {
  if (state.checkedIn) return toast('Already checked in today');
  const gain = 10 + Math.floor(Math.random() * 15);
  state.points += gain; state.checkedIn = true;
  localStorage.setItem('gg_points', state.points);
  localStorage.setItem('gg_checkin', today());
  renderAccount(); toast('Check-in success · +' + gain + ' pts');
}

function openTasks() {
  openSheet('Task & Reward',
    `<div class="sheet-list">
       ${[['Daily check-in', '+10 pts', true], ['Play 30 minutes', '+50 pts', false],
          ['Invite a friend', '+100 pts', false], ['Bind email', '+20 pts', true],
          ['Reach level 5', '+200 pts', false]].map(t =>
         `<div class="sheet-row ${t[2] ? 'selected' : ''}"><span class="sr-icon">🎯</span><span style="flex:1">${t[0]}</span><span style="color:var(--peach)">${t[1]}</span></div>`).join('')}
     </div>`);
}

function openMall() {
  openSheet('Points Mall',
    `<div class="sheet-list">
       ${[['VIP Week', '1500 pts'], ['VIP Month', '5000 pts'], ['Custom Crosshair', '800 pts'],
          ['Macro Slot +5', '1200 pts'], ['Diamond chest', '3000 pts']].map(m =>
         `<div class="sheet-row"><span class="sr-icon">🎁</span><span style="flex:1">${m[0]}</span><span style="color:var(--peach)">${m[1]}</span></div>`).join('')}
     </div>
     <p class="sheet-note">Your points: <b>${state.points}</b></p>`);
}
function openRedeem() {
  openSheet('Redeem Code', `<input class="field" id="codeIn" placeholder="Enter code…">
    <div class="quick-row" style="margin-top:14px"><button class="btn-start" id="redeemGo">Redeem</button></div>`);
  $('#redeemGo').addEventListener('click', () => {
    const c = $('#codeIn').value.trim();
    if (!c) return toast('Enter a code');
    const g = 30 + Math.floor(Math.random() * 70);
    state.points += g; localStorage.setItem('gg_points', state.points); renderAccount();
    toast('Redeem success · +' + g + ' pts');
  });
}
function openHistory() {
  openSheet('Purchase history',
    `<div class="sheet-list">
       ${[['Daily check-in', '+12 pts', 'today'], ['VIP Week', '-1500 pts', 'yesterday'],
          ['Invite reward', '+100 pts', '2 days ago']].map(h =>
         `<div class="sheet-row"><span class="sr-icon">🧾</span><span style="flex:1">${h[0]}</span><span style="color:${h[1][0]==='+'?'var(--success)':'var(--danger)'}">${h[1]}</span><span style="color:var(--text-dim);font-size:11px">${h[2]}</span></div>`).join('')}
     </div>`);
}

/* ---------- lottery ---------- */
function spin() {
  if (state.points < 20) return toast('Need 20 points to spin');
  state.points -= 20; localStorage.setItem('gg_points', state.points);
  const wheel = $('#wheel');
  const deg = 1800 + Math.floor(Math.random() * 360 * 3);
  wheel.style.transform = `rotate(${deg}deg)`;
  const prizes = ['+100 pts', '+50 pts', 'Try again', '+20 pts', 'VIP 1 day', 'Diamond chest'];
  const landed = prizes[Math.floor(Math.random() * prizes.length)];
  setTimeout(() => {
    $('#lotteryLog').textContent = '🎉 You won: ' + landed + (landed.startsWith('+') ? ' (points credited)' : '');
    if (landed.startsWith('+')) { state.points += parseInt(landed); localStorage.setItem('gg_points', state.points); }
    renderAccount();
  }, 3200);
}

/* ---------- menu / drawer ---------- */
function renderMenu(target) {
  target.innerHTML = plugs.map(p =>
    `<button class="menu-cell" data-plug="${p.t}"><span class="mi">${p.i}</span><span class="mt">${p.t}</span></button>`).join('');
  $$('.menu-cell', target).forEach(c => c.addEventListener('click', () => {
    toast('▸ ' + c.dataset.plug + (state.tab === 'games' ? ' — activate to enable' : ''));
  }));
}

function openDrawer() { state.drawerOpen = true; $('#menuDrawer').classList.add('open'); }
function closeDrawer() { state.drawerOpen = false; $('#menuDrawer').classList.remove('open'); }

/* ---------- activation / more ---------- */
function openActivation() {
  openSheet('Activation Assistant',
    `<p class="sheet-note">Activation grants the app the privilege to inject touch/key events into games. Choose a method:</p>
     <div class="sheet-list">
       ${[['👑', 'Root activation', 'Requires Magisk superuser'], ['📶', 'Wireless activation', 'Android 11+ wireless debugging'],
          ['🔌', 'Wired / Computer', 'USB cable + PC ADB'], ['🪄', 'Shizuku', 'Shizuku app or root']].map(a =>
         `<div class="sheet-row" data-act="${a[1]}"><span class="sr-icon">${a[0]}</span><div><div style="font-weight:700">${a[1]}</div><div style="color:var(--text-dim);font-size:12px">${a[2]}</div></div></div>`).join('')}
     </div>`);
  $$('#sheet .sheet-row').forEach(r => r.addEventListener('click', () => {
    $('#connDot').classList.add('on'); $('#connPill').classList.add('on');
    $('#connText').textContent = 'Activated';
    closeModal(); toast('✅ Activation simulated: ' + r.dataset.act);
  }));
}

/* ---------- modal primitives ---------- */
function openSheet(title, body) {
  $('#modal').hidden = false;
  $('#sheet').innerHTML = `<button class="sheet-close" data-close>✕</button>
    <h2 class="sheet-title">${title}</h2>${body}`;
  $$('#sheet [data-close]').forEach(b => b.addEventListener('click', closeModal));
}
function closeModal() { $('#modal').hidden = true; $('#sheet').innerHTML = ''; }
$('#modal .modal-backdrop').addEventListener('click', closeModal);

/* ---------- wire events ---------- */
$('#addGameBtn').addEventListener('click', openAddGame);
$('#startGameBtn').addEventListener('click', startGame);
$('#loginBtn').addEventListener('click', doLogin);
$('#checkInBlock').addEventListener('click', checkIn);
$('#spinBtn').addEventListener('click', spin);
$('#connPill').addEventListener('click', () => setTab('more'));
$('#openDrawer').addEventListener('click', openDrawer);
$('#menuHome').addEventListener('click', () => { setTab('games'); });
$('#menuSettings').addEventListener('click', () => openActivation());
$('#menuBackdrop').addEventListener('click', closeDrawer);

/* delegate data-nav clicks across whole app (buttons with data-nav go to a tab) */
document.addEventListener('click', (e) => {
  const nav = e.target.closest('[data-nav]');
  if (nav) setTab(nav.dataset.nav);
  const plug = e.target.closest('[data-plug]');
  if (plug) toast('▸ ' + plug.dataset.plug);
});

/* swipe: open drawer when swiping right from Games/Menu pages is not wired; use a long-press-free left edge hint on the Games screen via the More tab. */

/* ---------- init ---------- */
renderGames();
renderAccount();
renderMenu($('#menuGrid'));
renderMenu($('#drawerGrid'));
if (!state.checkedIn && !localStorage.getItem('gg_checkin_seen')) {
  localStorage.setItem('gg_checkin_seen', '1');
  $('#accountDot').classList.add('show');
}
