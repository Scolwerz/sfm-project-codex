import { api } from './api.js';
import { header, field, option, car, today, busy, toast, formData, fuelLabel } from './ui.js';
import { vehicleForm, bindVehicleForm } from './vehicles.js';

export async function booking(root, ctx) {
    const [cars, catalog] = await Promise.all([api.vehicles(), api.catalog()]);
    root.innerHTML = header('Új időpont', 'Szervizidőpont foglalása') + `<section class="panel">
        <h2>Jármű kiválasztása</h2>
        <div class="vehicle-mode filter-row">
            <button type="button" class="btn" data-mode="new">Új autó megadása</button>
            <button type="button" class="btn" data-mode="saved">Mentett autó kiválasztása</button>
        </div>
        <div id="new-car"><p class="muted">Az új autó a foglaláskor az Autóim közé is bekerül.</p>${vehicleForm(catalog)}</div>
        <div id="saved-car">${field('Mentett autó *', `<select name="vehicleId" form="booking" required>${option('', 'Válassz autót')}${cars.map(v => option(v.id, car(v))).join('')}</select>`)}${cars.length ? '' : '<p class="muted">Még nincs mentett autód. Válaszd az új autó megadását.</p>'}</div>
        </section>
        <section class="panel"><h2>Szerviz és időpont</h2><form id="booking" class="form-grid">${field('Szolgáltatás', `<select name="serviceId" required>${option('', 'Válassz szolgáltatást')}${catalog.services.map(s => option(s.id, `${s.name} (${s.durationMinutes} perc)`)).join('')}</select>`)}<div class="wide car-preview" id="preview">Válassz autót és szolgáltatást.</div>${field('Dátum', `<input name="date" type="date" min="${today()}" required>`)}${field('Szabad idősáv', '<select name="time" required disabled><option value="">Válassz dátumot és szolgáltatást</option></select>')}<div class="wide">${field('Hibaleírás (opcionális)', '<textarea name="description"></textarea>')}</div><div class="wide"><button class="btn primary" type="submit">Időpont foglalása</button></div></form></section>`;
    const f = root.querySelector('#booking'), el = f.elements;
    const newForm = root.querySelector('.vehicle-form');
    const newPanel = root.querySelector('#new-car');
    const savedPanel = root.querySelector('#saved-car');
    let mode = cars.length ? 'saved' : 'new';
    let seq = 0;

    function selectMode(next) {
        mode = next;
        newPanel.hidden = next !== 'new';
        savedPanel.hidden = next !== 'saved';
        el.vehicleId.disabled = next !== 'saved';
        root.querySelectorAll('[data-mode]').forEach(button => {
            const selected = button.dataset.mode === next;
            button.classList.toggle('selected', selected);
            button.setAttribute('aria-pressed', String(selected));
        });
        preview();
    }

    function preview() {
        const v = mode === 'saved' ? cars.find(v => String(v.id) === el.vehicleId.value) : null, s = catalog.services.find(s => s.id === Number(el.serviceId.value));
        root.querySelector('#preview').textContent = [mode === 'new' ? 'Új autó megadása' : v ? `${car(v)} · ${v.origin} · ${fuelLabel(v.fuel)} ${v.engine || ''}` : '', s ? `${s.name} – ${s.durationMinutes} perc` : ''].filter(Boolean).join(' | ') || 'Válassz autót és szolgáltatást.';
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
            if (!d.time) throw new Error('Válassz szabad időpontot.');
            if (mode === 'new') {
                if (!newForm.reportValidity()) return;
                const data = formData(newForm);
                const result = await createVehicle();
                const vehicle = {
                    ...data,
                    id: result.id,
                    brand: catalog.brands.find(b => String(b.id) === data.brand)?.name,
                    model: catalog.models.find(m => String(m.id) === data.modelId)?.name
                };
                cars.push(vehicle);
                el.vehicleId.add(new Option(car(vehicle), vehicle.id));
                el.vehicleId.value = String(vehicle.id);
                selectMode('saved');
                toast('Az új autó elmentve.');
                d.vehicleId = vehicle.id;
            }
            if (!d.vehicleId) throw new Error('Válassz autót.');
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
    const createVehicle = bindVehicleForm(newForm, catalog);
    newForm.querySelector('button[type="submit"]').hidden = true;
    newForm.onsubmit = event => {
        event.preventDefault();
        f.requestSubmit();
    };
    root.querySelectorAll('[data-mode]').forEach(button => {
        button.onclick = () => selectMode(button.dataset.mode);
    });
    selectMode(mode);
}
