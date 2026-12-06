import { api } from './api.js';
import { header, field, option, car, today, busy, toast, formData, fuelLabel } from './ui.js';
import { vehicleForm, bindVehicleForm } from './vehicles.js';

export async function booking(root, ctx) {
    const [cars, catalog] = await Promise.all([api.vehicles(), api.catalog()]);
    root.innerHTML = header('Új időpont', 'Szervizidőpont foglalása') + `
        <section class="panel booking-panel">
            <h2>1. Jármű adatai</h2>
            <div class="booking-car-choice">
                ${field('Mentett autó használata (opcionális)', `
                    <select id="vehicle-choice">
                        ${option('', 'Új autó megadása')}
                        ${cars.map(v => option(v.id, car(v))).join('')}
                    </select>`)}
            </div>
            <div id="new-car">${vehicleForm(catalog)}</div>
            <div id="saved-car" class="form-grid" hidden></div>
            <form id="booking" class="form-grid">
                <input type="hidden" name="vehicleId">
                <h3 class="form-section-title">2. Szervizigény</h3>
                ${field('Szolgáltatás *', `<select name="serviceId" required>
                    ${option('', 'Válassz...')}
                    ${catalog.services.map(s => option(s.id, `${s.name} (${s.durationMinutes} perc)`)).join('')}
                </select>`)}
                <div class="wide muted" id="preview">Válassz szolgáltatást</div>
                <div class="wide">${field('Hibaleírás / megjegyzés', '<textarea name="description" placeholder="Írd le a problémát..."></textarea>')}</div>
                <h3 class="form-section-title">3. Időpont kiválasztása</h3>
                ${field('Foglalás dátuma *', `<input name="date" type="date" min="${today()}" required>`)}
                ${field('Kezdési időpont *', '<select name="time" required disabled><option value="">Válassz időpontot</option></select>')}
                <div class="wide"><button class="btn primary" type="submit">Időpont foglalása</button></div>
            </form>
        </section>`;
    const f = root.querySelector('#booking'), el = f.elements;
    const newForm = root.querySelector('.vehicle-form');
    const newPanel = root.querySelector('#new-car');
    const savedPanel = root.querySelector('#saved-car');
    const choice = root.querySelector('#vehicle-choice');
    let mode = 'new';
    let seq = 0;

    function selectMode(next) {
        mode = next;
        newPanel.hidden = next !== 'new';
        savedPanel.hidden = next !== 'saved';
        el.vehicleId.value = choice.value;
        const vehicle = cars.find(v => String(v.id) === choice.value);
        if (vehicle && next === 'saved') {
            const values = [
                ['Autómárka', vehicle.brand], ['Származási ország', vehicle.origin],
                ['Típus', vehicle.model], ['Évjárat', vehicle.year],
                ['Üzemanyag', fuelLabel(vehicle.fuel)], ['Motortípus', vehicle.engine]
            ];
            savedPanel.replaceChildren();
            for (const [label, value] of values) {
                const wrapper = document.createElement('label');
                wrapper.className = 'field';
                wrapper.textContent = label;
                const input = document.createElement('input');
                input.readOnly = true;
                input.value = value ?? '';
                wrapper.append(input);
                savedPanel.append(wrapper);
            }
        }
        preview();
    }

    function preview() {
        const service = catalog.services.find(s => s.id === Number(el.serviceId.value));
        root.querySelector('#preview').textContent = service
            ? `Várható időtartam: ${service.durationMinutes} perc`
            : 'Válassz szolgáltatást';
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

    choice.onchange = () => selectMode(choice.value ? 'saved' : 'new');
    el.serviceId.onchange = slots;
    el.date.onchange = slots;
    f.onsubmit = e => {
        e.preventDefault();
        busy(f.querySelector('button'), async () => {
            const d = formData(f);
            if (!d.time) throw new Error('Válassz szabad időpontot.');
            if (mode === 'new') {
                if (!newForm.reportValidity()) return;
                const vehicle = await saveNewVehicle();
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
    const saveButton = newForm.querySelector('button[type="submit"]');
    saveButton.textContent = 'Autó mentése';
    let pendingSave = null;

    async function saveNewVehicle() {
        if (pendingSave) return pendingSave;
        pendingSave = (async () => {
            const data = formData(newForm);
            const result = await createVehicle();
            const vehicle = {
                ...data,
                ...result,
                id: result.id,
                brand: catalog.brands.find(b => String(b.id) === data.brand)?.name,
                model: catalog.models.find(m => String(m.id) === data.modelId)?.name
            };
            cars.push(vehicle);
            choice.add(new Option(car(vehicle), vehicle.id));
            choice.value = String(vehicle.id);
            selectMode('saved');
            toast('Az új autó elmentve.');
            return vehicle;
        })();
        try {
            return await pendingSave;
        } finally {
            pendingSave = null;
        }
    }

    newForm.onsubmit = event => {
        event.preventDefault();
        busy(saveButton, saveNewVehicle);
    };
    selectMode(mode);
}
