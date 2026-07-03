



let showRequeued = false;

async function loadDlq() {
    try {
        const entries = await fetchJSON(`/api/admin/dlq?includeRequeued=${showRequeued}`);
        renderDlq(entries);
        document.getElementById('stat-dlq-total').textContent = entries.length;
    } catch (err) {
        console.error('Failed to load DLQ', err);
    }
}

function renderDlq(entries) {
    const tableEl = document.getElementById('dlq-table');
    const emptyEl = document.getElementById('empty-state');

    if (entries.length === 0) {
        tableEl.style.display = 'none';
        emptyEl.style.display = 'block';
        return;
    }

    tableEl.style.display = 'table';
    emptyEl.style.display = 'none';

    document.getElementById('dlq-table-body').innerHTML = entries.map(e => `
        <tr>
            <td class="mono text-muted">${shortId(e.jobId)}</td>
            <td>${e.jobType}</td>
            <td class="mono text-dim">${e.totalAttempts}</td>
            <td class="dlq-reason" title="${escapeHtml(e.lastFailureReason || '')}">${truncate(e.lastFailureReason, 60)}</td>
            <td class="mono text-dim">${fmtTime(e.movedToDlqAt)}</td>
            <td>
                ${e.isRequeued
                    ? `<span class="badge badge-neutral">Requeued</span>`
                    : `<button class="btn btn-sm btn-primary" onclick="requeue('${e.id}')">Requeue</button>`}
            </td>
        </tr>
    `).join('');
}

function truncate(text, max) {
    if (!text) return '—';
    return text.length > max ? text.substring(0, max) + '…' : text;
}

function escapeHtml(text) {
    const div = document.createElement('div');
    div.textContent = text;
    return div.innerHTML;
}

async function requeue(dlqEntryId) {
    if (!confirm('Requeue this job? A new job will be created with a fresh retry count.')) return;

    try {
        await fetchJSON(`/api/admin/dlq/${dlqEntryId}/requeue`, { method: 'POST' });
        loadDlq();
    } catch (err) {
        alert('Failed to requeue: ' + err.message);
    }
}

document.addEventListener('DOMContentLoaded', () => {
    loadDlq();
    setInterval(loadDlq, 6000);

    document.getElementById('toggle-requeued').addEventListener('change', (e) => {
        showRequeued = e.target.checked;
        loadDlq();
    });
});