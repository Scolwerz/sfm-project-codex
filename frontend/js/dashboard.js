import { api } from './api.js';
import { header, esc } from './ui.js';
import { ticketRows, bindRows } from './tickets.js';

export async function dashboard(root, ctx) {
    const d = await api.dashboard();
    const customer = ctx.user.role === 'CUSTOMER';
    const stats = customer ? [['Mentett autók', d.vehicles, 'vehicles'], ['Aktív foglalások', d.active, 'bookings', 'active'], ['Lezárt munkák', d.closed, 'bookings', 'closed']] : [['Beérkező ticketek', d.incoming, 'incoming'], ['Aktív munkák', d.active, 'active'], ['Visszaigazolásra vár', d.waiting, 'waiting']];
    root.innerHTML = header(customer ? 'Ügyfél dashboard' : 'Szerelői dashboard', `Üdvözlünk, ${ctx.user.name}!`) + `<div class="grid">${stats.map(([label, n, p, filter]) => `<div class="stat">${esc(label)}<strong>${esc(n)}</strong><button class="btn" data-page="${p}" data-filter="${filter || ''}">Megtekintés</button></div>`).join('')}</div><section class="panel"><h2>${customer ? 'Legutóbbi foglalások' : 'Legújabb beérkező ticketek'}</h2>${ticketRows(d.recent)}</section>`;
    root.querySelectorAll('[data-page]').forEach(b => b.onclick = () => ctx.go(b.dataset.page, b.dataset.filter));
    bindRows(root, ctx);
}

