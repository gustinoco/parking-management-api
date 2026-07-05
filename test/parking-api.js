import http from 'k6/http';

const baseUrl = __ENV.BASE_URL || 'http://host.docker.internal:3003';
const requestTimeout = __ENV.REQUEST_TIMEOUT || '2s';
const jsonHeaders = { 'Content-Type': 'application/json' };

export function postEvent(payload, name) {
    return http.post(`${baseUrl}/webhook`, JSON.stringify(payload), {
        headers: jsonHeaders,
        timeout: requestTimeout,
        tags: { name },
    });
}

export function getRevenue(timestamp, sector) {
    const date = timestamp.toISOString().slice(0, 10);
    return http.get(`${baseUrl}/revenue?date=${date}&sector=${encodeURIComponent(sector)}`, {
        timeout: requestTimeout,
        tags: { name: 'GET /revenue' },
    });
}
