const JOB_TYPES = [
    'SEND_EMAIL', 'DISCORD_ALERT', 'QR_CODE_GENERATOR', 'FILE_COMPRESSION',
    'DATA_EXPORT', 'DATABASE_CLEANUP', 'THUMBNAIL_GENERATOR', 'IMAGE_PROCESSING',
    'EXCEL_REPORT_GENERATOR', 'CSV_DATA_IMPORT', 'JSON_TO_EXCEL_CONVERTER',
    'WEB_SCRAPER', 'HEALTH_CHECK_MONITOR', 'PDF_INSIGHT_EXTRACTION', 'TEXT_SUMMARIZER'
];

let stepCount = 0;


function addStep() {
    stepCount++;
    const id = stepCount;
    const container = document.getElementById('steps-builder');

    const stepEl = document.createElement('div');
    stepEl.className = 'chain-step-card';
    stepEl.id = `step-${id}`;
    stepEl.innerHTML = `
        <div class="chain-step-number mono">${container.children.length + 1}</div>
        <div class="chain-step-fields">
            <select class="form-select step-type-select">
                ${JOB_TYPES.map(t => `<option value="${t}">${t}</option>`).join('')}
            </select>
            <input type="text" class="form-input step-payload-input" placeholder='{"key":"value"} or use {{previousResult.resultData}}'>
        </div>
        <button class="btn btn-sm btn-danger" onclick="removeStep(${id})">✕</button>
    `;
    container.appendChild(stepEl);
    renumberSteps();
}

function removeStep(id) {
    const el = document.getElementById(`step-${id}`);
    if (el) el.remove();
    renumberSteps();
}

function renumberSteps() {
    const cards = document.querySelectorAll('.chain-step-card');
    cards.forEach((card, i) => {
        card.querySelector('.chain-step-number').textContent = i + 1;
    });
    document.getElementById('submit-chain-btn').disabled = cards.length === 0;
}

async function submitChain() {
    const chainName = document.getElementById('chain-name-input').value.trim() || 'Untitled Chain';
    const cards = document.querySelectorAll('.chain-step-card');
    const resultEl = document.getElementById('chain-submit-result');

    if (cards.length === 0) {
        resultEl.textContent = 'Add at least one step.';
        resultEl.style.color = 'var(--danger)';
        return;
    }

    const steps = Array.from(cards).map(card => ({
        jobType: card.querySelector('.step-type-select').value,
        payloadTemplate: card.querySelector('.step-payload-input').value.trim()
    }));

    const invalid = steps.find(s => !s.payloadTemplate);
    if (invalid) {
        resultEl.textContent = 'Every step needs a payload.';
        resultEl.style.color = 'var(--danger)';
        return;
    }

    try {
        const chain = await fetchJSON('/api/chains', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ chainName, steps })
        });
        resultEl.textContent = `Chain submitted: ${chain.id}`;
        resultEl.style.color = 'var(--success)';
        trackChain(chain.id);
        loadRecentChains();
    } catch (err) {
        resultEl.textContent = 'Failed: ' + err.message;
        resultEl.style.color = 'var(--danger)';
    }
}

// Chains aren't listed via a single GET-all endpoint - tracking recently
// submitted ones in this browser session, same honest limitation pattern
// as the jobs page had before we added the real endpoint there.
function trackChain(id) {
    const tracked = JSON.parse(sessionStorage.getItem('trackedChainIds') || '[]');
    tracked.unshift(id);
    sessionStorage.setItem('trackedChainIds', JSON.stringify(tracked.slice(0, 20)));
}

async function loadRecentChains() {
    const tracked = JSON.parse(sessionStorage.getItem('trackedChainIds') || '[]');
    const container = document.getElementById('recent-chains');

    if (tracked.length === 0) {
        container.innerHTML = `<div class="text-dim" style="font-size:12.5px;">No chains submitted yet this session.</div>`;
        return;
    }

    const chains = await Promise.all(tracked.map(id => fetchJSON(`/api/chains/${id}`).catch(() => null)));

    container.innerHTML = chains.filter(c => c).map(chain => {
        const tone = chain.status === 'COMPLETED' ? 'success' : chain.status === 'FAILED' ? 'danger' : 'warning';
        return `
            <div class="chain-card" onclick="viewChainSteps('${chain.id}')">
                <div class="chain-card-top">
                    <div class="chain-card-name">${chain.chainName}</div>
                    <span class="badge badge-${tone}"><span class="badge-dot"></span>${chain.status}</span>
                </div>
                <div class="chain-card-progress text-dim mono">Step ${chain.currentStepOrder} of ${chain.totalSteps}</div>
                <div id="chain-steps-${chain.id}" class="chain-steps-detail"></div>
            </div>
        `;
    }).join('');
}

async function viewChainSteps(chainId) {
    const el = document.getElementById(`chain-steps-${chainId}`);
    if (el.classList.contains('expanded')) {
        el.classList.remove('expanded');
        return;
    }

    const steps = await fetchJSON(`/api/chains/${chainId}/steps`);
    el.innerHTML = steps.map(s => {
        const tone = s.stepStatus === 'SUCCESS' ? 'success' : s.stepStatus === 'PENDING' ? 'neutral' : 'danger';
        return `<div class="chain-step-row">
            <span class="mono">${s.stepOrder}.</span> ${s.jobType}
            <span class="badge badge-${tone}" style="margin-left:auto;">${s.stepStatus}</span>
        </div>`;
    }).join('');
    el.classList.add('expanded');
}

document.addEventListener('DOMContentLoaded', () => {
    document.getElementById('add-step-btn').addEventListener('click', addStep);
    document.getElementById('submit-chain-btn').addEventListener('click', submitChain);
    addStep(); // start with one step visible
    loadRecentChains();
    setInterval(loadRecentChains, 6000);
});