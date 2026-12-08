/**
 * sfp餐馆 · 云端厨房服务
 * 零依赖，单文件。数据落在 JSON 文件里，重启不丢（同一沙箱内）。
 *
 * 设计原则：服务端是唯一真相。客户端只做乐观更新，2 秒轮询拉取增量事件。
 */
const http = require('http');
const fs = require('fs');
const path = require('path');
const os = require('os');

const PORT = Number(process.env.PORT || 3000);
const HOST = '0.0.0.0';

// ---------- 存储 ----------
function pickDataDir() {
  const candidates = [
    process.env.DATA_DIR,
    path.join(__dirname, 'data'),
    path.join(os.tmpdir(), 'chef-foodie-data')
  ].filter(Boolean);
  for (const dir of candidates) {
    try {
      fs.mkdirSync(dir, { recursive: true });
      fs.accessSync(dir, fs.constants.W_OK);
      return dir;
    } catch (e) { /* try next */ }
  }
  return os.tmpdir();
}

const DATA_DIR = pickDataDir();
const DATA_FILE = path.join(DATA_DIR, 'kitchens.json');
// 菜品照片（开发模式下的云端配图）
const PHOTO_DIR = path.join(DATA_DIR, 'photos');
try { fs.mkdirSync(PHOTO_DIR, { recursive: true }); } catch (e) { console.error('photodir', e.message); }
const PHOTO_MAX_BYTES = 1_200_000;

let db = { kitchens: {} };
try {
  if (fs.existsSync(DATA_FILE)) {
    db = JSON.parse(fs.readFileSync(DATA_FILE, 'utf8'));
    if (!db.kitchens) db.kitchens = {};
  }
} catch (e) {
  console.error('load data failed', e.message);
}

let saveTimer = null;
function save() {
  if (saveTimer) return;
  saveTimer = setTimeout(() => {
    saveTimer = null;
    try {
      fs.writeFileSync(DATA_FILE, JSON.stringify(db));
    } catch (e) {
      console.error('save failed', e.message);
    }
  }, 250);
}

// ---------- 工具 ----------
const ALPHABET = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';
function newCode() {
  let out = '';
  for (let i = 0; i < 6; i++) out += ALPHABET[Math.floor(Math.random() * ALPHABET.length)];
  return out;
}
function nowMs() { return Date.now(); }
function emptyKitchen(code, chefName) {
  return {
    code,
    chefName: chefName || '厨神',
    isOpen: true,
    dishes: [],
    orders: [],
    pantry: emptyPantry(),
    events: [],
    rev: 0,
    createdAt: nowMs()
  };
}
function emptyPantry() {
  return { items: [], updatedAt: 0, updatedBy: '', ping: null };
}

/** 老数据没有 pantry 字段，读的时候补一个空壳，别让客户端拿到 undefined */
function pantryOf(k) {
  if (!k.pantry || !Array.isArray(k.pantry.items)) k.pantry = emptyPantry();
  return k.pantry;
}

const STOCKS = ['ENOUGH', 'LOW', 'OUT'];

/** 客户端推上来的食材清单统一过一遍：限长、限条数、字段兜底 */
function normalizePantry(p, ping) {
  return {
    items: (Array.isArray(p.items) ? p.items : [])
      .slice(0, 60)
      .map((it) => ({
        id: String(it.id || ('i' + Math.random().toString(36).slice(2, 9))).slice(0, 24),
        name: String(it.name || '').trim().slice(0, 16),
        note: String(it.note || '').slice(0, 24),
        stock: STOCKS.includes(it.stock) ? it.stock : 'ENOUGH',
        updatedAt: Number(it.updatedAt) || nowMs()
      }))
      .filter((it) => it.name),
    updatedAt: Number(p.updatedAt) || nowMs(),
    updatedBy: String(p.updatedBy || '').slice(0, 12),
    // 提醒记录保留原样：吃货那边还要显示「什么时候催过」
    ping: ping || null
  };
}

function bump(k, type, orderId) {
  k.rev += 1;
  k.events.push({ type, orderId: orderId || null, at: nowMs(), rev: k.rev });
  if (k.events.length > 300) k.events = k.events.slice(-300);
  save();
}

function send(res, status, obj) {
  const body = JSON.stringify(obj);
  res.writeHead(status, {
    'Content-Type': 'application/json; charset=utf-8',
    'Cache-Control': 'no-store',
    'Access-Control-Allow-Origin': '*',
    'Access-Control-Allow-Headers': 'content-type',
    'Access-Control-Allow-Methods': 'GET,POST,DELETE,OPTIONS'
  });
  res.end(body);
}

function readBody(req) {
  return new Promise((resolve) => {
    let raw = '';
    req.on('data', (c) => {
      raw += c;
      if (raw.length > 2_000_000) req.destroy();
    });
    req.on('end', () => {
      if (!raw) return resolve({});
      try { resolve(JSON.parse(raw)); } catch (e) { resolve({}); }
    });
  });
}

function publicKitchen(k) {
  return { code: k.code, chefName: k.chefName, isOpen: k.isOpen };
}

// ---------- 路由 ----------
const server = http.createServer(async (req, res) => {
  const url = new URL(req.url, 'http://localhost');
  const parts = url.pathname.split('/').filter(Boolean);

  if (req.method === 'OPTIONS') return send(res, 204, {});

  // 健康检查
  if (url.pathname === '/api/health') {
    return send(res, 200, { ok: true, kitchens: Object.keys(db.kitchens).length, now: nowMs() });
  }

  // 落地页
  if (url.pathname === '/' && req.method === 'GET') {
    res.writeHead(200, { 'Content-Type': 'text/html; charset=utf-8' });
    return res.end(landing());
  }

  // GET /api/photos/:file —— 菜品照片（开发模式下上传的）
  if (parts[0] === 'api' && parts[1] === 'photos' && parts[2] && req.method === 'GET') {
    const name = String(parts[2]).replace(/[^A-Za-z0-9._-]/g, '');
    const file = path.join(PHOTO_DIR, name);
    if (!name || !file.startsWith(PHOTO_DIR) || !fs.existsSync(file)) {
      return send(res, 404, { ok: false, error: 'photo_not_found' });
    }
    res.writeHead(200, {
      'Content-Type': 'image/jpeg',
      'Cache-Control': 'public, max-age=31536000, immutable'
    });
    return fs.createReadStream(file).pipe(res);
  }

  // POST /api/kitchen —— 开一间厨房
  if (url.pathname === '/api/kitchen' && req.method === 'POST') {
    const body = await readBody(req);
    let code = (body.code || '').toUpperCase().replace(/[^A-Z0-9]/g, '').slice(0, 6);
    if (code.length !== 6) {
      let tries = 0;
      do { code = newCode(); tries++; } while (db.kitchens[code] && tries < 50);
    }
    if (db.kitchens[code]) return send(res, 409, { ok: false, error: 'code_taken' });
    db.kitchens[code] = emptyKitchen(code, body.chefName);
    save();
    return send(res, 200, { ok: true, code, kitchen: publicKitchen(db.kitchens[code]) });
  }

  // /api/kitchen/:code/...
  if (parts[0] === 'api' && parts[1] === 'kitchen' && parts[2]) {
    const code = parts[2].toUpperCase();
    const k = db.kitchens[code];
    if (!k) return send(res, 404, { ok: false, error: 'kitchen_not_found' });

    // GET /api/kitchen/:code?since=n
    if (parts.length === 3 && req.method === 'GET') {
      const since = Number(url.searchParams.get('since') || 0);
      return send(res, 200, {
        ok: true,
        rev: k.rev,
        kitchen: publicKitchen(k),
        dishes: k.dishes,
        orders: k.orders,
        pantry: pantryOf(k),
        events: k.events.filter((e) => e.rev > since)
      });
    }

    // POST /api/kitchen/:code/dish  {dish}
    if (parts[3] === 'dish' && parts.length === 4 && req.method === 'POST') {
      const body = await readBody(req);
      const d = body.dish;
      if (!d || !d.id) return send(res, 400, { ok: false, error: 'bad_dish' });
      const i = k.dishes.findIndex((x) => x.id === d.id);
      if (i >= 0) k.dishes[i] = d; else k.dishes.push(d);
      bump(k, 'menu_changed');
      return send(res, 200, { ok: true, rev: k.rev });
    }

    // POST /api/kitchen/:code/dish/:id/delete
    if (parts[3] === 'dish' && parts[5] === 'delete' && req.method === 'POST') {
      k.dishes = k.dishes.filter((x) => x.id !== parts[4]);
      bump(k, 'menu_changed');
      return send(res, 200, { ok: true, rev: k.rev });
    }

    // POST /api/kitchen/:code/photo  {data: base64 jpeg}  —— 开发模式下的云端配图
    if (parts[3] === 'photo' && parts.length === 4 && req.method === 'POST') {
      const body = await readBody(req);
      const raw = String(body.data || '');
      if (!raw) return send(res, 400, { ok: false, error: 'empty_photo' });
      let buf;
      try { buf = Buffer.from(raw, 'base64'); } catch (e) { buf = null; }
      if (!buf || buf.length < 200) return send(res, 400, { ok: false, error: 'bad_photo' });
      if (buf.length > PHOTO_MAX_BYTES) return send(res, 413, { ok: false, error: 'photo_too_large' });
      const file = 'p' + nowMs().toString(36) + Math.random().toString(36).slice(2, 8) + '.jpg';
      try {
        fs.writeFileSync(path.join(PHOTO_DIR, file), buf);
      } catch (e) {
        return send(res, 500, { ok: false, error: 'write_failed' });
      }
      return send(res, 200, { ok: true, path: '/api/photos/' + file, bytes: buf.length });
    }

    // POST /api/kitchen/:code/order  {order}
    if (parts[3] === 'order' && parts.length === 4 && req.method === 'POST') {
      const body = await readBody(req);
      const o = body.order;
      if (!o || !Array.isArray(o.items) || o.items.length === 0) {
        return send(res, 400, { ok: false, error: 'bad_order' });
      }
      if (k.orders.some((x) => x.id === o.id)) {
        return send(res, 200, { ok: true, rev: k.rev, duplicate: true });
      }
      k.orders.push({
        id: o.id || ('o' + nowMs().toString(36)),
        items: o.items,
        note: o.note || '',
        total: Number(o.total || 0),
        status: 'PENDING',
        rejectReason: null,
        createdAt: o.createdAt || nowMs(),
        fromName: o.fromName || '吃货',
        handledAt: null
      });
      bump(k, 'new_order', o.id);
      return send(res, 200, { ok: true, rev: k.rev, id: o.id });
    }

    // POST /api/kitchen/:code/order/:id/delete  —— 开发模式下删单，另一端收到事件后一起删
    if (parts[3] === 'order' && parts[5] === 'delete' && req.method === 'POST') {
      const id = parts[4];
      const before = k.orders.length;
      k.orders = k.orders.filter((x) => x.id !== id);
      if (k.orders.length === before) {
        return send(res, 404, { ok: false, error: 'order_not_found' });
      }
      bump(k, 'order_deleted', id);
      return send(res, 200, { ok: true, rev: k.rev });
    }

    // POST /api/kitchen/:code/order/:id/:action
    if (parts[3] === 'order' && parts[5] && req.method === 'POST') {
      const id = parts[4];
      const action = parts[5];
      const o = k.orders.find((x) => x.id === id);
      if (!o) return send(res, 404, { ok: false, error: 'order_not_found' });
      const body = await readBody(req);
      if (action === 'accept') {
        o.status = 'ACCEPTED';
        o.handledAt = nowMs();
        bump(k, 'accepted', id);
      } else if (action === 'reject') {
        o.status = 'REJECTED';
        o.rejectReason = (body.reason || '今天做不了这道菜').slice(0, 40);
        o.handledAt = nowMs();
        bump(k, 'rejected', id);
      } else if (action === 'done') {
        o.status = 'DONE';
        bump(k, 'done', id);
      } else if (action === 'review') {
        if (o.status !== 'DONE') return send(res, 409, { ok: false, error: 'not_done' });
        const stars = Math.max(1, Math.min(5, Number(body.stars) || 5));
        o.stars = stars;
        o.reviewText = String(body.text || '').slice(0, 60);
        o.reviewedAt = nowMs();
        bump(k, 'reviewed', id);
      } else {
        return send(res, 400, { ok: false, error: 'bad_action' });
      }
      return send(res, 200, { ok: true, rev: k.rev });
    }

    // POST /api/kitchen/:code/pantry  {pantry}  —— 厨师更新今天的食材
    if (parts[3] === 'pantry' && parts.length === 4 && req.method === 'POST') {
      const body = await readBody(req);
      const p = body.pantry;
      if (!p || !Array.isArray(p.items)) return send(res, 400, { ok: false, error: 'bad_pantry' });
      k.pantry = normalizePantry(p, pantryOf(k).ping);
      bump(k, 'pantry_changed');
      return send(res, 200, { ok: true, rev: k.rev });
    }

    // POST /api/kitchen/:code/sync  {kitchen, dishes, pantry}
    // 开发模式下的「同步」：本机为准，整包覆盖菜单与食材，一次推进一个 rev
    if (parts[3] === 'sync' && parts.length === 4 && req.method === 'POST') {
      const body = await readBody(req);
      if (Array.isArray(body.dishes)) {
        k.dishes = body.dishes
          .slice(0, 200)
          .filter((d) => d && d.id && d.name)
          .map((d) => ({
            id: String(d.id),
            name: String(d.name).slice(0, 20),
            price: Math.max(0, Number(d.price) || 0),
            category: String(d.category || '其他').slice(0, 8),
            desc: String(d.desc || '').slice(0, 120),
            minutes: Math.max(1, Math.min(600, Number(d.minutes) || 15)),
            art: Number(d.art) || 0,
            photo: typeof d.photo === 'string' && d.photo.startsWith('http') ? d.photo : null,
            available: d.available !== false
          }));
      }
      if (body.pantry && Array.isArray(body.pantry.items)) {
        k.pantry = normalizePantry(body.pantry, pantryOf(k).ping);
      }
      if (body.kitchen) {
        if (typeof body.kitchen.isOpen === 'boolean') k.isOpen = body.kitchen.isOpen;
        if (typeof body.kitchen.chefName === 'string' && body.kitchen.chefName.trim()) {
          k.chefName = body.kitchen.chefName.trim().slice(0, 12);
        }
      }
      bump(k, 'menu_changed');
      return send(res, 200, { ok: true, rev: k.rev, dishes: k.dishes.length });
    }

    // POST /api/kitchen/:code/pantry/ping  {by, note}  —— 吃货提醒更新食材
    if (parts[3] === 'pantry' && parts[4] === 'ping' && req.method === 'POST') {
      const body = await readBody(req);
      const p = pantryOf(k);
      p.ping = {
        at: nowMs(),
        by: String(body.by || '吃货').slice(0, 12),
        note: String(body.note || '').slice(0, 30)
      };
      bump(k, 'pantry_ping');
      return send(res, 200, { ok: true, rev: k.rev });
    }

    // POST /api/kitchen/:code/open  {isOpen, chefName}
    if (parts[3] === 'open' && req.method === 'POST') {
      const body = await readBody(req);
      if (typeof body.isOpen === 'boolean') k.isOpen = body.isOpen;
      if (typeof body.chefName === 'string' && body.chefName.trim()) k.chefName = body.chefName.trim().slice(0, 12);
      bump(k, 'kitchen_changed');
      return send(res, 200, { ok: true, rev: k.rev });
    }
  }

  send(res, 404, { ok: false, error: 'not_found' });
});

function landing() {
  return `<!DOCTYPE html><html lang="zh-CN"><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<title>sfp餐馆 · 云端厨房</title>
<style>
*{box-sizing:border-box}body{margin:0;min-height:100vh;display:grid;place-items:center;
font-family:-apple-system,"PingFang SC","Noto Sans SC",sans-serif;
background:linear-gradient(160deg,#FFF8F1,#FFE9D6);color:#2B1D16}
.card{background:#fff;border-radius:26px;padding:38px 40px;max-width:440px;
box-shadow:0 18px 50px rgba(43,29,22,.10);text-align:center}
.dot{width:10px;height:10px;border-radius:50%;background:#3F8F5B;display:inline-block;margin-right:8px}
h1{font-size:26px;margin:0 0 8px}p{color:#6B5548;font-size:14px;line-height:1.7;margin:6px 0}
code{background:#FDF0E5;padding:2px 7px;border-radius:6px;font-size:13px;color:#C13F1B}
.tag{display:inline-block;background:#E9F3EC;color:#3F8F5B;border-radius:100px;
padding:5px 12px;font-size:12px;font-weight:600;margin-bottom:18px}
</style></head><body><div class="card">
<div class="tag"><span class="dot"></span>服务运行中</div>
<h1>sfp餐馆 · 云端厨房</h1>
<p>这是两台手机之间的点单通道。</p>
<p>厨房数据、菜单、订单都通过这里同步。</p>
<p style="margin-top:16px;font-size:12px;color:#A28C7D">接口 <code>/api/health</code></p>
</div></body></html>`;
}

server.listen(PORT, HOST, () => {
  console.log(`chef-foodie server listening on ${HOST}:${PORT}, data=${DATA_FILE}`);
});
