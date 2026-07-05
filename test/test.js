import { check, sleep } from 'k6';
import { SharedArray } from 'k6/data';
import exec from 'k6/execution';
import { Counter, Rate } from 'k6/metrics';
import { textSummary } from './k6-summary.js';
import { getRevenue, postEvent } from './parking-api.js';

const testData = new SharedArray('parking-test-data', function () {
    return [JSON.parse(open('./test-data.json'))];
})[0];

const targetVus = Number(__ENV.TARGET_VUS || testData.load.default_vus);
if (targetVus > testData.spots.length) {
    throw new Error(`TARGET_VUS cannot exceed the ${testData.spots.length} configured spots`);
}

const flowFailures = new Counter('parking_flow_failures');
const completedFlows = new Counter('parking_flows_completed');
const successfulFlows = new Rate('parking_flow_success');

export const options = {
    summaryTrendStats: ['avg', 'p(90)', 'p(95)', 'p(99)', 'max'],
    systemTags: ['status', 'method', 'name', 'scenario'],
    scenarios: {
        parking_flow: {
            executor: 'ramping-vus',
            startVUs: 1,
            gracefulRampDown: '10s',
            gracefulStop: '15s',
            stages: [
                { duration: __ENV.RAMP_UP || '15s', target: targetVus },
                { duration: __ENV.STEADY || '45s', target: targetVus },
                { duration: __ENV.RAMP_DOWN || '10s', target: 0 },
            ],
        },
    },
    thresholds: {
        checks: ['rate>0.99'],
        http_req_failed: ['rate<0.01'],
        http_req_duration: ['p(95)<500', 'p(99)<1000'],
        parking_flow_success: ['rate>0.99'],
        parking_flow_failures: ['count==0'],
    },
};

export function setup() {
    return {
        runToken: Date.now().toString(36).slice(-5).toUpperCase(),
    };
}

export default function parkingFlow(data) {
    const spot = testData.spots[exec.vu.idInTest - 1];
    const plate = plateFor(data.runToken, exec.scenario.iterationInTest);
    const exitTime = new Date();
    const entryTime = new Date(exitTime.getTime() - testData.flow.parking_duration_minutes * 60_000);

    const entry = postEvent({
        license_plate: plate,
        event_type: 'ENTRY',
        entry_time: entryTime.toISOString(),
    }, 'POST /webhook ENTRY');

    const entrySucceeded = check(entry, {
        'ENTRY returns 200': (response) => response.status === 200,
    });
    if (!entrySucceeded) return failFlow();

    const parked = postEvent({
        license_plate: plate,
        event_type: 'PARKED',
        lat: spot.lat,
        lng: spot.lng,
    }, 'POST /webhook PARKED');

    const parkedSucceeded = check(parked, {
        'PARKED returns 200': (response) => response.status === 200,
    });
    if (!parkedSucceeded) return failFlow();

    const exit = postEvent({
        license_plate: plate,
        event_type: 'EXIT',
        exit_time: exitTime.toISOString(),
    }, 'POST /webhook EXIT');

    const exitSucceeded = check(exit, {
        'EXIT returns 200': (response) => response.status === 200,
    });
    if (!exitSucceeded) return failFlow();

    const revenue = getRevenue(exitTime, spot.sector);
    const revenueSucceeded = check(revenue, {
        'revenue returns 200': (response) => response.status === 200,
        'revenue contract is valid': (response) => {
            try {
                const body = response.json();
                return typeof body.amount === 'number'
                    && body.currency === 'BRL'
                    && typeof body.timestamp === 'string';
            } catch (_) {
                return false;
            }
        },
    });

    if (!revenueSucceeded) return failFlow();

    completedFlows.add(1);
    successfulFlows.add(true);
    sleep(Number(__ENV.PACING_SECONDS || testData.load.pacing_seconds));
}

function failFlow() {
    flowFailures.add(1);
    successfulFlows.add(false);
    sleep(0.2);
}

function plateFor(runToken, iteration) {
    const sequence = iteration.toString(36).toUpperCase().padStart(4, '0').slice(-4);
    return `K${runToken}${sequence}`;
}

export function handleSummary(data) {
    const output = textSummary(data, { indent: ' ', enableColors: true });
    return {
        stdout: output,
        'results/load-summary.json': JSON.stringify(data, null, 2),
    };
}
