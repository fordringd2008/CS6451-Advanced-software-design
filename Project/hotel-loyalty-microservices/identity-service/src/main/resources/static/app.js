// Browser UI for the four services. Logs in at identity-service (same origin) and calls the
// other services directly with the JWT (they allow this origin via CORS).
const API = {
  identity: 'http://localhost:8081',
  points: 'http://localhost:8082',
  catalog: 'http://localhost:8083',
  redemption: 'http://localhost:8084',
};
const $ = (sel) => document.querySelector(sel);
const esc = (v) => String(v ?? '').replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
const fmtTime = (t) => (t ? String(t).replace('T', ' ').slice(0, 16) : '');

let session = null;
try { session = JSON.parse(sessionStorage.getItem('loyalty.session')); } catch (e) { session = null; }
let portal = 'guest';

async function call(service, path, options = {}) {
  const headers = { 'Content-Type': 'application/json' };
  if (session) headers.Authorization = 'Bearer ' + session.accessToken;
  let res;
  try {
    res = await fetch(API[service] + path, { ...options, headers });
  } catch (e) {
    throw new Error(`${service}-service is not reachable (${API[service]})`);
  }
  let body = null;
  try { body = await res.json(); } catch (e) { /* empty body */ }
  if (res.status === 401) { logout(); throw new Error('Session expired, please sign in again'); }
  if (!res.ok || (body && body.code !== 0)) {
    throw new Error((body && body.message) || `HTTP ${res.status}`);
  }
  return body ? body.data : null;
}

function toast(msg) {
  const t = $('#toast');
  t.textContent = msg; t.classList.remove('hidden');
  clearTimeout(toast.timer); toast.timer = setTimeout(() => t.classList.add('hidden'), 3500);
}

function table(cols, rows, empty = 'Nothing here yet') {
  if (!rows || !rows.length) return `<p class="note">${empty}</p>`;
  const head = cols.map((c) => `<th class="${c.num ? 'num' : ''}">${esc(c.label)}</th>`).join('');
  const body = rows.map((r) => '<tr>' + cols.map((c) => `<td class="${c.num ? 'num' : ''}">${c.html ? c.html(r) : esc(c.get(r))}</td>`).join('') + '</tr>').join('');
  return `<table><thead><tr>${head}</tr></thead><tbody>${body}</tbody></table>`;
}

// ---------- login ----------
document.querySelectorAll('.tab').forEach((b) => b.addEventListener('click', () => {
  document.querySelectorAll('.tab').forEach((x) => x.classList.toggle('active', x === b));
  portal = b.dataset.portal;
  const f = $('#login-form');
  if (portal === 'admin') { f.uid.value = 'admin'; f.password.value = ''; } else { f.uid.value = 'guest'; f.password.value = ''; }
  $('#login-error').textContent = '';
}));

$('#login-form').addEventListener('submit', async (e) => {
  e.preventDefault();
  const f = e.target;
  $('#login-error').textContent = '';
  try {
    const data = await call('identity', '/api/auth/login', {
      method: 'POST',
      body: JSON.stringify({ uid: f.uid.value.trim(), password: f.password.value, portal: portal === 'admin' ? 'admin' : undefined }),
    });
    session = data;
    try { sessionStorage.setItem('loyalty.session', JSON.stringify(data)); } catch (err) { /* private mode */ }
    f.password.value = '';
    render();
  } catch (err) {
    $('#login-error').textContent = err.message;
  }
});

function logout() {
  session = null;
  try { sessionStorage.removeItem('loyalty.session'); } catch (e) { /* ignore */ }
  $('#toast').classList.add('hidden');
  render();
}
$('#logout').addEventListener('click', () => {
  if (confirm('Are you sure you want to sign out?')) logout();
});

function isAdmin() { return session && /MANAGER|ADMIN/i.test(session.role || ''); }

function render() {
  const loggedIn = !!session;
  $('#login-view').classList.toggle('hidden', loggedIn);
  $('#who').classList.toggle('hidden', !loggedIn);
  $('#guest-view').classList.toggle('hidden', !loggedIn || isAdmin());
  $('#admin-view').classList.toggle('hidden', !loggedIn || !isAdmin());
  if (!loggedIn) return;
  $('#who-label').textContent = `${session.uid} · ${session.role}`;
  if (isAdmin()) showPanel('admin-view', 'products'); else showPanel('guest-view', 'mall');
}

// ---------- sub navigation ----------
document.querySelectorAll('.subnav').forEach((nav) => nav.addEventListener('click', (e) => {
  const b = e.target.closest('.sub'); if (!b) return;
  showPanel(nav.closest('section').id, b.dataset.panel);
}));

const loaders = {
  mall: loadMall, mine: loadMine, account: loadAccount,
  products: loadProducts, adjust: resetAdjust, rules: loadRules, users: loadUsers,
};

function showPanel(viewId, name) {
  const view = document.getElementById(viewId);
  view.querySelectorAll('.sub').forEach((b) => b.classList.toggle('active', b.dataset.panel === name));
  view.querySelectorAll('.panel').forEach((p) => p.classList.toggle('hidden', p.id !== 'panel-' + name));
  if (viewId === 'guest-view') loadSummary();
  Promise.resolve().then(loaders[name]).catch((err) => toast(err.message));
}

// ---------- guest ----------
async function loadSummary() {
  try {
    const a = await call('redemption', `/api/guest/${encodeURIComponent(session.uid)}/account`);
    $('#guest-summary').innerHTML = `
      <div><span>Member</span><b>${esc(a.name)}</b></div>
      <div><span>Level</span><b>${esc(a.levelLabel)}</b></div>
      <div><span>Points balance</span><b>${esc(a.currentPoint)}</b></div>
      <div><span>Status</span><b>${esc(a.statusLabel)}</b></div>`;
  } catch (err) { $('#guest-summary').innerHTML = `<p class="error">${esc(err.message)}</p>`; }
}

async function loadAccount() {
  const a = await call('redemption', `/api/guest/${encodeURIComponent(session.uid)}/account`);
  const rows = [
    ['User ID', a.uid], ['Name', a.name], ['Role', a.roleLabel], ['Status', a.statusLabel],
    ['Level', a.levelLabel], ['Points balance', a.currentPoint],
    ['Registered', a.registerTimeDisplay || fmtTime(a.registerTime)],
  ];
  $('#account-details').innerHTML = rows.map(([k, v]) => `<dt>${esc(k)}</dt><dd>${esc(v)}</dd>`).join('');
}

async function loadMall() {
  const mall = await call('redemption', `/api/guest/${encodeURIComponent(session.uid)}/points-mall`);
  $('#mall-grid').innerHTML = mall.products.map((p) => `
    <div class="card product">
      <b>${esc(p.name)}</b>
      <span class="note">${esc(p.pid)}</span>
      <span class="pts">${esc(p.totalPointsRequired)} pts</span>
      <button class="primary" data-pid="${esc(p.pid)}">Redeem</button>
    </div>`).join('') || '<p class="note">No products</p>';
}

$('#mall-grid').addEventListener('click', (e) => {
  const b = e.target.closest('button[data-pid]'); if (b) openRedeem(b.dataset.pid);
});

async function openRedeem(pid) {
  try {
    const c = await call('redemption', `/api/guest/${encodeURIComponent(session.uid)}/confirm-payment/${encodeURIComponent(pid)}`);
    const f = $('#redeem-form');
    f.dataset.pid = pid;
    f.dataset.total = c.totalPointsRequired;
    f.dataset.min = c.minPointsRequired;
    $('#redeem-title').textContent = c.name;
    $('#redeem-info').textContent = `Full price ${c.totalPointsRequired} pts · minimum ${c.minPointsRequired} pts with a supplement · your balance ${c.availableBalance} pts`;
    // As in the monolith: when the minimum equals the full price, only "Points Only" can be chosen.
    const fullPointsOnly = c.totalPointsRequired === c.minPointsRequired;
    $('#redeem-pmid').innerHTML = c.paymentMethods.map((m) => {
      const disabled = fullPointsOnly && m.pmid !== 'PM-1';
      return `<option value="${esc(m.pmid)}"${disabled ? ' disabled' : ''}>${esc(m.name)}${disabled ? ' (not available for this product)' : ''}</option>`;
    }).join('');
    $('#redeem-pmid').value = 'PM-1';
    f.pointsUsed.value = c.totalPointsRequired;
    f.pointsUsed.max = c.availableBalance;
    f.cashUsed.value = ''; f.voucherUsed.value = '';
    ['accountName', 'accountNumber', 'payPassword', 'voucherId'].forEach((n) => { f[n].value = ''; });
    syncExtras();
    $('#redeem-error').textContent = '';
    $('#redeem-dialog').showModal();
  } catch (err) { toast(err.message); }
}

// Supplement = remaining points × 0.1 (same rule as PaymentAmountCalculator); computed, not typed.
const MONEY_PER_POINT = 0.1;
function syncSupplement() {
  const f = $('#redeem-form');
  const rest = Math.max(0, Number(f.dataset.total) - Number(f.pointsUsed.value || 0));
  const amount = (Math.round(rest * MONEY_PER_POINT * 100) / 100).toFixed(2);
  f.cashUsed.value = amount;
  f.voucherUsed.value = amount;
}
function syncExtras(e) {
  const f = $('#redeem-form');
  const pm = $('#redeem-pmid').value;
  $('#extra-cash').classList.toggle('hidden', pm !== 'PM-2');
  $('#extra-voucher').classList.toggle('hidden', pm !== 'PM-3');
  $('#pay-cash').classList.toggle('hidden', pm !== 'PM-2');
  $('#pay-voucher').classList.toggle('hidden', pm !== 'PM-3');
  if (e) f.pointsUsed.value = pm === 'PM-1' ? f.dataset.total : f.dataset.min;
  syncSupplement();
}
$('#redeem-pmid').addEventListener('change', syncExtras);
$('#redeem-form').pointsUsed.addEventListener('input', syncSupplement);
$('#redeem-cancel').addEventListener('click', () => $('#redeem-dialog').close());

$('#redeem-form').addEventListener('submit', async (e) => {
  e.preventDefault();
  const f = e.target;
  const pmid = f.pmid.value;
  // Simulated payment details (not sent anywhere, the gateway is a stub), checked like the monolith did.
  if (pmid === 'PM-2' && (!f.accountName.value.trim() || !f.accountNumber.value.trim() || f.payPassword.value.length < 4)) {
    $('#redeem-error').textContent = 'Enter the account name, card or account number and a payment password of at least 4 characters.';
    return;
  }
  if (pmid === 'PM-3' && !f.voucherId.value.trim()) {
    $('#redeem-error').textContent = 'Enter the voucher ID.';
    return;
  }
  const body ={ uid: session.uid, pid: f.dataset.pid, pmid, pointsUsed: Number(f.pointsUsed.value) };
  if (pmid === 'PM-2' && f.cashUsed.value) body.cashUsed = Number(f.cashUsed.value);
  if (pmid === 'PM-3' && f.voucherUsed.value) body.voucherUsed = Number(f.voucherUsed.value);
  $('#redeem-submit').disabled = true;
  try {
    const oid = await call('redemption', '/api/guest/redemptions', { method: 'POST', body: JSON.stringify(body) });
    $('#redeem-dialog').close();
    toast(`Redeemed — order ${oid}`);
    showPanel('guest-view', 'mine');
  } catch (err) {
    $('#redeem-error').textContent = err.message;
  } finally {
    $('#redeem-submit').disabled = false;
  }
});

async function loadMine() {
  const m = await call('redemption', `/api/guest/${encodeURIComponent(session.uid)}/my-points`);
  $('#orders').innerHTML = table([
    { label: 'Order', get: (r) => r.oid },
    { label: 'Product', get: (r) => r.productName },
    { label: 'Points', num: true, get: (r) => r.pointsUsed },
    { label: 'Cash', num: true, get: (r) => r.cashUsed ?? '' },
    { label: 'Voucher', num: true, get: (r) => r.voucherUsed ?? '' },
    { label: 'Status', html: (r) => `<span class="badge">${esc(r.statusLabel)}</span>` },
    { label: 'Time', get: (r) => r.gmtCreateDisplay || fmtTime(r.gmtCreate) },
  ], m.redemptions, 'No orders yet');
  $('#history').innerHTML = table([
    { label: 'Type', get: (r) => r.type },
    { label: 'Change', num: true, html: (r) => `<span class="${r.pointsChange >= 0 ? 'pos' : 'neg'}">${r.pointsChange > 0 ? '+' : ''}${esc(r.pointsChange)}</span>` },
    { label: 'Order', get: (r) => r.relatedOrderId ?? '' },
    { label: 'Time', get: (r) => r.gmtCreateDisplay || fmtTime(r.gmtCreate) },
  ], m.history, 'No points activity yet');
}

// ---------- admin: generic editor dialog ----------
// fields: [{ name, label, type: 'text'|'number'|'datetime-local'|'radio', required, min, value, options, hint }]
let editSubmit = null;
function openEditor(title, fields, onSubmit, onChange) {
  $('#edit-title').textContent = title;
  $('#edit-error').textContent = '';
  $('#edit-fields').innerHTML = fields.map((f) => {
    if (f.type === 'radio') {
      return `<div class="radio-row" data-field="${f.name}">${f.options.map((o) => `
        <label><input type="radio" name="${f.name}" value="${esc(o.value)}"${String(o.value) === String(f.value) ? ' checked' : ''}> ${esc(o.label)}</label>`).join('')}</div>`;
    }
    const attrs = [`name="${f.name}"`, `type="${f.type || 'text'}"`, f.required ? 'required' : '',
      f.min !== undefined ? `min="${f.min}"` : '', f.type === 'number' ? 'step="1"' : ''].join(' ');
    return `<label data-field="${f.name}">${esc(f.label)}${f.required ? ' *' : ''}
      <input ${attrs} value="${esc(f.value ?? '')}">${f.hint ? `<span class="note">${esc(f.hint)}</span>` : ''}</label>`;
  }).join('');
  editSubmit = onSubmit;
  const form = $('#edit-form');
  form.onchange = onChange ? () => onChange(form) : null;
  if (onChange) onChange(form);
  $('#edit-dialog').showModal();
}
$('#edit-cancel').addEventListener('click', () => $('#edit-dialog').close());
$('#edit-form').addEventListener('submit', async (e) => {
  e.preventDefault();
  $('#edit-error').textContent = '';
  try {
    await editSubmit(e.target);
    $('#edit-dialog').close();
  } catch (err) {
    $('#edit-error').textContent = err.message;
  }
});
const num = (v) => (v === '' || v === undefined ? null : Number(v));
const toInputTime = (t) => (t ? String(t).slice(0, 16) : '');
const fromInputTime = (v) => (v ? (v.length === 16 ? v + ':00' : v) : null);

// ---------- admin: products (UC6) ----------
let productCache = [];
async function loadProducts() {
  productCache = await call('catalog', '/api/admin/products');
  $('#products').innerHTML = table([
    { label: 'PID', get: (r) => r.pid },
    { label: 'Name', get: (r) => r.name },
    { label: 'Points', num: true, get: (r) => r.totalPointsRequired },
    { label: 'Min points', num: true, get: (r) => r.minPointsRequired },
    { label: 'Stock (left / total)', num: true, get: (r) => `${r.remainingStock} / ${r.totalStock}` },
    { label: '', html: (r) => `<div class="row-actions"><button data-edit="${esc(r.pid)}">Edit</button><button class="danger" data-del="${esc(r.pid)}">Delete</button></div>` },
  ], productCache);
}

function productFields(p, isEdit) {
  const fields = [
    { name: 'name', label: 'Product name', required: true, value: p.name },
    { name: 'imageUrl', label: 'Image URL', required: true, value: p.imageUrl },
    { name: 'totalPointsRequired', label: 'Total points required', type: 'number', min: 1, required: true, value: p.totalPointsRequired },
    { name: 'minPointsRequired', label: 'Min points required', type: 'number', min: 1, required: true, value: p.minPointsRequired,
      hint: 'Lowest points allowed with a cash/voucher supplement; equal to the total = points only' },
    { name: 'totalStock', label: 'Total stock', type: 'number', min: 1, required: true, value: p.totalStock },
  ];
  if (isEdit) fields.push({ name: 'remainingStock', label: 'Remaining stock', type: 'number', min: 0, required: true, value: p.remainingStock });
  return fields;
}
function productBody(f, isEdit) {
  const body = { name: f.name.value.trim(), imageUrl: f.imageUrl.value.trim(),
    totalPointsRequired: num(f.totalPointsRequired.value), minPointsRequired: num(f.minPointsRequired.value),
    totalStock: num(f.totalStock.value) };
  if (isEdit) body.remainingStock = num(f.remainingStock.value);
  return body;
}

$('#product-add').addEventListener('click', () => openEditor('Add product', productFields({}, false), async (f) => {
  const pid = await call('catalog', '/api/admin/products', { method: 'POST', body: JSON.stringify(productBody(f, false)) });
  toast(`Created ${pid}`);
  loadProducts();
}));

$('#products').addEventListener('click', async (e) => {
  const edit = e.target.closest('button[data-edit]');
  if (edit) {
    const p = productCache.find((x) => x.pid === edit.dataset.edit);
    openEditor(`Edit ${p.pid}`, productFields(p, true), async (f) => {
      await call('catalog', `/api/admin/products/${encodeURIComponent(p.pid)}`, { method: 'PUT', body: JSON.stringify(productBody(f, true)) });
      toast(`Saved ${p.pid}`);
      loadProducts();
    });
    return;
  }
  const b = e.target.closest('button[data-del]'); if (!b) return;
  if (!confirm(`Delete product ${b.dataset.del}?`)) return;
  try {
    await call('catalog', `/api/admin/products/${encodeURIComponent(b.dataset.del)}`, { method: 'DELETE' });
    toast(`Deleted ${b.dataset.del}`);
    loadProducts();
  } catch (err) { toast(err.message); }
});

// ---------- admin: manual points adjustment (UC5) ----------
let verifiedUid = null;
async function resetAdjust() {
  verifiedUid = null;
  $('#adjust-submit').disabled = true;
  $('#adjust-result').textContent = '';
}
const STATUS_LABEL = { 0: 'Normal', 1: 'Inactive', 2: 'Forbidden' };

$('#verify-form').addEventListener('submit', async (e) => {
  e.preventDefault();
  await resetAdjust();
  const uid = e.target.uid.value.trim();
  const out = $('#verify-result');
  try {
    const u = await call('points', `/api/admin/points/user/${encodeURIComponent(uid)}`);
    const status = STATUS_LABEL[u.status] || 'Unknown';
    if (u.status === 0) {
      verifiedUid = u.uid;
      $('#adjust-submit').disabled = false;
      out.innerHTML = `<span class="ok">✓</span> ${esc(u.uid)} · ${esc(u.name)} · L${esc(u.level)} · ${esc(u.currentPoint)} points · ${esc(status)}`;
    } else {
      out.innerHTML = `<span class="neg">${esc(u.uid)} is ${esc(status)} — points cannot be adjusted.</span>`;
    }
  } catch (err) {
    out.innerHTML = `<span class="neg">${esc(err.message)}</span>`;
  }
});
// Changing the user id invalidates the verification.
$('#verify-form').uid.addEventListener('input', resetAdjust);

$('#adjust-form').addEventListener('submit', async (e) => {
  e.preventDefault();
  if (!verifiedUid) return;
  const f = e.target;
  const out = $('#adjust-result');
  $('#adjust-submit').disabled = true;
  try {
    const msg = await call('points', '/api/admin/points/adjustment', {
      method: 'POST',
      body: JSON.stringify({ uid: verifiedUid, points: Number(f.points.value), reason: f.reason.value.trim() || undefined }),
    });
    out.textContent = msg + ' — waiting for the queue…';
    await new Promise((r) => setTimeout(r, 800));
    const u = await call('points', `/api/admin/points/user/${encodeURIComponent(verifiedUid)}`);
    out.textContent = `${msg}. ${u.uid} (${u.name}) now has ${u.currentPoint} points.`;
  } catch (err) {
    out.textContent = err.message;
  } finally {
    $('#adjust-submit').disabled = !verifiedUid;
  }
});

// ---------- admin: points rules ----------
let ruleCache = [];
const RULE_TYPES = [{ value: 1, label: 'By level' }, { value: 2, label: 'By period' }];
async function loadRules() {
  ruleCache = await call('points', '/api/admin/rules');
  $('#rules').innerHTML = table([
    { label: 'ID', get: (r) => r.prid },
    { label: 'Name', get: (r) => r.name },
    { label: 'Type', get: (r) => (r.type === 1 ? 'By level' : r.type === 2 ? 'By period' : r.type) },
    { label: 'Threshold', num: true, get: (r) => (r.type === 1 ? '—' : r.threshold ?? 'none') },
    { label: 'Ratio %', num: true, get: (r) => r.pointsRatio },
    { label: 'Valid', get: (r) => (r.startTime || r.endTime ? `${fmtTime(r.startTime)} → ${fmtTime(r.endTime)}` : '') },
    { label: 'Description', get: (r) => r.description },
    { label: '', html: (r) => `<div class="row-actions"><button data-edit-rule="${esc(r.prid)}">Edit</button></div>` },
  ], ruleCache);
}

function ruleFields(r) {
  return [
    { name: 'type', label: 'Rule type', type: 'radio', options: RULE_TYPES, value: r.type ?? 1 },
    { name: 'name', label: 'Rule name', required: true, value: r.name },
    { name: 'threshold', label: 'Min order amount threshold', type: 'number', min: 0, value: r.threshold,
      hint: 'Optional: the order must reach this amount for the rule to apply' },
    { name: 'pointsRatio', label: 'Points ratio (%)', type: 'number', min: 1, required: true, value: r.pointsRatio,
      hint: 'order amount × ratio% = points' },
    { name: 'startTime', label: 'Effective start', type: 'datetime-local', value: toInputTime(r.startTime) },
    { name: 'endTime', label: 'Effective end', type: 'datetime-local', value: toInputTime(r.endTime) },
    { name: 'description', label: 'Description', value: r.description },
  ];
}
// Threshold and period only apply to "by period" rules (same as the monolith's form).
function syncRuleFields(form) {
  const byPeriod = form.querySelector('input[name=type]:checked').value === '2';
  ['threshold', 'startTime', 'endTime'].forEach((n) => {
    form.querySelector(`[data-field=${n}]`).classList.toggle('hidden', !byPeriod);
  });
}
function ruleBody(f) {
  const type = Number(f.querySelector('input[name=type]:checked').value);
  return { type, name: f.name.value.trim(), pointsRatio: num(f.pointsRatio.value),
    threshold: type === 2 ? num(f.threshold.value) : null,
    startTime: type === 2 ? fromInputTime(f.startTime.value) : null,
    endTime: type === 2 ? fromInputTime(f.endTime.value) : null,
    description: f.description.value.trim() || null };
}

$('#rule-add').addEventListener('click', () => openEditor('Add points rule', ruleFields({}), async (f) => {
  const prid = await call('points', '/api/admin/rules', { method: 'POST', body: JSON.stringify(ruleBody(f)) });
  toast(`Created ${prid}`);
  loadRules();
}, syncRuleFields));

$('#rules').addEventListener('click', (e) => {
  const b = e.target.closest('button[data-edit-rule]'); if (!b) return;
  const r = ruleCache.find((x) => x.prid === b.dataset.editRule);
  openEditor(`Edit ${r.prid}`, ruleFields(r), async (f) => {
    await call('points', `/api/admin/rules/${encodeURIComponent(r.prid)}`, { method: 'PUT', body: JSON.stringify(ruleBody(f)) });
    toast(`Saved ${r.prid}`);
    loadRules();
  }, syncRuleFields);
});

async function loadUsers() {
  const list = await call('identity', '/api/admin/users');
  $('#users').innerHTML = table([
    { label: 'UID', get: (r) => r.uid },
    { label: 'Name', get: (r) => r.name },
    { label: 'Role', get: (r) => r.roleLabel },
    { label: 'Status', get: (r) => r.statusLabel },
    { label: 'Registered', get: (r) => fmtTime(r.registerTime) },
  ], list);
}

$('#login-form').uid.value = 'guest';
// http://localhost:8081/?portal=admin opens the login page on the admin portal.
if (new URLSearchParams(location.search).get('portal') === 'admin') {
  document.querySelector('.tab[data-portal="admin"]').click();
}
render();
