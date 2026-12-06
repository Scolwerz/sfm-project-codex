import { readRoute, routeUrl, navigate } from './routes.js';
import { api } from './api.js';
import { auth, profile } from './auth.js';
import { vehicles } from './vehicles.js';
import { booking } from './booking.js';
import { myTickets, staffTickets, detail } from './tickets.js';
import { dashboard } from './dashboard.js';
import { esc, toast, busy } from './ui.js';

const app = document.querySelector('#app');
const route = readRoute();
let bookingFilter = route.filter;
let user = null, page = route.page, ticketId = route.id, previous = route.from, version = 0;

const customerNav = [['overview', 'Áttekintés'], ['booking', 'Új időpont'], ['vehicles', 'Autóim'], ['bookings', 'Foglalásaim'], ['profile', 'Profil']];
const staffNav = [['overview', 'Áttekintés'], ['incoming', 'Beérkező ticketek'], ['active', 'Aktív munkák'], ['waiting', 'Visszaigazolásra vár'], ['all', 'Összes ticket'], ['resolved', 'Véglegesen lezárt'], ['calendar', 'Időpontok'], ['profile', 'Profil']];

const pages = { overview: dashboard, booking, vehicles, bookings: myTickets, profile, calendar: (r, c) => staffTickets(r, c, 'calendar'), detail: (r, c) => detail(r, c, ticketId), ...Object.fromEntries(['incoming', 'active', 'waiting', 'all', 'resolved'].map(p => [p, (r, c) => staffTickets(r, c, p)])) };

function login(u) {
    user = u;
    if (['login', 'register'].includes(page) || location.pathname === '/' || location.pathname === '/index.html') {
        navigate('overview', {}, true);
        return;
    }
    return render();
}

function signedOut() {
    version++;
    user = null;
    if (!['login', 'register'].includes(page)) {
        navigate('login', {}, true);
        return;
    }
    auth(app, login, page === 'register');
}

const ctx = {    
get user() {
        return user
    }, get bookingFilter() {
        return bookingFilter
    }, setBookingFilter(k) {
        bookingFilter = k;
        history.replaceState(null, '', routeUrl('bookings', { filter: k }));
    }, go(p, id) {
        if (p === 'bookings') return navigate(p, { filter: id || 'all' });
        if (p === 'detail') return navigate(p, { id, from: page, filter: bookingFilter });
        return navigate(p);
    }, back() {
        return ctx.go(previous, previous === 'bookings' ? bookingFilter : undefined);
    }, refresh: () => render(), updateUser(u) {
        user = u;
        const label = app.querySelector('#user-name');
        if (label) label.textContent = u.name;
    }
};

async function render() {
    const token = ++version;
    if (!user) {
        signedOut();
        return;
    }
    const nav = user.role === 'CUSTOMER' ? customerNav : staffNav;
    if ((page !== 'detail' && !nav.some(([p]) => p === page)) || (page === 'detail' && !ticketId)) {
        navigate('overview', {}, true);
        return;
    }
    app.innerHTML = `<div class="app"><aside class="sidebar"><div class="brand">Auto<span>Care</span></div><nav>${nav.map(([p, l]) => `<button class="nav ${(page === p || (page === 'detail' && previous === p)) ? 'active' : ''}" data-nav="${p}">${l}</button>`).join('')}</nav><div class="side-bottom"><strong id="user-name">${esc(user.name)}</strong><p>${user.role === 'CUSTOMER' ? 'Ügyfél' : user.role === 'ADMIN' ? 'Adminisztrátor' : 'Autószerelő'}</p><button class="btn" id="logout">Kijelentkezés</button></div></aside><main class="content"><p class="empty">Betöltés…</p></main></div>`;
    app.querySelectorAll('[data-nav]').forEach(b => b.onclick = () => ctx.go(b.dataset.nav));
    app.querySelector('#logout').onclick = e => busy(e.currentTarget, async () => {
        await api.logout();
        navigate('login', {}, true);
    });
    const main = app.querySelector('main');
    try {
        await pages[page](main, ctx);
    } catch (e) {
        if (token !== version) return;
        if (e.status === 401) {
            signedOut();
            return;
        }
        main.innerHTML = `<div class="error" role="alert">${esc(e.message)}</div><button class="btn" id="retry">Újrapróbálkozás</button>`;
        main.querySelector('#retry').onclick = () => render();
    }
}

window.addEventListener('session-expired', () => {
    signedOut();
    toast('A munkamenet lejárt.', true);
});

try {
    await login(await api.me());
} catch (e) {
    signedOut();
    if (e.status !== 401) toast('A backend nem érhető el: ' + e.message, true);
}

