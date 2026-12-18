const $ = id => document.getElementById(id);

function getSession() {
    try { return JSON.parse(localStorage.getItem('session')); } catch (e) { return null; }
}
function saveSession(s) { localStorage.setItem('session', JSON.stringify(s)); }
function logout() { localStorage.removeItem('session'); location.href = '/index.html'; }

function requireRole(role) {
    const s = getSession();
    if (!s || s.role !== role) { location.href = '/index.html'; return null; }
    if ($('who')) $('who').textContent = s.name + ' (' + s.role + ')';
    return s;
}

function esc(t) {
    const d = document.createElement('div');
    d.textContent = t == null ? '' : t;
    return d.innerHTML;
}

function today() {
    const d = new Date();
    return new Date(d.getTime() - d.getTimezoneOffset() * 60000).toISOString().slice(0, 10);
}

function hms(t) { return t.length === 5 ? t + ':00' : t; }

function toast(msg, ok = true) {
    const el = $('toast');
    el.textContent = msg;
    el.style.background = ok ? '#16a34a' : '#dc2626';
    el.style.display = 'block';
    setTimeout(() => el.style.display = 'none', 3500);
}

async function api(method, url, body) {
    const s = getSession();
    const headers = { 'Content-Type': 'application/json' };
    if (s) headers['Authorization'] = 'Bearer ' + s.token;
    const res = await fetch(url, { method, headers, body: body ? JSON.stringify(body) : undefined });
    if (res.status === 401 && s) { logout(); throw new Error('Session expired, please log in again'); }
    const text = await res.text();
    let data = null;
    try { data = text ? JSON.parse(text) : null; } catch (e) { data = text; }
    if (!res.ok) {
        let msg = 'Request failed (' + res.status + ')';
        if (data && data.message) {
            msg = typeof data.message === 'string' ? data.message : Object.values(data.message).join(', ');
        }
        throw new Error(msg);
    }
    return data;
}