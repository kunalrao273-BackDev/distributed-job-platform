const JOB_STATUS_BADGE = {
    PENDING: 'neutral', QUEUED: 'neutral', RUNNING: 'warning',
    SUCCESS: 'success', FAILED: 'danger', RETRYING: 'warning',
    DEAD: 'danger', CANCELLED: 'neutral', EXPIRED: 'neutral'
};

const PRIORITY_BADGE = {
    CRITICAL: 'danger', HIGH: 'priority', MEDIUM: 'neutral', LOW: 'neutral'
};

let allJobs = [];
let currentFilter = 'ALL';


function statusBadge(status) {
    const tone = JOB_STATUS_BADGE[status] || 'neutral';
    return `<span class="badge badge-${tone}"><span class="badge-dot"></span>${status}</span>`;
}

function priorityBadge(priority) {
    const tone = PRIORITY_BADGE[priority] || 'neutral';
    return `<span class="badge badge-${tone}">${priority}</span>`;
}



async function loadJobs() {
    try {
        allJobs = await fetchJSON('/api/jobs');
        renderJobs();
    } catch (err) {
        console.error('Failed to load jobs', err);
    }
}

function renderJobs() {
    const filtered = currentFilter === 'ALL'
        ? allJobs
        : allJobs.filter(j => j.status === currentFilter);

    const tableEl = document.getElementById('jobs-table');
    const emptyEl = document.getElementById('empty-state');

    if (filtered.length === 0) {
        tableEl.style.display = 'none';
        emptyEl.style.display = 'block';
        return;
    }

    tableEl.style.display = 'table';
    emptyEl.style.display = 'none';

    document.getElementById('jobs-table-body').innerHTML = filtered.map(job => `
        <tr onclick="window.location.href='/jobs/${job.id}'">
            <td class="mono text-muted">${shortId(job.id)}</td>
            <td>${job.type}</td>
            <td>${statusBadge(job.status)}</td>
            <td>${priorityBadge(job.priority)}</td>
            <td class="mono text-muted">${job.retryCount}/${job.maxRetries}</td>
            <td class="mono text-dim">${fmtTime(job.createdAt)}</td>
        </tr>
    `).join('');
}

function setFilter(status) {
    currentFilter = status;
    document.querySelectorAll('.filter-pill').forEach(el => {
        el.classList.toggle('active', el.dataset.status === status);
    });
    renderJobs();
}

async function submitTestJob() {
    const type = document.getElementById('quick-job-type').value;
    const priority = document.getElementById('quick-job-priority').value;
    const payloadInput = document.getElementById('quick-job-payload').value;
    const resultEl = document.getElementById('quick-submit-result');

    try {
        const job = await fetchJSON('/api/jobs', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ type, priority, payload: payloadInput })
        });
        resultEl.textContent = `Submitted: ${job.id}`;
        resultEl.style.color = 'var(--success)';
        setTimeout(loadJobs, 800);
    } catch (err) {
        resultEl.textContent = 'Submission failed - check payload JSON';
        resultEl.style.color = 'var(--danger)';
    }
}

document.addEventListener('DOMContentLoaded', () => {
    loadJobs();
    setInterval(loadJobs, 5000);

    document.querySelectorAll('.filter-pill').forEach(el => {
        el.addEventListener('click', () => setFilter(el.dataset.status));
    });

    document.getElementById('quick-submit-btn')?.addEventListener('click', submitTestJob);
});