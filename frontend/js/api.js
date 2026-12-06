// A meglévő Spring Boot API szerződése; session cookie, azonos origin.
export class ApiError extends Error {
    constructor(status, message) {
        super(message);
        this.status = status;
    }
}

export async function request(path, method = 'GET', body) {

    const response = await fetch('/api' + path, { method, credentials: 'same-origin', headers: { Accept: 'application/json', ...(body === undefined ? {} : { 'Content-Type': 'application/json' }) }, ...(body === undefined ? {} : { body: JSON.stringify(body) }) });

    const raw = await response.text();
    let data;
    try {
        data = JSON.parse(raw)
    } catch {
        data = null
    }

    if (!response.ok) {
        const messages = { 400: 'Érvénytelen adatok.', 401: 'Bejelentkezés szükséges vagy hibás belépési adatok.', 403: 'Nincs jogosultságod.', 404: 'A keresett adat nem található.', 409: 'Ütközés történt. Frissítsd az adatokat és próbáld újra.' };
        throw new ApiError(response.status, `${data?.message || data?.detail || messages[response.status] || 'Szerverhiba.'} (HTTP ${response.status}: ${method} /api${path})`);
    }

    if (raw && data === null) throw new Error('A szerver nem JSON választ küldött.');
    return data;


}

export const api = { me: () => request('/auth/me'), login: b => request('/auth/login', 'POST', b), register: b => request('/auth/register', 'POST', b), logout: () => request('/auth/logout', 'POST'), profile: b => request('/profile', 'PUT', b), catalog: () => request('/catalog'), vehicles: () => request('/vehicles'), addVehicle: b => request('/vehicles', 'POST', b), deleteVehicle: id => request(`/vehicles/${id}`, 'DELETE'), mine: () => request('/tickets/mine'), tickets: () => request('/tickets'), ticket: id => request(`/tickets/${id}`), availability: (serviceId, date) => request('/availability?' + new URLSearchParams({ serviceId, date })), book: b => request('/tickets', 'POST', b), cancel: id => request(`/tickets/${id}`, 'DELETE'), status: (id, status) => request(`/tickets/${id}/status`, 'PUT', { status }), confirm: (id, approved) => request(`/tickets/${id}/confirm`, 'PUT', { approved }), dashboard: () => request('/dashboard') };

