export const esc = v => String(v ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));

export const $ = (id, root = document) => root.querySelector('#' + id);

export const header = (title, sub = '') => `<header class="top"><div><h1>${esc(title)}</h1><div class="muted">${esc(sub)}</div></div></header>`;

export const button = (label, cls = '') => `<button type="button" class="btn ${cls}">${esc(label)}</button>`;

export const field = (label, html) => `<label class="field">${esc(label)}${html}</label>`;

export const option = (v, label) => `<option value="${esc(v)}">${esc(label)}</option>`;

export const empty = (s = 'Nincs megjeleníthető adat.') => `<p class="empty">${esc(s)}</p>`;

export const car = v => `${v.brand} ${v.model} (${v.year})`;

export const dateTime = v => String(v ?? '').replace('T', ' ').slice(0, 16);

export const today = () => {
    const d = new Date();
    return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
};

let timer;
export function toast(message, error = false) {
    const el = $('toast');
    el.className = 'toast' + (error ? ' error' : '');
    el.textContent = message;
    el.hidden = false;
    clearTimeout(timer);
    timer = setTimeout(() => el.hidden = true, 4500);
}

export async function busy(el, fn) {
    if (el.disabled) return;
    el.disabled = true;
    try {
        await fn()
    } catch (e) {
        toast(e.message, true);
        if (e.status === 401 && !['/login.html', '/register.html'].includes(location.pathname)) window.dispatchEvent(new Event('session-expired'));
    } finally {
        el.disabled = false;
    }
}

export const formData = f => Object.fromEntries(new FormData(f));

export const statuses = { PENDING: 'Függőben', ACCEPTED: 'Elfogadva', IN_PROGRESS: 'Folyamatban', AWAITING_CUSTOMER: 'Visszaigazolásra vár', RESOLVED: 'Véglegesen lezárt', CANCELLED: 'Lemondva', COMPLAINT: 'Reklamáció', WAITING_FOR_PARTS: 'Alkatrészre vár' };

export const closed = t => ['RESOLVED', 'CANCELLED'].includes(t.status);

export const badge = s => `<span class="tag ${['RESOLVED', 'AWAITING_CUSTOMER'].includes(s) ? 'done' : ['COMPLAINT', 'CANCELLED'].includes(s) ? 'alert' : ['IN_PROGRESS', 'WAITING_FOR_PARTS'].includes(s) ? 'wait' : 'blue'}">${esc(statuses[s] || s)}</span>`;


export const fuelLabel = value => ({ PETROL: 'Benzin', DIESEL: 'Dízel', HYBRID: 'Hibrid', ELECTRIC: 'Elektromos' })[value] || value || '';

