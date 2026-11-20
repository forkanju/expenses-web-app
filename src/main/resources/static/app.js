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
const expensePagination = document.querySelector('#expensePagination');
const EXPENSES_PER_PAGE = 8;
let currentExpensePage = 1;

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

/* ---------------------------------------------------- */
/* Centralized Date Range & Calendar Utilities          */
/* ---------------------------------------------------- */
const DateRangeUtils = {
  // Format Date object to "YYYY-MM-DD" in local timezone
  formatLocalDate(d = new Date()) {
    const dateObj = (d instanceof Date) ? d : new Date(d);
    const year = dateObj.getFullYear();
    const month = String(dateObj.getMonth() + 1).padStart(2, '0');
    const day = String(dateObj.getDate()).padStart(2, '0');
    return `${year}-${month}-${day}`;
  },

  // Parse "YYYY-MM-DD" safely as local midnight date (prevents UTC drift)
  parseLocalDate(str) {
    if (!str || typeof str !== 'string') return null;
    const parts = str.slice(0, 10).split('-');
    if (parts.length !== 3) return null;
    const year = parseInt(parts[0], 10);
    const month = parseInt(parts[1], 10) - 1;
    const day = parseInt(parts[2], 10);
    if (isNaN(year) || isNaN(month) || isNaN(day)) return null;
    return new Date(year, month, day);
  },

  // Format date to "1 Nov"
  formatShortDayMonth(date) {
    const d = (date instanceof Date) ? date : this.parseLocalDate(date);
    if (!d) return '';
    return new Intl.DateTimeFormat('en-GB', { day: 'numeric', month: 'short' }).format(d);
  },

  // Format date to "1 Nov 2026"
  formatFullDate(date) {
    const d = (date instanceof Date) ? date : this.parseLocalDate(date);
    if (!d) return '';
    return new Intl.DateTimeFormat('en-GB', { day: 'numeric', month: 'short', year: 'numeric' }).format(d);
  },

  // This Week: Sunday of current calendar week through Today (never future dates; Sunday-only if today is Sunday)
  getThisWeek(now = new Date()) {
    const today = (now instanceof Date) ? now : new Date(now);
    const dayOfWeek = today.getDay(); // 0 for Sunday
    const sunday = new Date(today.getFullYear(), today.getMonth(), today.getDate() - dayOfWeek);
    return {
      type: 'this-week',
      from: this.formatLocalDate(sunday),
      to: this.formatLocalDate(today),
      label: 'This Week'
    };
  },

  // This Month: 1st day of month through Today (never future dates)
  getThisMonth(now = new Date()) {
    const today = (now instanceof Date) ? now : new Date(now);
    const firstDay = new Date(today.getFullYear(), today.getMonth(), 1);
    return {
      type: 'this-month',
      from: this.formatLocalDate(firstDay),
      to: this.formatLocalDate(today),
      label: 'This Month'
    };
  },

  // Last 30 Days: Today minus 29 days through Today (exactly 30 calendar dates inclusive)
  getLast30Days(now = new Date()) {
    const today = (now instanceof Date) ? now : new Date(now);
    const pastDay = new Date(today.getFullYear(), today.getMonth(), today.getDate() - 29);
    return {
      type: 'last-30',
      from: this.formatLocalDate(pastDay),
      to: this.formatLocalDate(today),
      label: 'Last 30 Days'
    };
  },

  // This Year: Jan 1 of current year through Today (never future dates)
  getThisYear(now = new Date()) {
    const today = (now instanceof Date) ? now : new Date(now);
    const firstDay = new Date(today.getFullYear(), 0, 1);
    return {
      type: 'this-year',
      from: this.formatLocalDate(firstDay),
      to: this.formatLocalDate(today),
      label: 'This Year'
    };
  },

  // All Time: Earliest expense date available through Today
  getAllTime(expenses = [], now = new Date()) {
    const today = (now instanceof Date) ? now : new Date(now);
    const todayStr = this.formatLocalDate(today);
    let earliest = todayStr;
    for (const exp of expenses) {
      if (exp.expenseDate && exp.expenseDate <= todayStr) {
        if (!earliest || exp.expenseDate < earliest) {
          earliest = exp.expenseDate;
        }
      }
    }
    return {
      type: 'all',
      from: earliest,
      to: todayStr,
      label: 'All Time'
    };
  },

  // Calculate day difference inclusive
  getDaysInclusive(fromStr, toStr) {
    const dFrom = this.parseLocalDate(fromStr);
    const dTo = this.parseLocalDate(toStr);
    if (!dFrom || !dTo || dFrom > dTo) return 0;
    return Math.round((dTo - dFrom) / (1000 * 60 * 60 * 24)) + 1;
  }
};
window.DateRangeUtils = DateRangeUtils;
window.formatLocalDate = DateRangeUtils.formatLocalDate;

/* ---------------------------------------------------- */
/* Financial Analytics, Aggregation & Sequence Builder  */
/* ---------------------------------------------------- */
const FinanceAnalytics = {
  // Aggregate expenses by date, ensuring 2-decimal precision, transaction count & excluding future dates
  aggregateByDate(expenses, maxDateStr = null) {
    const dateMap = new Map();
    for (const exp of expenses) {
      if (!exp.expenseDate) continue;
      // Filter out future-dated expenses from historical analysis
      if (maxDateStr && exp.expenseDate > maxDateStr) continue;
      const amt = Number(exp.amount) || 0;
      const current = dateMap.get(exp.expenseDate) || { amount: 0, count: 0 };
      const currentAmt = typeof current === 'object' ? current.amount : Number(current) || 0;
      const currentCount = typeof current === 'object' ? current.count : (currentAmt > 0 ? 1 : 0);
      dateMap.set(exp.expenseDate, {
        amount: Math.round((currentAmt + amt) * 100) / 100,
        count: currentCount + 1
      });
    }
    return dateMap;
  },

  // Continuous daily sequence from startStr to endStr inclusive, zero-filled for missing days
  generateDailySequence(startStr, endStr, dateMap) {
    const sequence = [];
    const dStart = DateRangeUtils.parseLocalDate(startStr);
    const dEnd = DateRangeUtils.parseLocalDate(endStr);
    if (!dStart || !dEnd || dStart > dEnd) return sequence;

    const curr = new Date(dStart);
    while (curr <= dEnd) {
      const key = DateRangeUtils.formatLocalDate(curr);
      const entry = dateMap.get(key);
      const amount = (typeof entry === 'object' && entry !== null) ? (entry.amount || 0) : (Number(entry) || 0);
      const count = (typeof entry === 'object' && entry !== null) ? (entry.count || 0) : (amount > 0 ? 1 : 0);
      sequence.push({
        key,
        date: key,
        label: DateRangeUtils.formatShortDayMonth(curr),
        fullLabel: DateRangeUtils.formatFullDate(curr),
        amount,
        count
      });
      curr.setDate(curr.getDate() + 1);
    }
    return sequence;
  },

  // Continuous monthly sequence from startStr to endStr, zero-filled for missing months
  generateMonthlySequence(startStr, endStr, expenses, maxDateStr = null) {
    const sequence = [];
    const dStart = DateRangeUtils.parseLocalDate(startStr);
    const dEnd = DateRangeUtils.parseLocalDate(endStr);
    if (!dStart || !dEnd || dStart > dEnd) return sequence;

    // Group by "YYYY-MM"
    const monthMap = new Map();
    for (const exp of expenses) {
      if (!exp.expenseDate) continue;
      if (maxDateStr && exp.expenseDate > maxDateStr) continue;
      const mKey = exp.expenseDate.slice(0, 7);
      const amt = Number(exp.amount) || 0;
      const current = monthMap.get(mKey) || { amount: 0, count: 0 };
      monthMap.set(mKey, {
        amount: Math.round((current.amount + amt) * 100) / 100,
        count: current.count + 1
      });
    }

    const curr = new Date(dStart.getFullYear(), dStart.getMonth(), 1);
    const endMonth = new Date(dEnd.getFullYear(), dEnd.getMonth(), 1);

    while (curr <= endMonth) {
      const y = curr.getFullYear();
      const m = String(curr.getMonth() + 1).padStart(2, '0');
      const mKey = `${y}-${m}`;
      const entry = monthMap.get(mKey);
      const amount = entry ? entry.amount : 0;
      const count = entry ? entry.count : 0;
      const mName = curr.toLocaleString('en-US', { month: 'short' });
      sequence.push({
        key: mKey,
        date: mKey,
        label: mName,
        fullLabel: `${curr.toLocaleString('en-US', { month: 'long', year: 'numeric' })}`,
        amount,
        count
      });
      curr.setMonth(curr.getMonth() + 1);
    }
    return sequence;
  },

  // Determine aggregation mode: 'daily' | 'monthly'
  determineMode(rangeType, fromStr, toStr) {
    if (rangeType === 'this-week' || rangeType === 'this-month' || rangeType === 'last-30') {
      return 'daily';
    }
    if (rangeType === 'this-year') {
      return 'monthly';
    }
    // All Time or Custom range
    const days = DateRangeUtils.getDaysInclusive(fromStr, toStr);
    return days <= 31 ? 'daily' : 'monthly';
  }
};
window.FinanceAnalytics = FinanceAnalytics;

// Set today's date in header & default form date
document.querySelector('#today').textContent = new Intl.DateTimeFormat('en-GB', { dateStyle: 'full' }).format(new Date());
if (expenseForm && expenseForm.expenseDate) {
  expenseForm.expenseDate.value = DateRangeUtils.formatLocalDate(new Date());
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

  // Daily Average calculation based on active filter range
  const today = new Date();
  const todayStr = DateRangeUtils.formatLocalDate(today);

  const activePresetBtn = document.querySelector('.preset-btn.active');
  const activePresetType = activePresetBtn ? activePresetBtn.dataset.range : 'custom';

  let daysCount = 1;
  let subText = '';

  if (activePresetType === 'this-week') {
    const week = DateRangeUtils.getThisWeek(today);
    daysCount = DateRangeUtils.getDaysInclusive(week.from, week.to);
    subText = `per day (Sun–Today: ${daysCount} day${daysCount === 1 ? '' : 's'})`;
  } else if (activePresetType === 'this-month') {
    const month = DateRangeUtils.getThisMonth(today);
    daysCount = DateRangeUtils.getDaysInclusive(month.from, month.to);
    const monthName = today.toLocaleString('en-US', { month: 'short' });
    subText = `per day (1–${today.getDate()} ${monthName}: ${daysCount} days)`;
  } else if (activePresetType === 'last-30') {
    daysCount = 30;
    subText = `per day (over 30 calendar days)`;
  } else if (activePresetType === 'this-year') {
    const yearRange = DateRangeUtils.getThisYear(today);
    daysCount = DateRangeUtils.getDaysInclusive(yearRange.from, yearRange.to);
    subText = `per day (Jan 1–Today: ${daysCount} days)`;
  } else if (activePresetType === 'all') {
    const allInfo = DateRangeUtils.getAllTime(expenses, today);
    daysCount = Math.max(1, DateRangeUtils.getDaysInclusive(allInfo.from, allInfo.to));
    subText = `per day (across ${daysCount} days in record)`;
  } else if (fromFilter.value && toFilter.value) {
    daysCount = Math.max(1, DateRangeUtils.getDaysInclusive(fromFilter.value, toFilter.value));
    subText = `per day (over ${daysCount} days)`;
  } else if (fromFilter.value) {
    daysCount = Math.max(1, DateRangeUtils.getDaysInclusive(fromFilter.value, todayStr));
    subText = `per day (over ${daysCount} days)`;
  } else {
    daysCount = Math.max(1, today.getDate());
    subText = `per day (${daysCount} days)`;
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
  if (!expenses || !expenses.length) {
    spendingTimelineChart.innerHTML = '<p class="empty">No spending activity to chart for this period.</p>';
    return;
  }

  const today = new Date();
  const todayStr = DateRangeUtils.formatLocalDate(today);

  // Filter out future-dated expenses from historical charts
  const historicalExpenses = expenses.filter(e => e.expenseDate && e.expenseDate <= todayStr);
  if (!historicalExpenses.length) {
    spendingTimelineChart.innerHTML = '<p class="empty">No historical spending activity to chart for this period.</p>';
    return;
  }

  const activePresetBtn = document.querySelector('.preset-btn.active');
  const activePresetType = activePresetBtn ? activePresetBtn.dataset.range : 'custom';

  let rangeStartStr = fromFilter ? fromFilter.value : '';
  let rangeEndStr = (toFilter && toFilter.value) ? toFilter.value : todayStr;

  if (activePresetType === 'this-week') {
    const w = DateRangeUtils.getThisWeek(today);
    rangeStartStr = w.from;
    rangeEndStr = w.to;
  } else if (activePresetType === 'this-month') {
    const m = DateRangeUtils.getThisMonth(today);
    rangeStartStr = m.from;
    rangeEndStr = m.to;
  } else if (activePresetType === 'last-30') {
    const l = DateRangeUtils.getLast30Days(today);
    rangeStartStr = l.from;
    rangeEndStr = l.to;
  } else if (activePresetType === 'this-year') {
    const y = DateRangeUtils.getThisYear(today);
    rangeStartStr = y.from;
    rangeEndStr = y.to;
  } else if (activePresetType === 'all' || (!rangeStartStr && !rangeEndStr)) {
    const a = DateRangeUtils.getAllTime(historicalExpenses, today);
    rangeStartStr = a.from;
    rangeEndStr = a.to;
  } else if (rangeStartStr && !toFilter.value) {
    rangeEndStr = todayStr;
  }

  // Safety check on start/end order
  if (rangeStartStr > rangeEndStr) {
    rangeStartStr = rangeEndStr;
  }

  const mode = FinanceAnalytics.determineMode(activePresetType, rangeStartStr, rangeEndStr);
  const dateMap = FinanceAnalytics.aggregateByDate(historicalExpenses, todayStr);

  let sequence = [];
  if (mode === 'daily') {
    const daysDiff = DateRangeUtils.getDaysInclusive(rangeStartStr, rangeEndStr);
    if (daysDiff >= 1 && daysDiff <= 31) {
      sequence = FinanceAnalytics.generateDailySequence(rangeStartStr, rangeEndStr, dateMap);
    } else {
      const allDates = Array.from(dateMap.keys()).sort();
      if (allDates.length > 31) {
        const sliced = allDates.slice(-31);
        sequence = FinanceAnalytics.generateDailySequence(sliced[0], sliced[sliced.length - 1], dateMap);
      } else if (allDates.length > 0) {
        sequence = FinanceAnalytics.generateDailySequence(allDates[0], allDates[allDates.length - 1], dateMap);
      }
    }
  } else {
    sequence = FinanceAnalytics.generateMonthlySequence(rangeStartStr, rangeEndStr, historicalExpenses, todayStr);
  }

  if (!sequence.length) {
    spendingTimelineChart.innerHTML = '<p class="empty">No spending activity to chart for this period.</p>';
    return;
  }

  const maxVal = Math.max(...sequence.map(s => s.amount), 1);

  // Line Graph Math & SVG Generation
  const svgW = 540;
  const svgH = 145;
  const padLeft = 48;
  const padRight = 18;
  const padTop = 16;
  const padBottom = 26;
  const plotW = svgW - padLeft - padRight;
  const plotH = svgH - padTop - padBottom;
  const yBase = padTop + plotH; // Zero baseline

  const points = sequence.map((item, idx) => {
    const val = Math.max(0, Number(item.amount) || 0);
    const ratio = Math.min(1, Math.max(0, val / maxVal));
    const x = sequence.length > 1
      ? padLeft + (idx / (sequence.length - 1)) * plotW
      : padLeft + plotW / 2;
    const y = yBase - (ratio * plotH);
    const clampedY = Math.min(yBase, Math.max(padTop, y));
    return {
      ...item,
      val,
      x,
      y: clampedY
    };
  });

  let linePathD = '';
  let areaPathD = '';
  if (points.length === 1) {
    const p = points[0];
    linePathD = `M ${padLeft.toFixed(1)} ${p.y.toFixed(1)} L ${(padLeft + plotW).toFixed(1)} ${p.y.toFixed(1)}`;
    areaPathD = `M ${padLeft.toFixed(1)} ${p.y.toFixed(1)} L ${(padLeft + plotW).toFixed(1)} ${p.y.toFixed(1)} L ${(padLeft + plotW).toFixed(1)} ${yBase.toFixed(1)} L ${padLeft.toFixed(1)} ${yBase.toFixed(1)} Z`;
  } else if (points.length > 1) {
    // Straight-line linear interpolation guarantees monotone, non-overshooting trajectory
    linePathD = points.map((p, i) => `${i === 0 ? 'M' : 'L'} ${p.x.toFixed(1)} ${p.y.toFixed(1)}`).join(' ');
    const firstP = points[0];
    const lastP = points[points.length - 1];
    areaPathD = `${linePathD} L ${lastP.x.toFixed(1)} ${yBase.toFixed(1)} L ${firstP.x.toFixed(1)} ${yBase.toFixed(1)} Z`;
  }

  const yTop = padTop;
  const yMid = padTop + plotH / 2;
  const formatYLabel = v => v >= 1000 ? `৳${(v / 1000).toFixed(1)}k` : `৳${Math.round(v)}`;

  spendingTimelineChart.innerHTML = `
    <div class="chart-bars-wrap">
      ${sequence.map(item => {
        const val = item.amount;
        const count = item.count || 0;
        const heightPct = val > 0 ? Math.max(Math.round((val / maxVal) * 100), 6) : 0;
        const dayLabel = escapeHtml(item.label);

        // Teal color assignment:
        // 0 ৳: Flat zero bar (invisible/flat)
        // >= ৳1000: Dark Teal
        // < ৳1000: Default Teal
        let colorClass = 'bar-teal';
        if (val === 0) {
          colorClass = 'bar-zero';
        } else if (val >= 1000) {
          colorClass = 'bar-dark-teal';
        }

        const txCountLabel = `${count} transaction${count === 1 ? '' : 's'}`;
        const tooltipText = `${escapeHtml(item.fullLabel || item.date)}: ${money.format(val)} (${txCountLabel})`;

        return `
          <div class="chart-col">
            <div class="chart-tooltip">${tooltipText}</div>
            <div class="chart-bar-outer">
              <div class="chart-bar-inner ${colorClass}" style="height: ${heightPct}%;"></div>
            </div>
            <span class="chart-x-label">${dayLabel}</span>
          </div>
        `;
      }).join('')}
    </div>
    <div class="chart-legend">
      <span class="legend-item"><span class="legend-dot bar-teal"></span>&lt; ${money.symbol}1,000</span>
      <span class="legend-item"><span class="legend-dot bar-dark-teal"></span>&ge; ${money.symbol}1,000</span>
    </div>

    <!-- Spending Trend Line Graph -->
    <div class="line-trend-section">
      <div class="line-trend-header">
        <div class="line-trend-title">
          <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.3" stroke-linecap="round" stroke-linejoin="round">
            <polyline points="22 12 18 12 15 21 9 3 6 12 2 12"/>
          </svg>
          <span>Spending Trajectory (${mode === 'monthly' ? 'Monthly Trend' : 'Daily Trend'})</span>
        </div>
        <span class="line-trend-meta">${mode === 'monthly' ? 'Monthly spending pattern' : 'Daily spending pattern'}</span>
      </div>
      <div class="line-graph-svg-wrap">
        <svg class="line-graph-svg" viewBox="0 0 ${svgW} ${svgH}" preserveAspectRatio="none">
          <defs>
            <clipPath id="chartPlotClip">
              <rect x="${padLeft}" y="${padTop}" width="${plotW}" height="${plotH + 1}" />
            </clipPath>
            <linearGradient id="trendAreaGradient" x1="0" y1="0" x2="0" y2="1">
              <stop offset="0%" stop-color="currentColor" stop-opacity="0.32" style="color: var(--module-primary, #087f78);" />
              <stop offset="100%" stop-color="currentColor" stop-opacity="0.02" style="color: var(--module-primary, #087f78);" />
            </linearGradient>
          </defs>

          <!-- Reference dashed grid lines -->
          <line class="trend-grid-line" x1="${padLeft}" y1="${yTop.toFixed(1)}" x2="${(padLeft + plotW).toFixed(1)}" y2="${yTop.toFixed(1)}" />
          <text class="trend-y-label" x="${(padLeft - 6).toFixed(1)}" y="${yTop.toFixed(1)}" text-anchor="end">${formatYLabel(maxVal)}</text>

          <line class="trend-grid-line" x1="${padLeft}" y1="${yMid.toFixed(1)}" x2="${(padLeft + plotW).toFixed(1)}" y2="${yMid.toFixed(1)}" />
          <text class="trend-y-label" x="${(padLeft - 6).toFixed(1)}" y="${yMid.toFixed(1)}" text-anchor="end">${formatYLabel(maxVal / 2)}</text>

          <line class="trend-axis-line" x1="${padLeft}" y1="${yBase.toFixed(1)}" x2="${(padLeft + plotW).toFixed(1)}" y2="${yBase.toFixed(1)}" />
          <text class="trend-y-label" x="${(padLeft - 6).toFixed(1)}" y="${yBase.toFixed(1)}" text-anchor="end">৳0</text>

          <!-- Gradient Area & Trend Line (strictly clipped to plot region) -->
          ${areaPathD ? `<path class="trend-area-path" d="${areaPathD}" clip-path="url(#chartPlotClip)" />` : ''}
          ${linePathD ? `<path class="trend-line-path" d="${linePathD}" clip-path="url(#chartPlotClip)" />` : ''}

          <!-- Data Points -->
          ${points.map(p => {
            const count = p.count || 0;
            const txCountLabel = `${count} transaction${count === 1 ? '' : 's'}`;
            return `
              <circle class="trend-point" cx="${p.x.toFixed(1)}" cy="${p.y.toFixed(1)}" r="3.5">
                <title>${escapeHtml(p.fullLabel || p.label || p.date)}: ${money.format(p.val)} (${txCountLabel})</title>
              </circle>
            `;
          }).join('')}

          <!-- X Axis Dates / Periods -->
          ${points.map((p, idx) => {
            const total = points.length;
            let showLabel = true;
            if (total > 24) {
              showLabel = (idx === 0 || idx === total - 1 || idx % 4 === 0);
            } else if (total > 14) {
              showLabel = (idx === 0 || idx === total - 1 || idx % 2 === 0);
            }
            if (!showLabel) return '';
            const labelStr = p.label || p.date;
            return `<text class="trend-x-label" x="${p.x.toFixed(1)}" y="${(yBase + 16).toFixed(1)}">${escapeHtml(labelStr)}</text>`;
          }).join('')}
        </svg>
      </div>
    </div>
  `;
}

function renderExpenses(expenses) {
  const sorted = [...expenses].sort((a, b) => b.expenseDate.localeCompare(a.expenseDate));
  const totalCount = sorted.length;

  if (!totalCount) {
    listSubtitle.textContent = '0 transactions recorded';
    expenseList.innerHTML = `
      <div class="empty-state">
        <div class="empty-icon">
          <svg width="28" height="28" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="10"/><path d="M16 16s-1.5-2-4-2-4 2-4 2"/><line x1="9" y1="9" x2="9.01" y2="9"/><line x1="15" y1="9" x2="15.01" y2="9"/></svg>
        </div>
        <p class="empty-title">No transactions found</p>
        <p class="empty-desc">Add a new expense or adjust your filters above.</p>
      </div>`;
    if (expensePagination) expensePagination.innerHTML = '';
    return;
  }

  const totalPages = Math.ceil(totalCount / EXPENSES_PER_PAGE) || 1;
  if (currentExpensePage > totalPages) currentExpensePage = totalPages;
  if (currentExpensePage < 1) currentExpensePage = 1;

  const startIndex = (currentExpensePage - 1) * EXPENSES_PER_PAGE;
  const endIndex = Math.min(startIndex + EXPENSES_PER_PAGE, totalCount);
  const pageExpenses = sorted.slice(startIndex, endIndex);

  listSubtitle.textContent = `Showing ${startIndex + 1}–${endIndex} of ${totalCount} transaction${totalCount === 1 ? '' : 's'} recorded`;

  expenseList.innerHTML = pageExpenses.map(expense => {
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

  // Render pagination controls (8 expenses per page with Next and Prev)
  if (expensePagination) {
    if (totalPages <= 1) {
      expensePagination.innerHTML = `
        <div class="pagination-bar">
          <span class="pagination-info">Showing all <strong>${totalCount}</strong> transactions</span>
          <span class="pagination-current-page">Page <strong>1</strong> of <strong>1</strong></span>
        </div>`;
    } else {
      expensePagination.innerHTML = `
        <div class="pagination-bar">
          <span class="pagination-info">
            Showing <strong>${startIndex + 1}–${endIndex}</strong> of <strong>${totalCount}</strong> transactions
          </span>
          <div class="pagination-controls">
            <button type="button" class="pagination-btn" id="prevExpensePageBtn" ${currentExpensePage <= 1 ? 'disabled' : ''} aria-label="Previous 8 expenses">
              <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round">
                <polyline points="15 18 9 12 15 6"/>
              </svg>
              <span>Prev</span>
            </button>
            <span class="pagination-current-page" aria-live="polite">
              Page <strong>${currentExpensePage}</strong> of <strong>${totalPages}</strong>
            </span>
            <button type="button" class="pagination-btn" id="nextExpensePageBtn" ${currentExpensePage >= totalPages ? 'disabled' : ''} aria-label="Next 8 expenses">
              <span>Next</span>
              <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round">
                <polyline points="9 18 15 12 9 6"/>
              </svg>
            </button>
          </div>
        </div>`;
    }
  }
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
    expenseForm.expenseDate.value = formatLocalDate(new Date());
    showToast('Expense Added', `"${data.title}" was recorded successfully.`, 'success');
    currentExpensePage = 1;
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

function syncPresetButtonsWithFilters() {
  const fromVal = fromFilter ? fromFilter.value : '';
  const toVal = toFilter ? toFilter.value : '';
  const now = new Date();

  let matchingRange = null;
  if (!fromVal && !toVal) {
    matchingRange = 'all';
  } else {
    const week = DateRangeUtils.getThisWeek(now);
    const month = DateRangeUtils.getThisMonth(now);
    const last30 = DateRangeUtils.getLast30Days(now);
    const year = DateRangeUtils.getThisYear(now);

    if (fromVal === week.from && toVal === week.to) matchingRange = 'this-week';
    else if (fromVal === month.from && toVal === month.to) matchingRange = 'this-month';
    else if (fromVal === last30.from && toVal === last30.to) matchingRange = 'last-30';
    else if (fromVal === year.from && toVal === year.to) matchingRange = 'this-year';
  }

  document.querySelectorAll('.preset-btn').forEach(btn => {
    btn.classList.toggle('active', btn.dataset.range === matchingRange);
  });
}

function applyDateFilterPreset(range) {
  const now = new Date();
  if (range === 'all') {
    if (fromFilter) fromFilter.value = '';
    if (toFilter) toFilter.value = '';
  } else if (range === 'this-week') {
    const week = DateRangeUtils.getThisWeek(now);
    if (fromFilter) fromFilter.value = week.from;
    if (toFilter) toFilter.value = week.to;
  } else if (range === 'this-month') {
    const month = DateRangeUtils.getThisMonth(now);
    if (fromFilter) fromFilter.value = month.from;
    if (toFilter) toFilter.value = month.to;
  } else if (range === 'last-30') {
    const last30 = DateRangeUtils.getLast30Days(now);
    if (fromFilter) fromFilter.value = last30.from;
    if (toFilter) toFilter.value = last30.to;
  } else if (range === 'this-year') {
    const year = DateRangeUtils.getThisYear(now);
    if (fromFilter) fromFilter.value = year.from;
    if (toFilter) toFilter.value = year.to;
  }

  document.querySelectorAll('.preset-btn').forEach(b => {
    b.classList.toggle('active', b.dataset.range === range);
  });
}

// Default date range preset: This Month
applyDateFilterPreset('this-month');

// Filters
for (const filter of [categoryFilter, fromFilter, toFilter]) {
  filter.addEventListener('change', () => {
    currentExpensePage = 1;
    syncPresetButtonsWithFilters();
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
      currentExpensePage = 1;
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
      currentExpensePage = 1;
      await loadExpenses();
    } catch (err) {
      showToast('Error', err.message, 'error');
    }
  } else if (action === 'edit') {
    openEditExpenseModal(id);
  }
});

// Recent Expenses Pagination Controls Click Handler
if (expensePagination) {
  expensePagination.addEventListener('click', event => {
    const prevBtn = event.target.closest('#prevExpensePageBtn');
    const nextBtn = event.target.closest('#nextExpensePageBtn');
    if (prevBtn && currentExpensePage > 1) {
      currentExpensePage--;
      renderExpenses(currentExpenses);
      const listPanel = document.querySelector('.list-panel');
      if (listPanel) listPanel.scrollIntoView({ behavior: 'smooth', block: 'start' });
    } else if (nextBtn) {
      const totalPages = Math.ceil(currentExpenses.length / EXPENSES_PER_PAGE);
      if (currentExpensePage < totalPages) {
        currentExpensePage++;
        renderExpenses(currentExpenses);
        const listPanel = document.querySelector('.list-panel');
        if (listPanel) listPanel.scrollIntoView({ behavior: 'smooth', block: 'start' });
      }
    }
  });
}

// ====================================================
// Finance Hub - Module Switcher & Dynamic Theming
// ====================================================
const MODULES = {
  expenses: {
    title: 'Expense Tracker',
    subtitle: 'Keep your everyday spending clear, organized, and under control.',
    pageTitle: 'Expense Tracker | Finance Hub',
    badge: 'FINANCE HUB • EXPENSES'
  },
  trips: {
    title: 'Trip Manager',
    subtitle: 'Plan trips, track shared expenses, and settle balances together.',
    pageTitle: 'Trip Manager | Finance Hub',
    badge: 'FINANCE HUB • TRIPS'
  }
};

const moduleSwitchExpenses = document.querySelector('#moduleSwitchExpenses');
const moduleSwitchTrips = document.querySelector('#moduleSwitchTrips');
const moduleHeaderTitle = document.querySelector('#moduleHeaderTitle');
const moduleHeaderSubtitle = document.querySelector('#moduleHeaderSubtitle');
const moduleBrandBadgeText = document.querySelector('#moduleBrandBadgeText');
const expensesNavGroup = document.querySelector('#expensesNavGroup');
const tripsNavGroup = document.querySelector('#tripsNavGroup');
const viewTripsBtn = document.querySelector('#viewTripsBtn');
const tripsSection = document.querySelector('#tripsSection');

let currentActiveModule = 'expenses';

function switchModule(moduleName, saveState = true) {
  if (moduleName !== 'expenses' && moduleName !== 'trips') {
    moduleName = 'expenses';
  }
  currentActiveModule = moduleName;

  // 1. Set theme data attribute on documentElement
  document.documentElement.setAttribute('data-module', moduleName);

  // 2. Update page title
  document.title = MODULES[moduleName].pageTitle;

  // 3. Update dynamic module header
  if (moduleHeaderTitle) moduleHeaderTitle.textContent = MODULES[moduleName].title;
  if (moduleHeaderSubtitle) moduleHeaderSubtitle.textContent = MODULES[moduleName].subtitle;
  if (moduleBrandBadgeText) moduleBrandBadgeText.textContent = MODULES[moduleName].badge;

  // 4. Update switcher tabs
  const isExp = moduleName === 'expenses';
  if (moduleSwitchExpenses) {
    moduleSwitchExpenses.classList.toggle('active', isExp);
    moduleSwitchExpenses.setAttribute('aria-selected', isExp ? 'true' : 'false');
  }
  if (moduleSwitchTrips) {
    moduleSwitchTrips.classList.toggle('active', !isExp);
    moduleSwitchTrips.setAttribute('aria-selected', !isExp ? 'true' : 'false');
  }

  // 5. Update Navigation Groups
  if (expensesNavGroup) {
    expensesNavGroup.style.display = isExp ? 'flex' : 'none';
  }
  if (tripsNavGroup) {
    tripsNavGroup.style.display = !isExp ? 'flex' : 'none';
  }

  // 6. Update View Sections
  if (isExp) {
    const isExpensesView = viewExpensesBtn && viewExpensesBtn.classList.contains('active');
    if (dashboardSection) dashboardSection.classList.toggle('active', !isExpensesView);
    if (expensesSection) expensesSection.classList.toggle('active', isExpensesView);
    if (tripsSection) tripsSection.classList.remove('active');
    if (quickDatePresets) quickDatePresets.style.display = 'flex';
  } else {
    if (dashboardSection) dashboardSection.classList.remove('active');
    if (expensesSection) expensesSection.classList.remove('active');
    if (tripsSection) tripsSection.classList.add('active');
    if (quickDatePresets) quickDatePresets.style.display = 'none';

    // Trigger trip manager load
    if (window.tripManager && typeof window.tripManager.onViewActivated === 'function') {
      window.tripManager.onViewActivated();
    }
  }

  // 7. Persist in localStorage (keep default on expenses so initial load never auto-switches to trips)
  if (saveState) {
    try {
      if (moduleName === 'expenses') {
        localStorage.setItem('finance_hub_module', 'expenses');
      } else {
        localStorage.removeItem('finance_hub_module');
      }
    } catch (e) {}
  }
}

function switchMainTab(target) {
  if (target === 'trips') {
    switchModule('trips');
    return;
  }

  switchModule('expenses', false);
  const isDashboard = target === 'dashboard';
  const isExpenses = target === 'expenses';

  if (viewDashboardBtn) {
    viewDashboardBtn.classList.toggle('active', isDashboard);
    viewDashboardBtn.setAttribute('aria-selected', isDashboard ? 'true' : 'false');
  }

  if (viewExpensesBtn) {
    viewExpensesBtn.classList.toggle('active', isExpenses);
    viewExpensesBtn.setAttribute('aria-selected', isExpenses ? 'true' : 'false');
  }

  if (dashboardSection) dashboardSection.classList.toggle('active', isDashboard);
  if (expensesSection) expensesSection.classList.toggle('active', isExpenses);
  if (tripsSection) tripsSection.classList.remove('active');
  if (quickDatePresets) quickDatePresets.style.display = 'flex';
}

if (moduleSwitchExpenses) {
  moduleSwitchExpenses.addEventListener('click', () => switchModule('expenses'));
}
if (moduleSwitchTrips) {
  moduleSwitchTrips.addEventListener('click', () => switchModule('trips'));
}

// Keyboard navigation for Module Switcher
[moduleSwitchExpenses, moduleSwitchTrips].forEach(btn => {
  if (!btn) return;
  btn.addEventListener('keydown', e => {
    if (e.key === 'ArrowRight' || e.key === 'ArrowDown') {
      e.preventDefault();
      if (moduleSwitchTrips) {
        moduleSwitchTrips.focus();
        switchModule('trips');
      }
    } else if (e.key === 'ArrowLeft' || e.key === 'ArrowUp') {
      e.preventDefault();
      if (moduleSwitchExpenses) {
        moduleSwitchExpenses.focus();
        switchModule('expenses');
      }
    }
  });
});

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
window.switchModule = switchModule;

// Quick Date Presets
if (quickDatePresets) {
  quickDatePresets.addEventListener('click', event => {
    const btn = event.target.closest('.preset-btn');
    if (!btn) return;

    currentExpensePage = 1;
    applyDateFilterPreset(btn.dataset.range);
    loadExpenses().catch(showLoadError);
  });
}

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

// Initial Data Load after Auth Verification & Module Restoration
checkAuth().then(authenticated => {
  if (authenticated) {
    // Clear any legacy saved module to ensure initial load never automatically switches to Trip Manager
    try {
      localStorage.removeItem('finance_hub_module');
    } catch (e) {}

    // Only switch to trips on startup if explicitly requested via invitation token or hash
    const initialModule = (function () {
      const urlParams = new URLSearchParams(window.location.search);
      if (urlParams.has('trip_invite') || urlParams.has('inviteToken') || window.location.hash === '#trips') {
        return 'trips';
      }
      return 'expenses';
    })();
    switchModule(initialModule, false);

    applyDateFilterPreset('this-month');

    Promise.all([loadCategories(), loadExpenses()]).catch(showLoadError);
  }
});
