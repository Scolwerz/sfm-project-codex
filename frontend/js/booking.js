import { api } from './api.js';
import { header, field, option, car, esc, today, busy, toast, formData, fuelLabel } from './ui.js';
import { vehicleForm, bindVehicleForm } from './vehicles.js';

export async function booking(root, ctx) {
    const [cars, catalog] = await Promise.all([api.vehicles(), api.catalog()]);
    root.innerHTML = header('Új időpont', 'Szervizidőpont foglalása') + `<section class="panel"><h2>Jármű kiválasztása</h2><form id="booking" class="form-grid">${field('Mentett autó', `<select name="vehicleId" required>${option('', 'Válassz autót')}${cars.map(v => option(v.id, car(v))).join('')}</select>`)}${field('Szolgáltatás', `<select name="serviceId" required>${option('', 'Válassz szolgáltatást')}${catalog.services.map(s => option(s.id, `${s.name} (${s.durationMinutes} perc)`)).join('')}</select>`)}<div class="wide car-preview" id="preview">Válassz autót és szolgáltatást.</div>${field('Dátum', `<input name="date" type="date" min="${today()}" required>`)}${field('Szabad idősáv', '<select name="time" required disabled><option value="">Válassz dátumot és szolgáltatást</option></select>')}<div class="wide">${field('Hibaleírás (opcionális)', '<textarea name="description"></textarea>')}</div><div class="wide"><button class="btn primary" type="submit">Időpont foglalása</button></div></form></section><section class="panel"><details ${cars.length ? '' : 'open'}><summary>Új autó hozzáadása a foglaláshoz</summary>${vehicleForm(catalog)}</details></section>`;
    const f = root.querySelector('#booking'), el = f.elements;
    let seq = 0;
    function preview() {
        const v = cars.find(v => v.id === Number(el.vehicleId.value)), s = catalog.services.find(s => s.id === Number(el.serviceId.value));
        root.querySelector('#preview').textContent = [v ? `${car(v)} · ${v.origin} · ${fuelLabel(v.fuel)} ${v.engine || ''}` : '', s ? `${s.name} – ${s.durationMinutes} perc` : ''].filter(Boolean).join(' | ') || 'Válassz autót és szolgáltatást.';
    }

    async function slots() {
        preview();
        const n = ++seq;
        el.time.disabled = true;
        el.time.innerHTML = option('', 'Betöltés…');
        if (!el.date.value || !el.serviceId.value) {
            el.time.innerHTML = option('', 'Válassz dátumot és szolgáltatást');
            return;
        }
        try {
            const times = await api.availability(el.serviceId.value, el.date.value);
            if (n !== seq) return;
            el.time.innerHTML = option('', times.length ? 'Válassz idősávot' : 'Nincs szabad időpont') + times.map(t => option(t, t)).join('');
            el.time.disabled = !times.length;
        } catch (e) {
            if (n === seq) {
                el.time.innerHTML = option('', 'Nem sikerült betölteni');
                toast(e.message, true);
                if (e.status === 401) window.dispatchEvent(new Event('session-expired'));
            }
        }
    }

    el.vehicleId.onchange = preview;
    el.serviceId.onchange = slots;
    el.date.onchange = slots;
    f.onsubmit = e => {
        e.preventDefault();
        busy(f.querySelector('button'), async () => {
            const d = formData(f);
            if (!d.time || !d.vehicleId) throw new Error('Válassz autót és szabad időpontot.');
            try {
                await api.book({ vehicleId: Number(d.vehicleId), serviceId: Number(d.serviceId), startAt: `${d.date}T${d.time}`, description: d.description });
                toast('Foglalás rögzítve.');
                await ctx.go('bookings');
            } catch (e) {
                if (e.status === 409) await slots();
                throw e;
            }
        });
    };
    bindVehicleForm(root.querySelector('.vehicle-form'), catalog, async id => {
        const list = await api.vehicles();
        cars.splice(0, cars.length, ...list);
        el.vehicleId.innerHTML = option('', 'Válassz autót') + cars.map(v => option(v.id, car(v))).join('');
        el.vehicleId.value = String(id);
        preview();
        root.querySelector('details').open = false;
        root.querySelector('.vehicle-form').reset();
        root.querySelector('.vehicle-form').elements.brand.dispatchEvent(new Event('change'));
    });
}

