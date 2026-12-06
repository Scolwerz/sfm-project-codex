import { navigate } from './routes.js';
import { api } from './api.js';
import { field, esc, busy, formData, toast, header } from './ui.js';

export function auth(root, onLogin, register = false) {
    root.innerHTML = `<div class="auth-wrap"><section class="auth-card"><div class="brand">Auto<span>Care</span></div><h1>${register ? 'Regisztráció' : 'Bejelentkezés'}</h1><p class="muted">Autószerviz időpontfoglaló és munkakezelő rendszer</p><div class="auth-tabs"><button class="btn ${!register ? 'primary' : ''}" data-mode="login">Bejelentkezés</button><button class="btn ${register ? 'primary' : ''}" data-mode="register">Regisztráció</button></div><form>${register ? field('Teljes név', '<input name="name" required autocomplete="name">') : ''}${field('E-mail', `<input name="email" ${register ? 'type="email"' : 'type="text"'} required autocomplete="username">`)}${field('Jelszó', `<input name="password" type="password" required ${register ? 'minlength="8"' : ''} autocomplete="${register ? 'new-password' : 'current-password'}">`)}<button class="btn primary" type="submit">${register ? 'Fiók létrehozása' : 'Belépés'}</button></form></section></div>`;
    root.querySelectorAll('[data-mode]').forEach(b => b.onclick = () => navigate(b.dataset.mode));
    const f = root.querySelector('form');
    f.onsubmit = e => {
        e.preventDefault();
        busy(f.querySelector('[type=submit]'), async () => onLogin(await (register ? api.register : api.login)(formData(f))));
    };
}

export function profile(root, ctx) {
    root.innerHTML = header('Profil', 'Személyes adatok módosítása') + `<section class="panel"><form class="form-grid">${field('Név', `<input name="name" required value="${esc(ctx.user.name)}">`)}${field('E-mail', `<input readonly value="${esc(ctx.user.email)}">`)}${field('Új jelszó (opcionális)', '<input name="password" type="password" minlength="8" autocomplete="new-password">')}<div class="wide"><button class="btn primary">Mentés</button></div></form></section>`;
    const f = root.querySelector('form');
    f.onsubmit = e => {
        e.preventDefault();
        busy(f.querySelector('button'), async () => {
            const data = formData(f);
            if (!data.password) delete data.password;
            ctx.updateUser(await api.profile(data));
            toast('Profil mentve.');
            f.elements.password.value = '';
        });
    };
}

