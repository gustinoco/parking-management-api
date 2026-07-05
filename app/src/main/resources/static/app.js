const state = {
    garage: null,
    currentStep: 'entry',
};

const elements = {
    plate: document.querySelector('#license-plate'),
    spot: document.querySelector('#parking-spot'),
    feedback: document.querySelector('#feedback'),
    insightsBody: document.querySelector('#insights-body'),
};

document.addEventListener('DOMContentLoaded', async () => {
    configureExternalLinks();
    setToday();
    bindActions();
    await Promise.all([loadGarage(), refreshHealth(), refreshInsights()]);
});

function bindActions() {
    document.querySelector('#entry-action').addEventListener('click', registerEntry);
    document.querySelector('#parked-action').addEventListener('click', registerParked);
    document.querySelector('#exit-action').addEventListener('click', registerExit);
    document.querySelector('#revenue-action').addEventListener('click', loadRevenue);
    document.querySelector('#refresh-insights').addEventListener('click', refreshInsights);
    document.querySelector('#reset-flow').addEventListener('click', () => setStep('entry'));
    elements.plate.addEventListener('input', () => {
        elements.plate.value = elements.plate.value.toUpperCase().replace(/\s/g, '');
    });
}

async function loadGarage() {
    try {
        state.garage = await requestJson('/api/garage');
        document.querySelector('#sector-count').textContent = state.garage.sectors.length;
        document.querySelector('#spot-count').textContent = state.garage.spots.length;
        document.querySelector('#capacity-count').textContent = state.garage.sectors
            .reduce((total, sector) => total + sector.maxCapacity, 0);

        elements.spot.innerHTML = state.garage.spots.map((spot) =>
            `<option value="${spot.id}">Vaga ${spot.id} · Setor ${escapeHtml(spot.sectorId)}</option>`
        ).join('');

        document.querySelector('#revenue-sector').innerHTML = state.garage.sectors.map((sector) =>
            `<option value="${escapeHtml(sector.id)}">Setor ${escapeHtml(sector.id)}</option>`
        ).join('');
    } catch (error) {
        showFeedback(error.message, 'danger');
        elements.spot.innerHTML = '<option value="">Configuração indisponível</option>';
    }
}

async function registerEntry() {
    const plate = validatedPlate();
    if (!plate) return;

    await executeEvent({
        license_plate: plate,
        event_type: 'ENTRY',
        entry_time: new Date().toISOString(),
    }, 'Entrada registrada com sucesso.', 'parked');
}

async function registerParked() {
    const plate = validatedPlate();
    const spot = selectedSpot();
    if (!plate || !spot) return;

    await executeEvent({
        license_plate: plate,
        event_type: 'PARKED',
        lat: spot.latitude,
        lng: spot.longitude,
    }, `Veículo estacionado na vaga ${spot.id}.`, 'exit');
}

async function registerExit() {
    const plate = validatedPlate();
    if (!plate) return;

    await executeEvent({
        license_plate: plate,
        event_type: 'EXIT',
        exit_time: new Date().toISOString(),
    }, 'Saída registrada e valor calculado.', 'done');
}

async function executeEvent(payload, successMessage, nextStep) {
    setActionButtons(true);
    try {
        const response = await fetch('/webhook', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(payload),
        });
        if (!response.ok) throw await responseError(response);

        showFeedback(successMessage, 'success');
        setStep(nextStep);
        await refreshInsights();
    } catch (error) {
        showFeedback(error.message, 'danger');
    } finally {
        setActionButtons(false);
    }
}

async function loadRevenue() {
    const date = document.querySelector('#revenue-date').value;
    const sector = document.querySelector('#revenue-sector').value;
    if (!date || !sector) return showFeedback('Informe a data e o setor.', 'warning');

    try {
        const revenue = await requestJson(`/revenue?date=${encodeURIComponent(date)}&sector=${encodeURIComponent(sector)}`);
        document.querySelector('#revenue-amount').textContent = new Intl.NumberFormat('pt-BR', {
            style: 'currency',
            currency: revenue.currency,
        }).format(revenue.amount);
        document.querySelector('#revenue-result').classList.remove('d-none');
    } catch (error) {
        showFeedback(error.message, 'danger');
    }
}

async function refreshInsights() {
    try {
        const insights = await requestJson('/api/insights?limit=20');
        if (insights.length === 0) {
            elements.insightsBody.innerHTML = '<tr><td colspan="6" class="text-center text-secondary py-4">Nenhum evento processado.</td></tr>';
            return;
        }

        elements.insightsBody.innerHTML = insights.map((insight) => `
            <tr>
                <td>${formatDateTime(insight.occurredAt)}</td>
                <td><span class="event-badge event-${insight.eventType.toLowerCase()}">${insight.eventType}</span></td>
                <td class="font-monospace">${escapeHtml(insight.maskedLicensePlate)}</td>
                <td>${insight.sectorId ? `Setor ${escapeHtml(insight.sectorId)}` : '—'}${insight.spotId ? ` · #${insight.spotId}` : ''}</td>
                <td>${Number(insight.priceFactor).toFixed(2)}×</td>
                <td class="text-end fw-semibold">${insight.amount == null ? '—' : formatCurrency(insight.amount)}</td>
            </tr>
        `).join('');
    } catch (error) {
        elements.insightsBody.innerHTML = `<tr><td colspan="6" class="text-center text-danger py-4">${escapeHtml(error.message)}</td></tr>`;
    }
}

async function refreshHealth() {
    const dot = document.querySelector('#health-dot');
    const label = document.querySelector('#health-label');
    try {
        const health = await requestJson('/actuator/health/readiness');
        const isUp = health.status === 'UP';
        dot.className = `status-dot ${isUp ? 'status-up' : 'status-down'}`;
        label.textContent = isUp ? 'Serviço disponível' : 'Serviço indisponível';
    } catch (_) {
        dot.className = 'status-dot status-down';
        label.textContent = 'Falha no health check';
    }
}

function configureExternalLinks() {
    const host = window.location.hostname || 'localhost';
    document.querySelector('#business-dashboard-link').href = `http://${host}:3001/d/estapar-parking-business`;
    document.querySelector('#technical-dashboard-link').href = `http://${host}:3001/d/estapar-parking-observability`;
    document.querySelector('#prometheus-link').href = `http://${host}:9090`;
}

function validatedPlate() {
    const plate = elements.plate.value.trim().toUpperCase();
    if (!plate) {
        showFeedback('Informe uma placa.', 'warning');
        return null;
    }
    return plate;
}

function selectedSpot() {
    const spotId = Number(elements.spot.value);
    const spot = state.garage?.spots.find((candidate) => candidate.id === spotId);
    if (!spot) showFeedback('Selecione uma vaga válida.', 'warning');
    return spot;
}

function setStep(step) {
    state.currentStep = step;
    const order = ['entry', 'parked', 'exit'];
    const currentIndex = step === 'done' ? order.length : order.indexOf(step);
    document.querySelectorAll('.flow-step').forEach((element, index) => {
        element.classList.toggle('done', index < currentIndex || step === 'done');
        element.classList.toggle('active', index === currentIndex);
    });
}

function setActionButtons(disabled) {
    ['#entry-action', '#parked-action', '#exit-action'].forEach((selector) => {
        document.querySelector(selector).disabled = disabled;
    });
}

function setToday() {
    const now = new Date();
    const localDate = new Date(now.getTime() - now.getTimezoneOffset() * 60_000).toISOString().slice(0, 10);
    document.querySelector('#revenue-date').value = localDate;
}

async function requestJson(url) {
    const response = await fetch(url);
    if (!response.ok) throw await responseError(response);
    return response.json();
}

async function responseError(response) {
    try {
        const body = await response.json();
        return new Error(body.message || `Erro HTTP ${response.status}`);
    } catch (_) {
        return new Error(`Erro HTTP ${response.status}`);
    }
}

function showFeedback(message, type) {
    elements.feedback.className = `alert alert-${type}`;
    elements.feedback.textContent = message;
    window.clearTimeout(showFeedback.timeout);
    showFeedback.timeout = window.setTimeout(() => elements.feedback.classList.add('d-none'), 5000);
}

function formatDateTime(value) {
    return new Intl.DateTimeFormat('pt-BR', { dateStyle: 'short', timeStyle: 'medium' }).format(new Date(value));
}

function formatCurrency(value) {
    return new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(value);
}

function escapeHtml(value) {
    return String(value)
        .replaceAll('&', '&amp;')
        .replaceAll('<', '&lt;')
        .replaceAll('>', '&gt;')
        .replaceAll('"', '&quot;')
        .replaceAll("'", '&#039;');
}
