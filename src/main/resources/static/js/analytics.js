let charts = {};
let currentSummary = null;
let liveCounterAnimating = false;

async function fetchJSON(url) {
    const res = await fetch(url);
    if (!res.ok) throw new Error(`Request failed: ${res.status}`);
    return res.json();
}

function animateNumber(el, from, to, suffix = '') {
    const duration = 600;
    const start = performance.now();
    function tick(now) {
        const progress = Math.min((now - start) / duration, 1);
        const eased = 1 - Math.pow(1 - progress, 3);
        const value = Math.round(from + (to - from) * eased);
        el.textContent = value.toLocaleString() + suffix;
        if (progress < 1) requestAnimationFrame(tick);
    }
    requestAnimationFrame(tick);
}

function animateDecimal(el, from, to, suffix = '') {
    const duration = 600;
    const start = performance.now();
    function tick(now) {
        const progress = Math.min((now - start) / duration, 1);
        const eased = 1 - Math.pow(1 - progress, 3);
        const value = from + (to - from) * eased;
        el.textContent = value.toFixed(1) + suffix;
        if (progress < 1) requestAnimationFrame(tick);
    }
    requestAnimationFrame(tick);
}

async function loadAnalytics() {
    try {
        const summary = await fetchJSON('/api/analytics/summary');
        const previous = currentSummary;
        currentSummary = summary;

        renderSummaryStats(summary, previous);
        renderCharts(summary);
        await renderTypeBreakdown();
        pulseLiveBadge();
    } catch (err) {
        console.error('Failed to load analytics', err);
    }
}

function renderSummaryStats(summary, previous) {
    const totalEl = document.getElementById('stat-total');
    const rateEl = document.getElementById('stat-success-rate');
    const timeEl = document.getElementById('stat-avg-time');
    const failedEl = document.getElementById('stat-failed');

    animateNumber(totalEl, previous ? previous.totalSubmitted : 0, summary.totalSubmitted);
    animateDecimal(rateEl, previous ? previous.successRatePercent : 0, summary.successRatePercent, '%');
    animateNumber(timeEl, previous ? Math.round(previous.avgExecutionTimeMs) : 0, Math.round(summary.avgExecutionTimeMs), 'ms');
    animateNumber(failedEl, previous ? previous.totalFailed : 0, summary.totalFailed);

    // Trend deltas
    if (previous) {
        showDelta('delta-total', summary.totalSubmitted - previous.totalSubmitted);
        showDelta('delta-failed', summary.totalFailed - previous.totalFailed, true);
    }

    // Success rate ring color reflects health
    const rateCard = document.getElementById('card-success-rate');
    rateCard.classList.remove('stat-card-good', 'stat-card-warn', 'stat-card-bad');
    if (summary.successRatePercent >= 90) rateCard.classList.add('stat-card-good');
    else if (summary.successRatePercent >= 70) rateCard.classList.add('stat-card-warn');
    else if (summary.totalSubmitted > 0) rateCard.classList.add('stat-card-bad');
}

function showDelta(elId, delta, inverse = false) {
    const el = document.getElementById(elId);
    if (delta === 0) { el.textContent = ''; return; }
    const positive = delta > 0;
    const good = inverse ? !positive : positive;
    el.innerHTML = `<span class="${good ? 'delta-up' : 'delta-down'}">${positive ? '+' : ''}${delta} since refresh</span>`;
}

function pulseLiveBadge() {
    const badge = document.getElementById('live-pulse');
    badge.classList.remove('flash');
    requestAnimationFrame(() => badge.classList.add('flash'));
}

function renderCharts(summary) {
    const ctx1 = document.getElementById('outcome-chart');
    if (charts.outcome) charts.outcome.destroy();
    charts.outcome = new Chart(ctx1, {
        type: 'doughnut',
        data: {
            labels: ['Succeeded', 'Failed'],
            datasets: [{
                data: [summary.totalSucceeded, summary.totalFailed],
                backgroundColor: ['#34D399', '#F87171'],
                borderWidth: 0,
                hoverOffset: 8
            }]
        },
        options: {
         maintainAspectRatio: false,
            animation: { animateRotate: true, duration: 700 },
            plugins: {
                legend: { position: 'bottom', labels: { color: '#8B98A9', font: { family: 'Inter', size: 12 }, padding: 16 } },
                tooltip: {
                    backgroundColor: '#1F2937',
                    titleColor: '#E2E8F0',
                    bodyColor: '#8B98A9',
                    borderColor: '#2D3748',
                    borderWidth: 1,
                    padding: 10,
                    callbacks: {
                        label: (ctx) => {
                            const total = summary.totalSucceeded + summary.totalFailed;
                            const pct = total > 0 ? ((ctx.parsed / total) * 100).toFixed(1) : 0;
                            return ` ${ctx.label}: ${ctx.parsed} (${pct}%)`;
                        }
                    }
                }
            },
            cutout: '70%',
            onHover: (event, elements) => {
                event.native.target.style.cursor = elements.length ? 'pointer' : 'default';
            }
        }
    });

    const ctx2 = document.getElementById('volume-chart');
    if (charts.volume) charts.volume.destroy();
    charts.volume = new Chart(ctx2, {
        type: 'bar',
        data: {
            labels: ['Submitted', 'Succeeded', 'Failed'],
            datasets: [{
                data: [summary.totalSubmitted, summary.totalSucceeded, summary.totalFailed],
                backgroundColor: ['#5B8DEF', '#34D399', '#F87171'],
                borderRadius: 6,
                barThickness: 44
            }]
        },
        options: {
        maintainAspectRatio: false,
            animation: { duration: 700, easing: 'easeOutQuart' },
            plugins: {
                legend: { display: false },
                tooltip: {
                    backgroundColor: '#1F2937',
                    titleColor: '#E2E8F0',
                    bodyColor: '#8B98A9',
                    borderColor: '#2D3748',
                    borderWidth: 1,
                    padding: 10
                }
            },
            scales: {
                x: { grid: { display: false }, ticks: { color: '#8B98A9', font: { family: 'Inter', size: 12 } } },
                y: { grid: { color: '#2D3748' }, ticks: { color: '#8B98A9', font: { family: 'JetBrains Mono', size: 11 } } }
            }
        }
    });
}

let activeTypeFilter = null;

async function renderTypeBreakdown() {
    const jobs = await fetchJSON('/api/jobs');
    const byType = {};
    jobs.forEach(j => {
        if (!byType[j.type]) byType[j.type] = { total: 0, success: 0, failed: 0 };
        byType[j.type].total++;
        if (j.status === 'SUCCESS') byType[j.type].success++;
        if (['FAILED', 'DEAD'].includes(j.status)) byType[j.type].failed++;
    });

    const rows = Object.entries(byType).sort((a, b) => b[1].total - a[1].total);
    const container = document.getElementById('type-breakdown');

    if (rows.length === 0) {
        container.innerHTML = `<div class="text-dim" style="font-size:12.5px; padding:20px 0;">No job data yet — submit a job to see its breakdown here.</div>`;
        return;
    }

    container.innerHTML = rows.map(([type, stats]) => {
        const rate = stats.total > 0 ? Math.round((stats.success / stats.total) * 100) : 0;
        const isActive = activeTypeFilter === type;
        return `
            <div class="type-row ${isActive ? 'type-row-active' : ''}" onclick="toggleTypeFilter('${type}')">
                <div class="type-row-name mono">${type}</div>
                <div class="type-row-bar-track">
                    <div class="type-row-bar-fill" style="width:${rate}%"></div>
                </div>
                <div class="type-row-rate mono">${rate}%</div>
                <div class="type-row-count mono text-dim">${stats.total}</div>
            </div>
        `;
    }).join('');
}

function toggleTypeFilter(type) {
    activeTypeFilter = activeTypeFilter === type ? null : type;
    renderTypeBreakdown();
}

document.addEventListener('DOMContentLoaded', () => {
    loadAnalytics();
    setInterval(loadAnalytics, 8000);

    document.getElementById('range-select').addEventListener('change', async (e) => {
        const hours = parseInt(e.target.value);
        const end = new Date().toISOString();
        const start = new Date(Date.now() - hours * 3600000).toISOString();
        const summary = await fetchJSON(`/api/analytics/summary?start=${start}&end=${end}`);
        const previous = currentSummary;
        currentSummary = summary;
        renderSummaryStats(summary, previous);
        renderCharts(summary);
    });
});