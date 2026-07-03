const API_BASE = '/api';

function fmtNumber(n) {
    return n?.toLocaleString() ?? '0';
}



async function loadDashboard() {
    try {
        const [queueStats, workers, dlq] = await Promise.all([
            fetchJSON(`${API_BASE}/admin/queues`),
            fetchJSON(`${API_BASE}/admin/workers`),
            fetchJSON(`${API_BASE}/admin/dlq`)
        ]);

        renderQueueStats(queueStats);
        renderWorkerSummary(workers);
        renderDlqSummary(dlq);
        renderQueueBars(queueStats);

    } catch (err) {
        console.error('Dashboard load failed', err);
    }
}

function renderQueueStats(stats) {
    document.getElementById('stat-total-depth').textContent = fmtNumber(stats.totalDepth);
    document.getElementById('stat-active-workers').textContent = fmtNumber(stats.activeWorkerCount);
}

function renderWorkerSummary(workers) {
    const alive = workers.filter(w => w.status !== 'DEAD').length;
    const busy = workers.filter(w => w.status === 'BUSY').length;
    document.getElementById('stat-workers-alive').textContent = `${alive}`;
    document.getElementById('stat-workers-busy').textContent = `${busy} busy right now`;

    const totalProcessed = workers.reduce((sum, w) => sum + (w.jobsProcessed || 0), 0);
    document.getElementById('stat-total-processed').textContent = fmtNumber(totalProcessed);
}

function renderDlqSummary(dlqEntries) {
    document.getElementById('stat-dlq-count').textContent = fmtNumber(dlqEntries.length);
}

function renderQueueBars(stats) {
    const lanes = [
        { key: 'criticalDepth', label: 'Critical', color: 'var(--danger)' },
        { key: 'highDepth', label: 'High', color: 'var(--priority)' },
        { key: 'mediumDepth', label: 'Medium', color: 'var(--accent)' },
        { key: 'lowDepth', label: 'Low', color: 'var(--text-dim)' }
    ];
    const max = Math.max(stats.totalDepth, 1);

    const container = document.getElementById('queue-bars');
    container.innerHTML = lanes.map(lane => {
        const value = stats[lane.key] || 0;
        const pct = Math.max((value / max) * 100, value > 0 ? 4 : 0);
        return `
            <div class="queue-lane">
                <div class="queue-lane-label">
                    <span>${lane.label}</span>
                    <span class="mono text-muted">${value}</span>
                </div>
                <div class="queue-lane-track">
                    <div class="queue-lane-fill" style="width:${pct}%; background:${lane.color};"></div>
                </div>
            </div>
        `;
    }).join('');
}

function updateClock() {
    const el = document.getElementById('clock');
    if (el) el.textContent = new Date().toLocaleTimeString();
}

document.addEventListener('DOMContentLoaded', () => {
    loadDashboard();
    updateClock();
    setInterval(loadDashboard, 5000);
    setInterval(updateClock, 1000);
});