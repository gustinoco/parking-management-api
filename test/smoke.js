import { check } from 'k6';
import { SharedArray } from 'k6/data';
import exec from 'k6/execution';
import { textSummary } from './k6-summary.js';
import { getRevenue, postEvent } from './parking-api.js';

const testData = new SharedArray('parking-smoke-data', function () {
    return [JSON.parse(open('./test-data.json'))];
})[0];

export const options = {
    scenarios: {
        smoke: {
            executor: 'shared-iterations',
            vus: 1,
            iterations: 3,
            maxDuration: '30s',
        },
    },
    thresholds: {
        checks: ['rate==1'],
        http_req_failed: ['rate==0'],
        http_req_duration: ['p(95)<1000'],
    },
};

export function setup() {
    return {
        runToken: Date.now().toString(36).slice(-5).toUpperCase(),
    };
}

export default function smoke(data) {
    const spot = testData.spots[0];
    const sequence = exec.scenario.iterationInTest.toString(36).toUpperCase().padStart(4, '0');
    const plate = `S${data.runToken}${sequence}`;
    const exitTime = new Date();
    const entryTime = new Date(exitTime.getTime() - testData.flow.parking_duration_minutes * 60_000);

    const entry = postEvent({
        license_plate: plate,
        event_type: 'ENTRY',
        entry_time: entryTime.toISOString(),
    }, 'POST /webhook ENTRY');
    check(entry, { 'ENTRY returns 200': (response) => response.status === 200 });

    const parked = postEvent({
        license_plate: plate,
        event_type: 'PARKED',
        lat: spot.lat,
        lng: spot.lng,
    }, 'POST /webhook PARKED');
    check(parked, { 'PARKED returns 200': (response) => response.status === 200 });

    const exit = postEvent({
        license_plate: plate,
        event_type: 'EXIT',
        exit_time: exitTime.toISOString(),
    }, 'POST /webhook EXIT');
    check(exit, { 'EXIT returns 200': (response) => response.status === 200 });

    const revenue = getRevenue(exitTime, spot.sector);
    check(revenue, {
        'revenue returns 200': (response) => response.status === 200,
        'revenue currency is BRL': (response) => response.status === 200 && response.json('currency') === 'BRL',
    });
}

export function handleSummary(data) {
    return {
        stdout: textSummary(data, { indent: ' ', enableColors: true }),
        'results/smoke-summary.json': JSON.stringify(data, null, 2),
    };
}
