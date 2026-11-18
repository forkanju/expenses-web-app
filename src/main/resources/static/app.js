const expenseForm = document.querySelector('#expenseForm');
const categoryForm = document.querySelector('#categoryForm');
const expenseList = document.querySelector('#expenseList');
const categoryList = document.querySelector('#categoryList');
const expenseCategory = document.querySelector('#expenseCategory');
const categoryFilter = document.querySelector('#categoryFilter');
const fromFilter = document.querySelector('#fromFilter');
const toFilter = document.querySelector('#toFilter');
const categoryDialog = document.querySelector('#categoryDialog');
const categoryName = document.querySelector('#categoryName');
const categoryMessage = document.querySelector('#categoryMessage');
const formMessage = document.querySelector('#formMessage');
const totalAmount = document.querySelector('#totalAmount');
const totalItems = document.querySelector('#totalItems');
const topCategory = document.querySelector('#topCategory');
const listSubtitle = document.querySelector('#listSubtitle');

// Manage Expenses Total Elements
const manageTotalAmount = document.querySelector('#manageTotalAmount');
const addExpenseTotalPill = document.querySelector('#addExpenseTotalPill');

// Dashboard & KPI Elements
const kpiTotalAmount = document.querySelector('#kpiTotalAmount');
const kpiTotalItems = document.querySelector('#kpiTotalItems');
const kpiAvgAmount = document.querySelector('#kpiAvgAmount');
const kpiAvgSub = document.querySelector('#kpiAvgSub');
const kpiHighestAmount = document.querySelector('#kpiHighestAmount');
const kpiHighestTitle = document.querySelector('#kpiHighestTitle');
const kpiTopCategory = document.querySelector('#kpiTopCategory');
const kpiTopCategoryShare = document.querySelector('#kpiTopCategoryShare');
const categoryBreakdownReport = document.querySelector('#categoryBreakdownReport');
const spendingTimelineChart = document.querySelector('#spendingTimelineChart');
const topExpensesReport = document.querySelector('#topExpensesReport');

// View Switching
const viewDashboardBtn = document.querySelector('#viewDashboardBtn');
const viewExpensesBtn = document.querySelector('#viewExpensesBtn');
const dashboardSection = document.querySelector('#dashboardSection');
const expensesSection = document.querySelector('#expensesSection');
const quickDatePresets = document.querySelector('#quickDatePresets');

// Category Panel Alert Elements
const categoryPanelAlert = document.querySelector('#categoryPanelAlert');
const dismissCategoryAlert = document.querySelector('#dismissCategoryAlert');

// Edit Expense Modal Elements
const editExpenseDialog = document.querySelector('#editExpenseDialog');
const editExpenseForm = document.querySelector('#editExpenseForm');
const editExpenseId = document.querySelector('#editExpenseId');
const editExpenseTitle = document.querySelector('#editExpenseTitle');
const editExpenseAmount = document.querySelector('#editExpenseAmount');
const editExpenseCategory = document.querySelector('#editExpenseCategory');
const editExpenseDate = document.querySelector('#editExpenseDate');
const editExpenseNote = document.querySelector('#editExpenseNote');
const editExpenseMessage = document.querySelector('#editExpenseMessage');
const cancelEditExpenseDialog = document.querySelector('#cancelEditExpenseDialog');

// Profile Trigger & Card Elements
const profileDropdownWrapper = document.querySelector('#profileDropdownWrapper');
const userProfile = document.querySelector('#userProfile');
const userAvatar = document.querySelector('#userAvatar');
const userName = document.querySelector('#userName');
const profileCard = document.querySelector('#profileCard');
const cardUserAvatar = document.querySelector('#cardUserAvatar');
const cardUserName = document.querySelector('#cardUserName');
const cardUserEmail = document.querySelector('#cardUserEmail');
const cardUserId = document.querySelector('#cardUserId');
const cardEmailVerified = document.querySelector('#cardEmailVerified');
const cardTotalAmount = document.querySelector('#cardTotalAmount');
const cardTotalItems = document.querySelector('#cardTotalItems');
const loginLinkBtn = document.querySelector('#loginLinkBtn');

let currentExpenses = [];

const money = {
  symbol: '৳',
  format(val) {
    const num = Number(val) || 0;
    return `${this.symbol}${num.toLocaleString('en-US', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`;
  }
};
let expenseLoadId = 0;

// Set today's date in header & default form date
document.querySelector('#today').textContent = new Intl.DateTimeFormat('en-GB', { dateStyle: 'full' }).format(new Date());
if (expenseForm && expenseForm.expenseDate) {
  expenseForm.expenseDate.value = new Date().toISOString().slice(0, 10);
}

// Color palettes for category breakdown bars
const PALETTE = [
  'linear-gradient(90deg, #0f766e 0%, #10b981 100%)',
  'linear-gradient(90deg, #2563eb 0%, #60a5fa 100%)',
  'linear-gradient(90deg, #7c3aed 0%, #a78bfa 100%)',
  'linear-gradient(90deg, #d97706 0%, #fbbf24 100%)',
  'linear-gradient(90deg, #e11d48 0%, #fb7185 100%)',
  'linear-gradient(90deg, #0284c7 0%, #38bdf8 100%)',
  'linear-gradient(90deg, #4f46e5 0%, #818cf8 100%)'
];

/* ---------------------------------------------------- */
/* Toast Notification System                            */
/* ---------------------------------------------------- */
function showToast(title, description, type = 'error') {
  const container = document.querySelector('#toastContainer');
  if (!container) return;

  const toast = document.createElement('div');
  toast.className = `toast toast-${type}`;
  toast.innerHTML = `
    <div class="toast-icon">
      ${type === 'success' ? `
        <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round">
          <polyline points="20 6 9 17 4 12"/>
        </svg>
      ` : `
        <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round">
          <circle cx="12" cy="12" r="10"/><line x1="12" y1="8" x2="12" y2="12"/><line x1="12" y1="16" x2="12.01" y2="16"/>
        </svg>
      `}
    </div>
    <div class="toast-body">
      <div class="toast-title">${escapeHtml(title)}</div>
      <div class="toast-desc">${escapeHtml(description)}</div>
    </div>
    <button type="button" class="toast-close" aria-label="Dismiss">&times;</button>
  `;

  const closeBtn = toast.querySelector('.toast-close');
  const removeToast = () => {
    toast.style.opacity = '0';
    toast.style.transform = 'translateY(-10px)';
    setTimeout(() => toast.remove(), 250);
  };

  closeBtn.addEventListener('click', removeToast);
  container.appendChild(toast);

  setTimeout(removeToast, 5000);
}

function showCategoryAlert(title, desc) {
  if (!categoryPanelAlert) return;
  categoryPanelAlert.querySelector('.alert-title').textContent = title;
  categoryPanelAlert.querySelector('.alert-desc').textContent = desc;
  categoryPanelAlert.style.display = 'flex';
}

function hideCategoryAlert() {
  if (categoryPanelAlert) categoryPanelAlert.style.display = 'none';
}

if (dismissCategoryAlert) {
  dismissCategoryAlert.addEventListener('click', hideCategoryAlert);
}

/* ---------------------------------------------------- */
/* CSRF & Secure API Fetch Helper                       */
/* ---------------------------------------------------- */
window.csrfToken = null;

function getCsrfToken() {
  if (window.csrfToken) {
    return window.csrfToken;
  }
  const match = document.cookie.match(/(?:^|;\s*)XSRF-TOKEN=([^;]+)/);
  return match ? decodeURIComponent(match[1]) : '';
}

async function apiFetch(url, options = {}, isRetry = false) {
  const method = (options.method || 'GET').toUpperCase();
  const headers = Object.assign({}, options.headers || {});
  if (['POST', 'PUT', 'DELETE', 'PATCH'].includes(method)) {
    const csrfToken = getCsrfToken();
    if (csrfToken) {
      headers['X-XSRF-TOKEN'] = csrfToken;
    }
  }
  const response = await fetch(url, Object.assign({}, options, { headers }));

  const tokenHeader = response.headers.get('X-CSRF-TOKEN') || response.headers.get('x-csrf-token');
  if (tokenHeader) {
    window.csrfToken = tokenHeader;
  }

  if (response.status === 401) {
    window.location.href = '/login?unauthorized=true';
    throw new Error('Unauthorized');
  }

  if (response.status === 403 && !isRetry && ['POST', 'PUT', 'DELETE', 'PATCH'].includes(method)) {
    try {
      const authRes = await fetch('/api/auth/me');
      if (authRes.ok) {
        const authData = await authRes.json();
        if (authData.csrfToken) {
          window.csrfToken = authData.csrfToken;
        }
        return await apiFetch(url, options, true);
      }
    } catch (e) {
      console.warn('CSRF refresh attempt failed', e);
    }
  }

  return response;
}

/* ---------------------------------------------------- */
/* Data Fetching & Querying                             */
/* ---------------------------------------------------- */
function expenseQuery() {
  const params = new URLSearchParams();
  const values = { category: categoryFilter.value, from: fromFilter.value, to: toFilter.value };
  Object.entries(values).forEach(([key, value]) => value && params.set(key, value));
  return params.toString();
}

async function loadCategories() {
  const response = await apiFetch('/api/categories');
  if (!response.ok) throw new Error('Could not load categories.');
  renderCategories(await response.json());
}

function renderCategories(categories) {
  const selectedExpense = expenseCategory.value;
  const selectedFilter = categoryFilter.value;
  const options = categories.map(category => `<option value="${escapeHtml(category.name)}">${escapeHtml(category.name)}</option>`).join('');
  expenseCategory.innerHTML = `<option value="">Select category</option>${options}`;
  categoryFilter.innerHTML = `<option value="">All categories</option>${options}`;
  expenseCategory.value = categories.some(category => category.name === selectedExpense) ? selectedExpense : '';
  categoryFilter.value = categories.some(category => category.name === selectedFilter) ? selectedFilter : '';
  if (editExpenseCategory) {
    const selectedEdit = editExpenseCategory.value;
    editExpenseCategory.innerHTML = `<option value="">Select category</option>${options}`;
    if (selectedEdit && categories.some(category => category.name === selectedEdit)) {
      editExpenseCategory.value = selectedEdit;
    }
  }
  categoryList.innerHTML = categories.length ? categories.map(category => `
    <div class="category-item">
      <span class="category-name">${escapeHtml(category.name)}</span>
      <span class="category-actions">
        <button type="button" data-action="edit" data-id="${category.id}" data-name="${escapeHtml(category.name)}" title="Rename category">Rename</button>
        <button class="remove-category" type="button" data-action="delete" data-id="${category.id}" data-name="${escapeHtml(category.name)}" title="Delete category">Delete</button>
      </span>
    </div>`).join('') : '<p class="empty">No categories yet. Click + to add one.</p>';
}

async function loadExpenses() {
  const loadId = ++expenseLoadId;
  const suffix = expenseQuery();
  const [expenseResponse, summaryResponse] = await Promise.all([
    apiFetch(`/api/expenses${suffix ? `?${suffix}` : ''}`),
    apiFetch(`/api/expenses/summary${suffix ? `?${suffix}` : ''}`)
  ]);
  if (!expenseResponse.ok || !summaryResponse.ok) throw new Error('Could not load expenses.');
  const [summary, expenses] = await Promise.all([summaryResponse.json(), expenseResponse.json()]);
  if (loadId !== expenseLoadId) return;

  currentExpenses = expenses;

  renderSummary(summary);
  renderDashboard(expenses, summary);
  renderExpenses(expenses);
}

function renderSummary(summary) {
  const total = Number(summary.totalAmount) || 0;
  const items = Number(summary.totalItems) || 0;
  totalAmount.textContent = money.format(total);
  totalItems.textContent = items;
  const top = Object.entries(summary.totalByCategory || {}).sort((a, b) => Number(b[1]) - Number(a[1]))[0];
  topCategory.textContent = top ? top[0] : '—';
  if (cardTotalAmount) cardTotalAmount.textContent = money.format(total);
  if (cardTotalItems) cardTotalItems.textContent = items;

  // Update Manage Expenses view total highlights
  if (manageTotalAmount) manageTotalAmount.textContent = money.format(total);
  if (addExpenseTotalPill) {
    addExpenseTotalPill.title = `Total: ${money.format(total)} (${items} transaction${items === 1 ? '' : 's'})`;
  }
}

function renderDashboard(expenses, summary) {
  const total = Number(summary.totalAmount) || 0;
  const items = Number(summary.totalItems) || 0;

  // Daily Average calculation:
  // E.g. If today is Nov 16, calculate average from Nov 1 to Nov 16 (divide total by 16)
  const now = new Date();
  const currentDayOfMonth = now.getDate();
  const monthName = now.toLocaleString('en-US', { month: 'short' });
  let daysCount = Math.max(1, currentDayOfMonth);
  let subText = `per day (1–${currentDayOfMonth} ${monthName}: ${daysCount} days)`;

  if (fromFilter.value && toFilter.value) {
    const dFrom = new Date(`${fromFilter.value}T00:00:00`);
    const dTo = new Date(`${toFilter.value}T00:00:00`);
    const diffDays = Math.round((dTo - dFrom) / (1000 * 60 * 60 * 24)) + 1;
    if (diffDays > 0) {
      daysCount = diffDays;
      subText = `per day (over ${daysCount} days)`;
    }
  } else if (fromFilter.value) {
    const dFrom = new Date(`${fromFilter.value}T00:00:00`);
    const diffDays = Math.round((now - dFrom) / (1000 * 60 * 60 * 24)) + 1;
    if (diffDays > 0) {
      daysCount = diffDays;
      subText = `per day (over ${daysCount} days)`;
    }
  }

  const avgPerDay = total > 0 && daysCount > 0 ? (total / daysCount) : 0;

  // 1. KPIs
  kpiTotalAmount.textContent = money.format(total);
  kpiTotalItems.textContent = `${items} transaction${items === 1 ? '' : 's'}`;
  kpiAvgAmount.textContent = money.format(avgPerDay);
  if (kpiAvgSub) {
    kpiAvgSub.textContent = total > 0 ? subText : 'per day (0 records)';
  }

  const sortedByAmount = [...expenses].sort((a, b) => Number(b.amount) - Number(a.amount));
  const highest = sortedByAmount[0];

  if (highest) {
    kpiHighestAmount.textContent = money.format(highest.amount);
    const displayTitle = getExpenseTitle(highest);
    if (displayTitle.toLowerCase() !== highest.category.toLowerCase()) {
      kpiHighestTitle.textContent = `${displayTitle} (${highest.category})`;
    } else {
      kpiHighestTitle.textContent = highest.category;
    }
  } else {
    kpiHighestAmount.textContent = money.format(0);
    kpiHighestTitle.textContent = 'No records';
  }

  const categoryEntries = Object.entries(summary.totalByCategory || {}).sort((a, b) => Number(b[1]) - Number(a[1]));
  const top = categoryEntries[0];

  if (top && total > 0) {
    const topShare = ((Number(top[1]) / total) * 100).toFixed(1);
    kpiTopCategory.textContent = top[0];
    kpiTopCategoryShare.textContent = `${money.format(top[1])} (${topShare}% share)`;
  } else {
    kpiTopCategory.textContent = '—';
    kpiTopCategoryShare.textContent = 'No records';
  }

  // 2. Category Breakdown Report
  if (!categoryEntries.length) {
    categoryBreakdownReport.innerHTML = '<p class="empty">No category data available for this range.</p>';
  } else {
    categoryBreakdownReport.innerHTML = categoryEntries.map(([catName, catTotal], idx) => {
      const catAmount = Number(catTotal);
      const percentage = total > 0 ? ((catAmount / total) * 100).toFixed(1) : '0';
      const count = expenses.filter(e => e.category.toLowerCase() === catName.toLowerCase()).length;
      const gradient = PALETTE[idx % PALETTE.length];

      return `
        <div class="breakdown-item">
          <div class="breakdown-info">
            <div class="breakdown-name-group">
              <span class="breakdown-name">${escapeHtml(catName)}</span>
              <span class="breakdown-count">${count} ${count === 1 ? 'entry' : 'entries'}</span>
            </div>
            <div class="breakdown-stats">
              <span class="breakdown-amount">${money.format(catAmount)}</span>
              <span class="breakdown-percentage">${percentage}%</span>
            </div>
          </div>
          <div class="progress-track" aria-hidden="true">
            <div class="progress-fill" style="width: ${percentage}%; background: ${gradient};"></div>
          </div>
        </div>
      `;
    }).join('');
  }

  // 3. Spending Timeline Chart
  renderTimelineChart(expenses);

  // 4. Top 5 Highest Expenses Table
  if (!sortedByAmount.length) {
    topExpensesReport.innerHTML = '<p class="empty">No expenses logged yet.</p>';
  } else {
    const top5 = sortedByAmount.slice(0, 5);
    topExpensesReport.innerHTML = top5.map((expense, idx) => {
      const rank = idx + 1;
      const rankClass = rank <= 3 ? `rank-${rank}` : '';
      const displayTitle = getExpenseTitle(expense);
      return `
        <div class="top-expense-row">
          <div class="top-expense-left">
            <div class="rank-pill ${rankClass}">#${rank}</div>
            <div class="top-expense-title-group">
              <span class="top-expense-title">${escapeHtml(displayTitle)}</span>
              <div class="top-expense-sub">
                <span class="category-badge">${escapeHtml(expense.category)}</span>
                <span>${formatDate(expense.expenseDate)}</span>
              </div>
            </div>
          </div>
          <div class="top-expense-amount">${money.format(expense.amount)}</div>
        </div>
      `;
    }).join('');
  }
}

function renderTimelineChart(expenses) {
  if (!expenses.length) {
    spendingTimelineChart.innerHTML = '<p class="empty">No activity to chart for this period.</p>';
    return;
  }

  const dateMap = new Map();
  expenses.forEach(e => {
    const current = dateMap.get(e.expenseDate) || 0;
    dateMap.set(e.expenseDate, current + Number(e.amount));
  });

  const sortedDates = Array.from(dateMap.keys()).sort();
  const displayDates = sortedDates.slice(-10);
  const maxVal = Math.max(...displayDates.map(d => dateMap.get(d)), 1);

  spendingTimelineChart.innerHTML = `
    <div class="chart-bars-wrap">
      ${displayDates.map(date => {
        const val = dateMap.get(date);
        const heightPct = Math.max(Math.round((val / maxVal) * 100), 8);
        const dayLabel = formatShortDate(date);

        // Threshold coloring:
        // > 500 ৳: Red
        // > 300 ৳: Orange
        // > 100 ৳: Yellow
        // <= 100 ৳: Default Teal
        let colorClass = 'bar-default';
        if (val > 500) {
          colorClass = 'bar-red';
        } else if (val > 300) {
          colorClass = 'bar-orange';
        } else if (val > 100) {
          colorClass = 'bar-yellow';
        }

        return `
          <div class="chart-col">
            <div class="chart-tooltip">${escapeHtml(formatDate(date))}: ${money.format(val)}</div>
            <div class="chart-bar-outer">
              <div class="chart-bar-inner ${colorClass}" style="height: ${heightPct}%;"></div>
            </div>
            <span class="chart-x-label">${dayLabel}</span>
          </div>
        `;
      }).join('')}
    </div>
    <div class="chart-legend">
      <span class="legend-item"><span class="legend-dot bar-default"></span>&le; ${money.symbol}100</span>
      <span class="legend-item"><span class="legend-dot bar-yellow"></span>&gt; ${money.symbol}100</span>
      <span class="legend-item"><span class="legend-dot bar-orange"></span>&gt; ${money.symbol}300</span>
      <span class="legend-item"><span class="legend-dot bar-red"></span>&gt; ${money.symbol}500</span>
    </div>
  `;
}

function renderExpenses(expenses) {
  listSubtitle.textContent = `${expenses.length} transaction${expenses.length === 1 ? '' : 's'} recorded`;
  if (!expenses.length) {
    expenseList.innerHTML = `
      <div class="empty-state">
        <div class="empty-icon">
          <svg width="28" height="28" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="10"/><path d="M16 16s-1.5-2-4-2-4 2-4 2"/><line x1="9" y1="9" x2="9.01" y2="9"/><line x1="15" y1="9" x2="15.01" y2="9"/></svg>
        </div>
        <p class="empty-title">No transactions found</p>
        <p class="empty-desc">Add a new expense or adjust your filters above.</p>
      </div>`;
    return;
  }

  expenseList.innerHTML = expenses
    .sort((a, b) => b.expenseDate.localeCompare(a.expenseDate))
    .map(expense => {
      const displayTitle = getExpenseTitle(expense);
      const hasSeparateNote = expense.note && expense.note.trim() && expense.note.trim().toLowerCase() !== displayTitle.toLowerCase();
      return `
      <article class="expense-item">
        <div class="expense-primary">
          <div class="expense-header-line">
            <span class="expense-title">${escapeHtml(displayTitle)}</span>
            <span class="category-badge">${escapeHtml(expense.category)}</span>
          </div>
          <div class="expense-meta">
            <span class="expense-date">
              <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="4" width="18" height="18" rx="2" ry="2"/><line x1="16" y1="2" x2="16" y2="6"/><line x1="8" y1="2" x2="8" y2="6"/><line x1="3" y1="10" x2="21" y2="10"/></svg>
              ${formatDate(expense.expenseDate)}
            </span>
            ${hasSeparateNote ? `<span class="expense-note" title="${escapeHtml(expense.note)}">
              <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z"/></svg>
              ${escapeHtml(expense.note)}
            </span>` : ''}
          </div>
        </div>
        <div class="expense-secondary">
          <div class="expense-amount">${money.format(expense.amount)}</div>
          <div class="expense-actions">
            <button class="action-btn edit-btn" type="button" data-action="edit" data-id="${expense.id}" aria-label="Edit expense" title="Edit expense">
              <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                <path d="M11 4H4a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2v-7"/>
                <path d="M18.5 2.5a2.121 2.121 0 0 1 3 3L12 15l-4 1 1-4 9.5-9.5z"/>
              </svg>
            </button>
            <button class="action-btn delete-btn" type="button" data-action="delete" data-id="${expense.id}" aria-label="Delete expense" title="Delete expense">
              <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                <polyline points="3 6 5 6 21 6"/>
                <path d="M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6m3 0V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"/>
                <line x1="10" y1="11" x2="10" y2="17"/>
                <line x1="14" y1="11" x2="14" y2="17"/>
              </svg>
            </button>
          </div>
        </div>
      </article>`;
    }).join('');
}

function getExpenseTitle(expense) {
  if (expense.note && expense.note.trim()) {
    return expense.note.trim();
  }
  return expense.category || expense.title || 'Expense';
}

function formatDate(date) {
  return new Intl.DateTimeFormat('en-GB', { day: 'numeric', month: 'short', year: 'numeric' }).format(new Date(`${date}T00:00:00`));
}

function formatShortDate(date) {
  return new Intl.DateTimeFormat('en-GB', { day: 'numeric', month: 'short' }).format(new Date(`${date}T00:00:00`));
}

function escapeHtml(value) {
  const element = document.createElement('span');
  element.textContent = value;
  return element.innerHTML;
}

async function errorMessage(response, fallback) {
  const body = await response.json().catch(() => ({}));
  return body.message || fallback;
}

// Form Handlers
expenseForm.addEventListener('submit', async event => {
  event.preventDefault();
  formMessage.textContent = '';
  const data = Object.fromEntries(new FormData(expenseForm));
  data.amount = Number(data.amount);
  data.title = (data.note && data.note.trim()) ? data.note.trim() : data.category;
  try {
    const response = await apiFetch('/api/expenses', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(data)
    });
    if (!response.ok) throw new Error(await errorMessage(response, 'Could not add the expense.'));
    expenseForm.reset();
    expenseForm.expenseDate.value = new Date().toISOString().slice(0, 10);
    showToast('Expense Added', `"${data.title}" was recorded successfully.`, 'success');
    await loadExpenses();
  } catch (error) {
    formMessage.textContent = error.message;
    showToast('Failed to Add Expense', error.message, 'error');
  }
});

categoryForm.addEventListener('submit', async event => {
  event.preventDefault();
  categoryMessage.textContent = '';
  try {
    const response = await apiFetch('/api/categories', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ name: categoryName.value })
    });
    if (!response.ok) throw new Error(await errorMessage(response, 'Could not save category.'));
    const category = await response.json();
    await loadCategories();
    expenseCategory.value = category.name;
    categoryForm.reset();
    closeCategoryDialog();
    showToast('Category Created', `Category "${category.name}" was added.`, 'success');
  } catch (error) {
    categoryMessage.textContent = error.message;
  }
});

// Category Dialog Handlers
document.querySelector('#openCategoryDialog').addEventListener('click', () => {
  categoryMessage.textContent = '';
  if (typeof categoryDialog.showModal === 'function') {
    categoryDialog.showModal();
  } else {
    categoryDialog.classList.add('dialog-fallback-open');
    categoryDialog.setAttribute('open', '');
  }
  categoryName.focus();
});

function closeCategoryDialog() {
  if (typeof categoryDialog.close === 'function' && categoryDialog.open) {
    categoryDialog.close();
  } else {
    categoryDialog.removeAttribute('open');
  }
  categoryDialog.classList.remove('dialog-fallback-open');
}

document.querySelector('#cancelCategoryDialog').addEventListener('click', closeCategoryDialog);

categoryDialog.addEventListener('click', event => {
  if (event.target === categoryDialog) closeCategoryDialog();
});

document.addEventListener('keydown', event => {
  if (event.key === 'Escape' && categoryDialog.classList.contains('dialog-fallback-open')) {
    closeCategoryDialog();
  }
});

// Category List Actions (Rename / Delete)
categoryList.addEventListener('click', async event => {
  const target = event.target.closest('[data-action]');
  if (!target) return;
  const { action, id, name } = target.dataset;
  if (!action) return;

  hideCategoryAlert();

  if (action === 'edit') {
    const updatedName = window.prompt('Rename category to:', name);
    if (!updatedName?.trim()) return;
    try {
      const response = await apiFetch(`/api/categories/${id}`, {
        method: 'PUT',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ name: updatedName.trim() })
      });
      if (!response.ok) {
        const msg = await errorMessage(response, 'Could not update category.');
        showToast('Rename Failed', msg, 'error');
        showCategoryAlert('Rename Failed', msg);
        return;
      }
      showToast('Category Renamed', `Renamed to "${updatedName.trim()}".`, 'success');
      await loadCategories();
      await loadExpenses();
    } catch (err) {
      showToast('Error', err.message, 'error');
    }
  } else if (action === 'delete') {
    if (!window.confirm(`Are you sure you want to delete category "${name || ''}"?`)) return;

    try {
      const response = await apiFetch(`/api/categories/${id}`, { method: 'DELETE' });

      if (!response.ok) {
        if (response.status === 409) {
          const title = 'Category already used!';
          const desc = `The category "${name || ''}" is already used in one or more expenses and cannot be deleted.`;
          showToast(title, desc, 'error');
          showCategoryAlert(title, desc);
          return;
        }
        const msg = await errorMessage(response, 'Could not delete category.');
        showToast('Cannot Delete', msg, 'error');
        showCategoryAlert('Cannot Delete', msg);
        return;
      }

      showToast('Category Deleted', `Category "${name || ''}" was removed.`, 'success');
      await loadCategories();
      await loadExpenses();
    } catch (err) {
      showToast('Network Error', err.message, 'error');
    }
  }
});

// Filters
for (const filter of [categoryFilter, fromFilter, toFilter]) {
  filter.addEventListener('change', () => {
    document.querySelectorAll('.preset-btn').forEach(btn => btn.classList.remove('active'));
    loadExpenses().catch(showLoadError);
  });
}

// Edit Expense Modal Handlers
function openEditExpenseModal(id) {
  const expense = currentExpenses.find(e => String(e.id) === String(id));
  if (!expense) return;

  editExpenseId.value = expense.id;
  editExpenseTitle.value = expense.title;
  editExpenseAmount.value = expense.amount;
  editExpenseCategory.value = expense.category;
  editExpenseDate.value = expense.expenseDate;
  editExpenseNote.value = expense.note || '';
  editExpenseMessage.textContent = '';

  if (typeof editExpenseDialog.showModal === 'function') {
    editExpenseDialog.showModal();
  } else {
    editExpenseDialog.classList.add('dialog-fallback-open');
    editExpenseDialog.setAttribute('open', '');
  }
  editExpenseAmount.focus();
}

function closeEditExpenseModal() {
  if (typeof editExpenseDialog.close === 'function' && editExpenseDialog.open) {
    editExpenseDialog.close();
  } else {
    editExpenseDialog.removeAttribute('open');
  }
  editExpenseDialog.classList.remove('dialog-fallback-open');
}

if (cancelEditExpenseDialog) {
  cancelEditExpenseDialog.addEventListener('click', closeEditExpenseModal);
}

if (editExpenseDialog) {
  editExpenseDialog.addEventListener('click', event => {
    if (event.target === editExpenseDialog) closeEditExpenseModal();
  });
}

document.addEventListener('keydown', event => {
  if (event.key === 'Escape' && editExpenseDialog && editExpenseDialog.classList.contains('dialog-fallback-open')) {
    closeEditExpenseModal();
  }
});

if (editExpenseForm) {
  editExpenseForm.addEventListener('submit', async event => {
    event.preventDefault();
    editExpenseMessage.textContent = '';
    const id = editExpenseId.value;
    const data = Object.fromEntries(new FormData(editExpenseForm));
    data.amount = Number(data.amount);
    delete data.id;
    data.title = (data.note && data.note.trim()) ? data.note.trim() : (data.category || (editExpenseTitle ? editExpenseTitle.value : ''));

    try {
      const response = await apiFetch(`/api/expenses/${id}`, {
        method: 'PUT',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(data)
      });
      if (!response.ok) throw new Error(await errorMessage(response, 'Could not update expense.'));
      closeEditExpenseModal();
      showToast('Expense Updated', `"${data.title}" was updated successfully.`, 'success');
      await loadExpenses();
    } catch (error) {
      editExpenseMessage.textContent = error.message;
      showToast('Update Failed', error.message, 'error');
    }
  });
}

// Expense Actions (Edit / Delete)
expenseList.addEventListener('click', async event => {
  const target = event.target.closest('[data-action]');
  if (!target) return;
  const { action, id } = target.dataset;
  if (!action || !id) return;

  if (action === 'delete') {
    if (!window.confirm('Delete this transaction?')) return;
    try {
      const response = await apiFetch(`/api/expenses/${id}`, { method: 'DELETE' });
      if (!response.ok) {
        const msg = await errorMessage(response, `Could not delete expense (HTTP ${response.status}).`);
        showToast('Cannot Delete Expense', msg, 'error');
        return;
      }
      showToast('Expense Deleted', 'Transaction removed.', 'success');
      await loadExpenses();
    } catch (err) {
      showToast('Error', err.message, 'error');
    }
  } else if (action === 'edit') {
    openEditExpenseModal(id);
  }
});

// View Navigation (Dashboard vs Expenses vs Trip Manager)
const viewTripsBtn = document.querySelector('#viewTripsBtn');
const tripsSection = document.querySelector('#tripsSection');

function switchMainTab(target) {
  const isDashboard = target === 'dashboard';
  const isExpenses = target === 'expenses';
  const isTrips = target === 'trips';

  if (viewDashboardBtn) {
    viewDashboardBtn.classList.toggle('active', isDashboard);
    viewDashboardBtn.setAttribute('aria-selected', isDashboard ? 'true' : 'false');
  }

  if (viewExpensesBtn) {
    viewExpensesBtn.classList.toggle('active', isExpenses);
    viewExpensesBtn.setAttribute('aria-selected', isExpenses ? 'true' : 'false');
  }

  if (viewTripsBtn) {
    viewTripsBtn.classList.toggle('active', isTrips);
    viewTripsBtn.setAttribute('aria-selected', isTrips ? 'true' : 'false');
  }

  if (dashboardSection) dashboardSection.classList.toggle('active', isDashboard);
  if (expensesSection) expensesSection.classList.toggle('active', isExpenses);
  if (tripsSection) tripsSection.classList.toggle('active', isTrips);

  if (quickDatePresets) {
    quickDatePresets.style.display = isTrips ? 'none' : 'flex';
  }

  if (isTrips && window.tripManager && typeof window.tripManager.onViewActivated === 'function') {
    window.tripManager.onViewActivated();
  }
}

if (viewDashboardBtn) viewDashboardBtn.addEventListener('click', () => switchMainTab('dashboard'));
if (viewExpensesBtn) viewExpensesBtn.addEventListener('click', () => switchMainTab('expenses'));
if (viewTripsBtn) viewTripsBtn.addEventListener('click', () => switchMainTab('trips'));

// Export core utilities for modular components
window.apiFetch = apiFetch;
window.money = money;
window.showToast = showToast;
window.escapeHtml = escapeHtml;
window.formatDate = formatDate;
window.errorMessage = errorMessage;
window.switchMainTab = switchMainTab;

// Quick Date Presets
quickDatePresets.addEventListener('click', event => {
  const btn = event.target.closest('.preset-btn');
  if (!btn) return;

  document.querySelectorAll('.preset-btn').forEach(b => b.classList.remove('active'));
  btn.classList.add('active');

  const range = btn.dataset.range;
  const now = new Date();
  const todayStr = now.toISOString().slice(0, 10);

  if (range === 'all') {
    fromFilter.value = '';
    toFilter.value = '';
  } else if (range === 'this-month') {
    const firstDay = new Date(now.getFullYear(), now.getMonth(), 1);
    fromFilter.value = firstDay.toISOString().slice(0, 10);
    toFilter.value = todayStr;
  } else if (range === 'last-30') {
    const prior = new Date();
    prior.setDate(prior.getDate() - 30);
    fromFilter.value = prior.toISOString().slice(0, 10);
    toFilter.value = todayStr;
  } else if (range === 'this-year') {
    const firstDayYear = new Date(now.getFullYear(), 0, 1);
    fromFilter.value = firstDayYear.toISOString().slice(0, 10);
    toFilter.value = todayStr;
  }

  loadExpenses().catch(showLoadError);
});

function showLoadError() {
  expenseList.innerHTML = '<p class="empty">Could not reach the API. Is the server running?</p>';
}

/* ---------------------------------------------------- */
/* Authentication & User Session Management             */
/* ---------------------------------------------------- */
async function checkAuth() {
  try {
    const res = await fetch('/api/auth/me');
    if (res.status === 401) {
      window.location.href = '/login?unauthorized=true';
      return false;
    }
    const data = await res.json();
    if (data.csrfToken) {
      window.csrfToken = data.csrfToken;
    }
    if (!data.authenticated) {
      window.location.href = '/login?unauthorized=true';
      return false;
    }

    const avatarUrl = data.picture || `https://ui-avatars.com/api/?name=${encodeURIComponent(data.name || 'User')}&background=0f766e&color=fff&size=128`;

    if (loginLinkBtn) {
      loginLinkBtn.style.display = 'none';
    }
    if (profileDropdownWrapper) {
      profileDropdownWrapper.style.display = 'inline-flex';
    }
    if (userProfile) {
      userProfile.style.display = 'inline-flex';
      if (userName) userName.textContent = data.name || 'User';
      if (userAvatar) userAvatar.src = avatarUrl;
    }

    // Populate Expanded Profile Card Details
    if (cardUserAvatar) cardUserAvatar.src = avatarUrl;
    if (cardUserName) cardUserName.textContent = data.name || 'User';
    if (cardUserEmail) cardUserEmail.textContent = data.email || '';
    if (cardUserId) cardUserId.textContent = data.id ? `#${data.id}` : (data.sub ? `#${data.sub.slice(-6)}` : '#1');
    if (cardEmailVerified) {
      cardEmailVerified.style.display = data.emailVerified === false ? 'none' : 'inline-flex';
    }

    return true;
  } catch (e) {
    console.error('Auth check error', e);
    return true;
  }
}

/* ---------------------------------------------------- */
/* User Profile Dropdown Card Handlers                  */
/* ---------------------------------------------------- */
function toggleProfileCard() {
  if (!profileCard) return;
  const isOpen = profileCard.classList.contains('open');
  if (isOpen) {
    closeProfileCard();
  } else {
    openProfileCard();
  }
}

function openProfileCard() {
  if (!profileCard) return;
  profileCard.classList.add('open');
  profileCard.setAttribute('aria-hidden', 'false');
  if (userProfile) {
    userProfile.setAttribute('aria-expanded', 'true');
    userProfile.classList.add('active');
  }

  // Ensure card stays fully visible inside viewport on mobile
  requestAnimationFrame(() => {
    const rect = profileCard.getBoundingClientRect();
    if (rect.left < 10) {
      profileCard.style.left = '0';
      profileCard.style.right = 'auto';
      profileCard.style.transformOrigin = 'top left';
    } else if (rect.right > window.innerWidth - 10) {
      profileCard.style.left = 'auto';
      profileCard.style.right = '0';
      profileCard.style.transformOrigin = 'top right';
    }
  });
}

function closeProfileCard() {
  if (!profileCard) return;
  profileCard.classList.remove('open');
  profileCard.setAttribute('aria-hidden', 'true');
  profileCard.style.left = '';
  profileCard.style.right = '';
  profileCard.style.transformOrigin = '';
  if (userProfile) {
    userProfile.setAttribute('aria-expanded', 'false');
    userProfile.classList.remove('active');
  }
}

if (userProfile) {
  userProfile.addEventListener('click', event => {
    event.stopPropagation();
    toggleProfileCard();
  });
}

// Click outside the profile card to close
document.addEventListener('click', event => {
  if (!profileCard || !profileCard.classList.contains('open')) return;
  const isInside = profileCard.contains(event.target) || (userProfile && userProfile.contains(event.target));
  if (!isInside) {
    closeProfileCard();
  }
});

// Escape key to close
document.addEventListener('keydown', event => {
  if (event.key === 'Escape' && profileCard && profileCard.classList.contains('open')) {
    closeProfileCard();
    if (userProfile) userProfile.focus();
  }
});

// Initial Data Load after Auth Verification
checkAuth().then(authenticated => {
  if (authenticated) {
    Promise.all([loadCategories(), loadExpenses()]).catch(showLoadError);
  }
});
