const pathParts = window.location.pathname.split('/');
const jobId = pathParts[pathParts.length - 1];

let ws = null;

async function fetchJSON(url) {
    const res = await fetch(url);
    if (!res.ok) throw new Error(`Request failed: ${res.status}`);
    return res.json();
}

function fmtTime(iso) {
    if (!iso) return '—';
    return new Date(iso).toLocaleString('en-US', {
        month: 'short', day: 'numeric', hour: '2-digit', minute: '2-digit', second: '2-digit'
    });
}

const STATUS_TONE = {
    PENDING: 'neutral', QUEUED: 'neutral', RUNNING: 'warning',
    SUCCESS: 'success', FAILED: 'danger', RETRYING: 'warning',
    DEAD: 'danger', CANCELLED: 'neutral', EXPIRED: 'neutral'
};

async function loadJobDetail() {
    try {
        const job = await fetchJSON(`/api/jobs/${jobId}`);
        renderJobHeader(job);

        const auditTrail = await fetchJSON(`/api/jobs/${jobId}/audit`);
        renderAuditTrail(auditTrail);

        if (job.status === 'SUCCESS') {
            try {
                const result = await fetchJSON(`/api/jobs/${jobId}/result`);
                renderResult(result);
            } catch {
                // no result saved - fine, not every job type produces one immediately
            }
        }

        return job.status;
    } catch (err) {
        document.getElementById('job-header').innerHTML =
            `<div class="empty-state"><div class="empty-state-title">Job not found</div></div>`;
    }
}

function renderJobHeader(job) {
    const tone = STATUS_TONE[job.status] || 'neutral';
    document.getElementById('job-header').innerHTML = `
        <div class="job-detail-top">
            <div>
                <div class="job-detail-id mono">${job.id}</div>
                <div class="job-detail-type">${job.type}</div>
            </div>
            <span class="badge badge-${tone} badge-lg"><span class="badge-dot"></span>${job.status}</span>
        </div>
        <div class="job-detail-meta">
            <div><span class="text-dim">Priority</span><br>${job.priority}</div>
            <div><span class="text-dim">Retries</span><br>${job.retryCount} / ${job.maxRetries}</div>
            <div><span class="text-dim">Created</span><br>${fmtTime(job.createdAt)}</div>
            <div><span class="text-dim">Completed</span><br>${fmtTime(job.completedAt)}</div>
        </div>
        ${job.failureReason ? `<div class="job-failure-box"><strong>Failure reason:</strong> ${job.failureReason}</div>` : ''}
    `;
}

function renderAuditTrail(entries) {
    const container = document.getElementById('audit-timeline');
    if (entries.length === 0) {
        container.innerHTML = `<div class="text-dim" style="font-size:12.5px;">No audit history yet.</div>`;
        return;
    }
    container.innerHTML = entries.map(e => `
        <div class="timeline-entry">
            <div class="timeline-dot"></div>
            <div class="timeline-content">
                <div class="timeline-status mono">${e.previousStatus || 'CREATED'} → ${e.newStatus}</div>
                <div class="timeline-message">${e.message || ''}</div>
                <div class="timeline-time mono text-dim">${fmtTime(e.createdAt)}</div>
            </div>
        </div>
    `).join('');
}

function renderResult(result) {
    document.getElementById('result-card').style.display = 'block';
    document.getElementById('result-data').textContent =
        JSON.stringify(JSON.parse(result.resultData || '{}'), null, 2);

    if (result.outputFilePath) {
        document.getElementById('result-download').style.display = 'inline-flex';
        document.getElementById('result-download').href = `/api/files/job/${jobId}/download`;
    }
}

function connectLiveLogs() {
    const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
    ws = new WebSocket(`${protocol}//${window.location.host}/ws/logs/${jobId}`);

    const terminal = document.getElementById('live-terminal');

    ws.onopen = () => {
        appendLogLine('Connected - watching this job for live activity...');
    };
    ws.onmessage = (event) => {
        appendLogLine(event.data);
    };
    ws.onerror = () => {
        appendLogLine('Connection error.');
    };
    ws.onclose = () => {
        appendLogLine('Connection closed.');
    };

    function appendLogLine(text) {
        const line = document.createElement('div');
        line.className = 'terminal-line';
        line.textContent = text;
        terminal.appendChild(line);
        terminal.scrollTop = terminal.scrollHeight;
    }
}

document.addEventListener('DOMContentLoaded', async () => {
    const status = await loadJobDetail();
    connectLiveLogs();

    const pollInterval = setInterval(async () => {
        const currentStatus = await loadJobDetail();
        if (['SUCCESS', 'DEAD', 'CANCELLED', 'EXPIRED'].includes(currentStatus)) {
            clearInterval(pollInterval);
        }
    }, 2000);
});