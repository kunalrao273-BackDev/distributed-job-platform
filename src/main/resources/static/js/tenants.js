
let expandedTenantId = null;

async function loadTenants() {
    try {
        const tenants = await fetchJSON('/api/tenants');
        renderTenants(tenants);
    } catch (err) {
        console.error('Failed to load tenants', err);
    }
}

function renderTenants(tenants) {
    const container = document.getElementById('tenants-list');

    if (tenants.length === 0) {
        container.innerHTML = `<div class="empty-state"><div class="empty-state-title">No tenants yet</div><div class="empty-state-sub">Create one below to enable API key authentication.</div></div>`;
        return;
    }

    container.innerHTML = tenants.map(t => `
        <div class="tenant-card">
            <div class="tenant-card-top" onclick="toggleExpand('${t.id}')">
                <div>
                    <div class="tenant-name">${t.tenantName}</div>
                    <div class="tenant-email text-dim mono">${t.contactEmail}</div>
                </div>
                <div class="tenant-card-right">
                    <span class="badge badge-${t.isActive ? 'success' : 'danger'}">
                        <span class="badge-dot"></span>${t.isActive ? 'Active' : 'Suspended'}
                    </span>
                    <button class="btn btn-sm ${t.isActive ? 'btn-danger' : 'btn-primary'}"
                        onclick="event.stopPropagation(); toggleTenantStatus('${t.id}', ${t.isActive})">
                        ${t.isActive ? 'Suspend' : 'Reactivate'}
                    </button>
                </div>
            </div>
            <div class="tenant-card-meta">
                <span>Rate limit: <span class="mono">${t.rateLimitPerMinute}/min</span></span>
                <span>Max concurrent: <span class="mono">${t.maxConcurrentJobs}</span></span>
                <span>Created: <span class="mono">${fmtTime(t.createdAt)}</span></span>
            </div>
            <div class="tenant-keys ${expandedTenantId === t.id ? 'expanded' : ''}" id="keys-${t.id}">
                <div class="tenant-keys-inner">Loading keys...</div>
            </div>
        </div>
    `).join('');

    if (expandedTenantId) {
        loadApiKeys(expandedTenantId);
    }
}

async function toggleExpand(tenantId) {
    expandedTenantId = expandedTenantId === tenantId ? null : tenantId;
    await loadTenants();
}

async function loadApiKeys(tenantId) {
    const el = document.getElementById(`keys-${tenantId}`);
    if (!el) return;

    try {
        const keys = await fetchJSON(`/api/tenants/${tenantId}/api-keys`);
        el.innerHTML = `<div class="tenant-keys-inner">
            ${keys.length === 0 ? '<div class="text-dim" style="font-size:12px;">No API keys yet.</div>' : keys.map(k => `
                <div class="api-key-row">
                    <div>
                        <div class="api-key-label">${k.keyLabel}</div>
                        <div class="api-key-value mono">${k.apiKey}</div>
                    </div>
                    <button class="btn btn-sm" onclick="copyKey('${k.apiKey}', this)">Copy</button>
                </div>
            `).join('')}
            <div class="new-key-row">
                <input type="text" class="form-input" id="new-key-label-${tenantId}" placeholder="Key label (e.g. production)">
                <button class="btn btn-sm btn-primary" onclick="generateKey('${tenantId}')">Generate Key</button>
            </div>
        </div>`;
    } catch (err) {
        el.innerHTML = `<div class="tenant-keys-inner text-dim">Failed to load keys.</div>`;
    }
}

async function generateKey(tenantId) {
    const labelInput = document.getElementById(`new-key-label-${tenantId}`);
    const label = labelInput.value.trim() || 'unlabeled';

    try {
        await fetchJSON(`/api/tenants/${tenantId}/api-keys?label=${encodeURIComponent(label)}`, { method: 'POST' });
        loadApiKeys(tenantId);
    } catch (err) {
        alert('Failed to generate key: ' + err.message);
    }
}

function copyKey(key, btn) {
    navigator.clipboard.writeText(key).then(() => {
        const original = btn.textContent;
        btn.textContent = 'Copied!';
        setTimeout(() => btn.textContent = original, 1500);
    });
}

async function toggleTenantStatus(tenantId, isCurrentlyActive) {
    const action = isCurrentlyActive ? 'suspend' : 'reactivate';
    try {
        await fetchJSON(`/api/tenants/${tenantId}/${action}`, { method: 'POST' });
        loadTenants();
    } catch (err) {
        alert('Failed: ' + err.message);
    }
}

async function createTenant() {
    const name = document.getElementById('new-tenant-name').value.trim();
    const email = document.getElementById('new-tenant-email').value.trim();
    const resultEl = document.getElementById('create-tenant-result');

    if (!name || !email) {
        resultEl.textContent = 'Name and email are required.';
        resultEl.style.color = 'var(--danger)';
        return;
    }

    try {
        await fetchJSON('/api/tenants', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ tenantName: name, contactEmail: email })
        });
        document.getElementById('new-tenant-name').value = '';
        document.getElementById('new-tenant-email').value = '';
        resultEl.textContent = 'Tenant created.';
        resultEl.style.color = 'var(--success)';
        loadTenants();
    } catch (err) {
        resultEl.textContent = 'Failed to create tenant.';
        resultEl.style.color = 'var(--danger)';
    }
}

document.addEventListener('DOMContentLoaded', () => {
    loadTenants();
    document.getElementById('create-tenant-btn').addEventListener('click', createTenant);
});