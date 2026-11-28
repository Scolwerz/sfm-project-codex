import { api } from './api.js';
import { header, esc, car, dateTime, badge, empty, closed, busy, toast, statuses, fuelLabel, option } from './ui.js';

export function ticketRows(list) {
    return list.map(t => `<div class="item"><div><b>#${t.id} · ${esc(car(t.vehicle))}</b><div class="muted">${esc(t.service.name)} · ${esc(dateTime(t.startAt))} · ${t.service.durationMinutes} perc</div><div class="muted">${esc(t.customer.name)}</div>${badge(t.status)}</div><button class="btn primary" data-ticket="${t.id}">Részletek megtekintése</button></div>`).join('') || empty('Nincs ticket.');
}

export function bindRows(root, ctx) {
    root.querySelectorAll('[data-ticket]').forEach(b => b.onclick = () => ctx.go('detail', Number(b.dataset.ticket)));
}

export const groups = { incoming: t => t.status === 'PENDING', active: t => ['ACCEPTED', 'IN_PROGRESS', 'COMPLAINT', 'WAITING_FOR_PARTS'].includes(t.status), waiting: t => t.status === 'AWAITING_CUSTOMER', resolved: t => t.status === 'RESOLVED', calendar: t => !closed(t), all: t => true };

const titles = { incoming: 'Beérkező ticketek', active: 'Aktív munkák', waiting: 'Visszaigazolásra vár', resolved: 'Véglegesen lezárt', calendar: 'Időpontok', all: 'Összes ticket' };

export async function staffTickets(root, ctx, page) {
    const list = (await api.tickets()).filter(groups[page]);
    if (page === 'calendar') list.sort((a, b) => a.startAt.localeCompare(b.startAt));
    root.innerHTML = header(titles[page], 'Szerelői munkakezelés') + `<section class="panel"><div class="toolbar"><h2>Ticketek (${list.length})</h2><input class="ticket-search" aria-label="Ticket keresése" placeholder="Ticket, ügyfél, autó…"></div><div id="results"></div></section>`;
    const search = root.querySelector('input'), results = root.querySelector('#results');
    function draw() {
        const q = search.value.toLocaleLowerCase('hu');
        results.innerHTML = ticketRows(list.filter(t => [t.id, car(t.vehicle), t.customer.name, t.customer.email, t.service.name, statuses[t.status], t.startAt].some(v => String(v).toLocaleLowerCase('hu').includes(q))));
        bindRows(results, ctx);
    }
    search.oninput = draw;
    draw();
}

export async function myTickets(root, ctx) {
    const list = await api.mine();
    const categories = {
        all: () => true,
        active: ticket => !closed(ticket),
        closed: closed
    };
    const labels = { all: 'Összes', active: 'Folyamatban lévő', closed: 'Lezárt' };
    const initial = ctx.bookingFilter || 'all';
    let category = categories[initial] ? initial : 'all';
    let status = statuses[initial] ? initial : '';

    root.innerHTML = header('Foglalásaim', 'Szervizfoglalások nyomon követése') + `
        <section class="panel">
            <div class="filter-row">
                ${Object.entries(categories).map(([key, predicate]) => `
                    <button class="btn" data-filter="${key}">
                        ${labels[key]} (${list.filter(predicate).length})
                    </button>`).join('')}
            </div>
            <label class="field status-filter">Szűrés státusz szerint
                <select id="status-filter">
                    ${option('', 'Minden státusz')}
                    ${Object.entries(statuses).map(([key, label]) => option(key, label)).join('')}
                </select>
            </label>
            <div id="results"></div>
        </section>`;
    const select = root.querySelector('#status-filter');
    select.value = status;

    function draw() {
        ctx.setBookingFilter(status || category);
        root.querySelectorAll('[data-filter]').forEach(button => {
            button.classList.toggle('selected', button.dataset.filter === category);
        });
        const results = root.querySelector('#results');
        results.innerHTML = ticketRows(list.filter(ticket =>
            categories[category](ticket) && (!status || ticket.status === status)
        ));
        bindRows(results, ctx);
    }

    root.querySelectorAll('[data-filter]').forEach(button => {
        button.onclick = () => {
            category = button.dataset.filter;
            status = '';
            select.value = '';
            draw();
        };
    });
    select.onchange = () => {
        status = select.value;
        if (status) category = 'all';
        draw();
    };
    draw();
}

export function allowedActions(t, user) {
    if (user.role === 'CUSTOMER') {
        if (t.status === 'PENDING') return [['cancel', 'Lemondás', 'danger']];
        if (t.status === 'AWAITING_CUSTOMER') return [['approve', 'Minden rendben', 'success'], ['reject', 'Problémám van', 'danger']];
        return [];
    }
    if (t.status === 'PENDING') return [['ACCEPTED', 'Ticket elfogadása', 'primary']];
    if (t.mechanic?.id !== user.id) return [];
    return ({ ACCEPTED: [['PENDING', 'Leadás', ''], ['IN_PROGRESS', 'Munka indítása', 'primary']], IN_PROGRESS: [['WAITING_FOR_PARTS', 'Alkatrészre vár', ''], ['AWAITING_CUSTOMER', 'Jegy lezárása', 'success']], COMPLAINT: [['IN_PROGRESS', 'Munka folytatása', 'primary']], WAITING_FOR_PARTS: [['IN_PROGRESS', 'Munka folytatása', 'primary']] })[t.status] || [];
}

export async function detail(root, ctx, id) {
    const t = await api.ticket(id);
    const v = t.vehicle;
    const fields = [['Ügyfél', t.customer.name], ['E-mail', t.customer.email], ['Jármű', car(v)], ['Származás', v.origin], ['Üzemanyag / motor', [fuelLabel(v.fuel), v.engine].filter(Boolean).join(' / ')], ['Rendszám', v.licensePlate], ['Szolgáltatás', t.service.name], ['Időtartam', `${t.service.durationMinutes} perc`], ['Kezdés', dateTime(t.startAt)], ['Befejezés (tervezett)', dateTime(t.endAt)], ['Szerelő', t.mechanic?.name || 'Nincs hozzárendelve'], ['Hibaleírás', t.description || 'Nincs megadva']];
    root.innerHTML = header(`Ticket #${t.id}`, 'Részletes adatok') + `<section class="panel"><div class="toolbar"><button class="btn" id="back">Vissza</button>${badge(t.status)}</div><div class="detail-grid" style="margin-top:18px">${fields.map(([k, v]) => `<div class="detail-box"><div class="muted">${esc(k)}</div><strong>${esc(v || '–')}</strong></div>`).join('')}</div>${t.status === 'AWAITING_CUSTOMER' && ctx.user.role === 'CUSTOMER' ? '<div class="notice">A szerelő befejezte a munkát. Kérjük, igazold vissza az eredményt.</div>' : ''}<div class="detail-actions">${allowedActions(t, ctx.user).map(([a, l, c]) => `<button class="btn ${c}" data-action="${a}">${l}</button>`).join('')}</div></section>`;
    root.querySelector('#back').onclick = () => ctx.back();
    root.querySelectorAll('[data-action]').forEach(b => b.onclick = () => {
        busy(b, async () => {
            const a = b.dataset.action;
            try {
                if (a === 'cancel') await api.cancel(id);
                else if (a === 'approve' || a === 'reject') await api.confirm(id, a === 'approve');
                else await api.status(id, a);
                toast(a === 'reject' ? 'Reklamáció rögzítve.' : 'Ticket frissítve.');
                await ctx.refresh();
            } catch (e) {
                if (e.status === 409) await ctx.refresh();
                throw e;
            }
        });
    });
}
