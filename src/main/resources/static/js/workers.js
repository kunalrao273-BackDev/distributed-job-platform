const WORKER_STATUS_TONE = {
    ALIVE: 'success', IDLE: 'success', BUSY: 'warning', DEAD: 'danger'
};







async function loadWorkers() {
    try {
        const workers = await fetchJSON('/api/admin/workers');
        renderSummary(workers);
        renderWorkerGrid(workers);
    } catch (err) {
        console.error('Failed to load workers', err);
    }
}

function renderSummary(workers) {
    const alive = workers.filter(w => w.status !== 'DEAD').length;
    const dead = workers.filter(w => w.status === 'DEAD').length;
    const totalProcessed = workers.reduce((sum, w) => sum + (w.jobsProcessed || 0), 0);
    const totalFailed = workers.reduce((sum, w) => sum + (w.jobsFailed || 0), 0);

    document.getElementById('stat-alive').textContent = alive;
    document.getElementById('stat-dead').textContent = dead;
    document.getElementById('stat-processed').textContent = totalProcessed.toLocaleString();
    document.getElementById('stat-failed').textContent = totalFailed.toLocaleString();
}

function renderWorkerGrid(workers) {
    const container = document.getElementById('workers-grid');

    if (workers.length === 0) {
        container.innerHTML = `<div class="empty-state"><div class="empty-state-title">No workers registered yet</div></div>`;
        return;
    }

    // Show alive workers first, dead ones at the end
    const sorted = [...workers].sort((a, b) => (a.status === 'DEAD') - (b.status === 'DEAD'));

    container.innerHTML = sorted.map(w => {
        const tone = WORKER_STATUS_TONE[w.status] || 'neutral';
        const isDead = w.status === 'DEAD';
        return `
            <div class="worker-card ${isDead ? 'worker-card-dead' : ''}">
                <div class="worker-card-top">
                    <div class="worker-card-name mono">${w.workerName}</div>
                    <span class="badge badge-${tone}"><span class="badge-dot ${!isDead ? 'pulse-dot' : ''}"></span>${w.status}</span>
                </div>
                <div class="worker-card-stats">
                    <div><span class="text-dim">Processed</span><div class="mono">${w.jobsProcessed}</div></div>
                    <div><span class="text-dim">Failed</span><div class="mono">${w.jobsFailed}</div></div>
                </div>
                <div class="worker-card-footer text-dim mono">
                    ${isDead ? 'Last seen' : 'Heartbeat'} ${timeSince(w.lastHeartbeat)}
                </div>
                ${w.currentJobId ? `<div class="worker-card-job mono text-muted">Processing: ${w.currentJobId.split('-')[0]}</div>` : ''}
            </div>
        `;
    }).join('');
}

document.addEventListener('DOMContentLoaded', () => {
    loadWorkers();
    setInterval(loadWorkers, 5000);
});