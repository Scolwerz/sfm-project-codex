const paths = {
    "overview": "/dashboard.html",
    "booking": "/booking.html",
    "vehicles": "/cars.html",
    "bookings": "/bookings.html",
    "profile": "/profile.html",
    "calendar": "/calendar.html",
    "detail": "/ticket-detail.html",
    "incoming": "/tickets/incoming.html",
    "active": "/tickets/active.html",
    "waiting": "/tickets/waiting-confirmation.html",
    "all": "/tickets/all.html",
    "resolved": "/tickets/resolved.html",
    "login": "/login.html",
    "register": "/register.html"
};

export function readRoute() {
    const params = new URLSearchParams(location.search);
    const page = Object.keys(paths).find(key => paths[key] === location.pathname) || 'overview';
    return { page, id: params.get('id'), filter: params.get('filter') || 'all', from: params.get('from') || 'overview' };
}

export function routeUrl(page, params = {}) {
    const query = new URLSearchParams(params).toString();
    return (paths[page] || paths.overview) + (query ? '?' + query : '');
}

export function navigate(page, params = {}, replace = false) {
    const url = routeUrl(page, params);
    if (replace) location.replace(url);
    else location.assign(url);
}
