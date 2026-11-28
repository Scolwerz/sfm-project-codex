import { api } from './api.js';
import { esc, field, option, header, car, empty, busy, formData, toast, fuelLabel } from './ui.js';

export function vehicleForm(catalog) {
    return `<form class="form-grid vehicle-form">${field('Márka *', '<select name="brand" required>' + option('', 'Válassz márkát') + catalog.brands.map(b => option(b.id, b.name)).join('') + '</select>')}${field('Származás', '<input name="origin" readonly>')}${field('Típus *', '<select name="modelId" required disabled><option value="">Válassz márkát</option></select>')}${field('Évjárat *', `<select name="year" required>${option('', 'Válassz évjáratot')}${Array.from({ length: 17 }, (_, i) => option(2026 - i, 2026 - i)).join('')}</select>`)}${field('Üzemanyag *', '<select name="fuel" required>' + option('', 'Válassz üzemanyagot') + [...new Set(catalog.models.map(m => m.fuel).filter(Boolean))].map(x => option(x, fuelLabel(x))).join('') + '</select>')}${field('Motortípus (opcionális)', '<input name="engine" placeholder="pl. 2.0 TDI">')}${field('Rendszám (opcionális)', '<input name="licensePlate">')}<div class="wide"><button class="btn primary" type="submit">Autó hozzáadása</button></div></form>`;
}

export function bindVehicleForm(f, catalog, onAdded) {
    const el = f.elements;
    let brand;
    el.brand.onchange = () => {
        brand = catalog.brands.find(b => String(b.id) === el.brand.value);
        el.origin.value = brand?.origin || '';
        el.modelId.disabled = !brand;
        el.modelId.innerHTML = option('', 'Válassz típust') + catalog.models.filter(m => m.brandId === brand?.id).map(m => option(m.id, [m.name, m.engine].filter(Boolean).join(' · '))).join('');
        el.fuel.value = '';
        el.engine.value = '';
    };
    async function createVehicle() {
        if (!brand || !el.modelId.value) {
            throw new Error('Válassz érvényes márkát és típust.');
        }
        const d = formData(f);
        return api.addVehicle({
            brandId: brand.id,
            modelId: Number(d.modelId),
            year: Number(d.year),
            fuel: d.fuel,
            engine: d.engine,
            licensePlate: d.licensePlate
        });
    }

    f.onsubmit = event => {
        event.preventDefault();
        busy(f.querySelector('button'), async () => {
            const result = await createVehicle();
            toast('Autó hozzáadva.');
            await onAdded(result.id);
        });
    };
    return createVehicle;
}

export async function vehicles(root, ctx) {
    const [list, catalog] = await Promise.all([api.vehicles(), api.catalog()]);
    root.innerHTML = header('Autóim', 'Saját járművek kezelése') + `<section class="panel"><h2>Új autó hozzáadása</h2>${vehicleForm(catalog)}</section><section class="panel"><h2>Mentett autók (${list.length})</h2>${list.map(v => `<div class="item"><div><b>${esc(car(v))}</b><div class="muted">${esc([v.origin, fuelLabel(v.fuel), v.engine, v.licensePlate].filter(Boolean).join(' · '))}</div></div><button class="btn danger" data-delete="${v.id}">Eltávolítás</button></div>`).join('') || empty()}</section>`;
    bindVehicleForm(root.querySelector('form'), catalog, () => ctx.refresh());
    root.querySelectorAll('[data-delete]').forEach(b => b.onclick = () => {
        if (confirm('Eltávolítod ezt az autót?')) busy(b, async () => {
            await api.deleteVehicle(b.dataset.delete);
            toast('Autó eltávolítva.');
            await ctx.refresh();
        });
    });
}

