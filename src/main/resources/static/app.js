const expenseForm = document.querySelector('#expenseForm');
const categoryForm = document.querySelector('#categoryForm');
const expenseList = document.querySelector('#expenseList');
const categoryList = document.querySelector('#categoryList');
const expenseProject = document.querySelector('#expenseProject');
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

// Project Toolbar & Dialog Elements
const projectToolbarBar = document.querySelector('#projectToolbarBar');
const projectMonthFilter = document.querySelector('#projectMonthFilter');
const activeProjectSelect = document.querySelector('#activeProjectSelect');
const projectQuickChipsBar = document.querySelector('#projectQuickChipsBar');
const openNewProjectBtn = document.querySelector('#openNewProjectBtn');
const openManageProjectsBtn = document.querySelector('#openManageProjectsBtn');
const openProjectDialogFromForm = document.querySelector('#openProjectDialogFromForm');
const projectDialog = document.querySelector('#projectDialog');
const projectDialogTitle = document.querySelector('#projectDialogTitle');
const projectDialogSubtitle = document.querySelector('#projectDialogSubtitle');
const projectForm = document.querySelector('#projectForm');
const projectIdInput = document.querySelector('#projectIdInput');
const projectNameInput = document.querySelector('#projectNameInput');
const projectMonthInput = document.querySelector('#projectMonthInput');
const projectMonthFieldWrap = document.querySelector('#projectMonthFieldWrap');
const projectMonthBudgetFields = document.querySelector('#projectMonthBudgetFields');
const projectBudgetInput = document.querySelector('#projectBudgetInput');
const projectStatusFieldWrap = document.querySelector('#projectStatusFieldWrap');
const projectStatusSelect = document.querySelector('#projectStatusSelect');
const projectDescriptionInput = document.querySelector('#projectDescriptionInput');
const projectMessage = document.querySelector('#projectMessage');
const cancelProjectDialog = document.querySelector('#cancelProjectDialog');
const saveProjectSubmitBtn = document.querySelector('#saveProjectSubmitBtn');
const manageProjectsDialog = document.querySelector('#manageProjectsDialog');
const manageProjectsList = document.querySelector('#manageProjectsList');
const closeManageProjectsDialog = document.querySelector('#closeManageProjectsDialog');
const createProjectFromManagerBtn = document.querySelector('#createProjectFromManagerBtn');
const projectsCardsGrid = document.querySelector('#projectsCardsGrid');
const projectsEmptyState = document.querySelector('#projectsEmptyState');
const projectsStatusTabs = document.querySelector('#projectsStatusTabs');
const projectsSectionCreateBtn = document.querySelector('#projectsSectionCreateBtn');
const emptyStateCreateProjectBtn = document.querySelector('#emptyStateCreateProjectBtn');
const projectCategoryDetailsDialog = document.querySelector('#projectCategoryDetailsDialog');
const projectCatDetailsTitle = document.querySelector('#projectCatDetailsTitle');
const projectCatDetailsSubtitle = document.querySelector('#projectCatDetailsSubtitle');
const projectCatDetailsBody = document.querySelector('#projectCatDetailsBody');
const closeProjectCatDetailsDialog = document.querySelector('#closeProjectCatDetailsDialog');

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
const viewProjectsBtn = document.querySelector('#viewProjectsBtn');
const viewDashboardBtn = document.querySelector('#viewDashboardBtn');
const viewExpensesBtn = document.querySelector('#viewExpensesBtn');
const viewCategoriesBtn = document.querySelector('#viewCategoriesBtn');
const projectsSection = document.querySelector('#projectsSection');
const dashboardSection = document.querySelector('#dashboardSection');
const expensesSection = document.querySelector('#expensesSection');
const categoriesSection = document.querySelector('#categoriesSection');
const openCategoryFromSectionBtn = document.querySelector('#openCategoryFromSectionBtn');
// Add Expense Modal Elements
const addExpenseDialog = document.querySelector('#addExpenseDialog');
const closeAddExpenseDialog = document.querySelector('#closeAddExpenseDialog');
const openAddExpenseBtn = document.querySelector('#openAddExpenseBtn');
const openAddExpenseToolbarBtn = document.querySelector('#openAddExpenseToolbarBtn');

// Category Panel Alert Elements
const categoryPanelAlert = document.querySelector('#categoryPanelAlert');
const dismissCategoryAlert = document.querySelector('#dismissCategoryAlert');

// Edit Expense Modal Elements
const editExpenseDialog = document.querySelector('#editExpenseDialog');
const editExpenseForm = document.querySelector('#editExpenseForm');
const editExpenseId = document.querySelector('#editExpenseId');
const editExpenseProject = document.querySelector('#editExpenseProject');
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
let allProjects = [];
let hasInitializedProjectSelection = false;
let projectFormContext = 'toolbar'; // 'toolbar' | 'expenseForm' | 'manager'
let projectsStatusFilter = 'ALL'; // 'ALL' | 'ACTIVE' | 'CLOSED'
let currentUserProfile = {name: 'Account Owner', picture: ''};

const money = {
    symbol: '৳',
    format(val) {
        const num = Number(val) || 0;
        return `${this.symbol}${num.toLocaleString('en-US', {minimumFractionDigits: 2, maximumFractionDigits: 2})}`;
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
        return new Intl.DateTimeFormat('en-GB', {day: 'numeric', month: 'short'}).format(d);
    },

    // Format date to "1 Nov 2026"
    formatFullDate(date) {
        const d = (date instanceof Date) ? date : this.parseLocalDate(date);
        if (!d) return '';
        return new Intl.DateTimeFormat('en-GB', {day: 'numeric', month: 'short', year: 'numeric'}).format(d);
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
            const current = dateMap.get(exp.expenseDate) || {amount: 0, count: 0};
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
                label: String(curr.getDate()),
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
            const current = monthMap.get(mKey) || {amount: 0, count: 0};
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
            const mName = curr.toLocaleString('en-US', {month: 'short'});
            sequence.push({
                key: mKey,
                date: mKey,
                label: mName,
                fullLabel: `${curr.toLocaleString('en-US', {month: 'long', year: 'numeric'})}`,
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
document.querySelector('#today').textContent = new Intl.DateTimeFormat('en-GB', {dateStyle: 'full'}).format(new Date());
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
    const response = await fetch(url, Object.assign({}, options, {headers}));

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
function getCurrentMonthKey(d = new Date()) {
    const year = d.getFullYear();
    const month = String(d.getMonth() + 1).padStart(2, '0');
    return `${year}-${month}`;
}

function formatProjectMonth(monthStr, style = 'short') {
    if (!monthStr || !/^\d{4}-\d{2}$/.test(monthStr)) return monthStr || '';
    const [y, m] = monthStr.split('-').map(Number);
    const dateObj = new Date(y, m - 1, 1);
    return new Intl.DateTimeFormat('en-US', {
        month: style === 'long' ? 'long' : 'short',
        year: 'numeric'
    }).format(dateObj);
}

function expenseQuery() {
    const params = new URLSearchParams();
    const selectedProjectId = activeProjectSelect ? activeProjectSelect.value : '';
    const selectedMonth = projectMonthFilter ? projectMonthFilter.value : '';
    const values = {
        category: categoryFilter.value,
        from: fromFilter.value,
        to: toFilter.value,
        projectId: selectedProjectId,
        month: selectedProjectId ? '' : selectedMonth
    };
    Object.entries(values).forEach(([key, value]) => value && params.set(key, value));
    return params.toString();
}

async function loadProjects() {
    const response = await apiFetch('/api/projects');
    if (!response.ok) throw new Error('Could not load projects.');
    allProjects = await response.json();
    renderProjectsUI();
}

function renderProjectsUI() {
    const currentMonth = getCurrentMonthKey();
    const prevActiveProjectId = activeProjectSelect ? activeProjectSelect.value : '';
    const prevFormProjectId = expenseProject ? expenseProject.value : '';

    const activeMonthFilter = '';
    const visibleProjects = allProjects;

    // 1. Active Project Toolbar Select
    if (activeProjectSelect) {
        const optionsHtml = visibleProjects.map(p =>
            `<option value="${p.id}">${escapeHtml(p.name)} (${escapeHtml(formatProjectMonth(p.projectMonth, 'short'))})</option>`
        ).join('');
        activeProjectSelect.innerHTML = `<option value="">All Projects</option>${optionsHtml}`;
        const stillVisible = visibleProjects.some(p => String(p.id) === String(prevActiveProjectId));
        const currentMonthProject = visibleProjects.find(p => p.projectMonth === currentMonth &&
                (p.status || 'ACTIVE').toUpperCase() !== 'CLOSED') ||
            visibleProjects.find(p => p.projectMonth === currentMonth);
        if (stillVisible) {
            activeProjectSelect.value = prevActiveProjectId;
        } else if (!hasInitializedProjectSelection && currentMonthProject) {
            activeProjectSelect.value = String(currentMonthProject.id);
        } else {
            activeProjectSelect.value = '';
        }
        hasInitializedProjectSelection = hasInitializedProjectSelection || Boolean(prevActiveProjectId || currentMonthProject);
    }

    // 2. Project Quick Switcher Chips Bar
    renderProjectQuickChips(visibleProjects, activeMonthFilter);

    // 3. Add Expense & Edit Expense Project Selects (grouped by month)
    const groupedHtml = buildGroupedProjectOptions(allProjects);
    if (expenseProject) {
        expenseProject.innerHTML = `<option value="">${allProjects.length ? 'Select project' : 'No projects — click + to create'}</option>${groupedHtml}`;
        const selectedActive = activeProjectSelect ? activeProjectSelect.value : '';
        if (selectedActive && allProjects.some(p => String(p.id) === String(selectedActive))) {
            expenseProject.value = selectedActive;
        } else if (prevFormProjectId && allProjects.some(p => String(p.id) === String(prevFormProjectId))) {
            expenseProject.value = prevFormProjectId;
        } else if (visibleProjects.length) {
            expenseProject.value = String(visibleProjects[0].id);
        } else if (allProjects.length) {
            expenseProject.value = String(allProjects[0].id);
        }
        updateAddExpenseTotal();
    }

    if (editExpenseProject) {
        const prevEditVal = editExpenseProject.value;
        editExpenseProject.innerHTML = `<option value="">Select project</option>${groupedHtml}`;
        if (prevEditVal && allProjects.some(p => String(p.id) === String(prevEditVal))) {
            editExpenseProject.value = prevEditVal;
        }
    }

    // 4. Render Projects Cards Grid & Manage Projects list
    renderProjectsCardsGrid();
    renderManageProjectsList();
}

function renderProjectsCardsGrid() {
    if (!projectsCardsGrid) return;
    const activeMonthFilter = projectMonthFilter ? projectMonthFilter.value : '';

    const filtered = allProjects.filter(p => {
        if (activeMonthFilter && p.projectMonth !== activeMonthFilter) return false;
        const status = (p.status || 'ACTIVE').toUpperCase();
        if (projectsStatusFilter !== 'ALL' && status !== projectsStatusFilter) return false;
        return true;
    });

    if (!filtered.length) {
        projectsCardsGrid.innerHTML = '';
        if (projectsEmptyState) projectsEmptyState.style.display = 'flex';
        return;
    }
    if (projectsEmptyState) projectsEmptyState.style.display = 'none';

    const ownerName = currentUserProfile.name || 'Account Owner';
    const avatarUrl = currentUserProfile.picture || `https://ui-avatars.com/api/?name=${encodeURIComponent(ownerName)}&background=059669&color=fff&size=96`;

    projectsCardsGrid.innerHTML = filtered.map(p => {
        const isClosed = (p.status || 'ACTIVE').toUpperCase() === 'CLOSED';
        const spent = Number(p.totalAmount) || 0;
        const entries = Number(p.expenseCount) || 0;
        const categories = Number(p.categoryCount) || 0;
        const hasBudget = p.budget !== null && p.budget !== undefined && Number(p.budget) > 0;
        const budget = hasBudget ? Number(p.budget) : 0;
        const remaining = budget - spent;
        const rawPct = hasBudget ? Math.round((spent / budget) * 100) : 0;
        const barPct = Math.min(100, Math.max(0, rawPct));

        let budgetStatusText = 'On track';
        let budgetStatusClass = 'status-on-track';
        if (hasBudget) {
            if (rawPct > 100) {
                budgetStatusText = 'Over budget';
                budgetStatusClass = 'status-over-budget';
            } else if (rawPct >= 85) {
                budgetStatusText = 'Near limit';
                budgetStatusClass = 'status-near-limit';
            }
        }

        const monthLabel = formatProjectMonth(p.projectMonth, 'short');
        const budgetBoxHtml = hasBudget ? `
      <div class="pcard-box pcard-budget-box">
        <div class="pcard-box-top">
          <span class="pcard-box-label">PROJECT BUDGET</span>
          <span class="pcard-budget-pill ${budgetStatusClass}">${budgetStatusText}</span>
        </div>
        <div class="pcard-budget-amount">${money.format(budget)}</div>
        <div class="pcard-divider"></div>
        <div class="pcard-meta-row">
          <span class="pcard-meta-key">${remaining >= 0 ? 'Remaining' : 'Over by'}</span>
          <span class="pcard-meta-val ${remaining >= 0 ? 'text-emerald' : 'text-danger'}">${money.format(Math.abs(remaining))}</span>
        </div>
        <div class="pcard-meta-row">
          <span class="pcard-meta-key">Budget used</span>
          <span class="pcard-meta-val">${rawPct}%</span>
        </div>
        <div class="pcard-progress-track" aria-hidden="true">
          <div class="pcard-progress-fill ${budgetStatusClass}" style="width: ${barPct}%;"></div>
        </div>
        <div class="pcard-divider"></div>
        <button type="button" class="pcard-cat-link" data-card-action="category-details" data-id="${p.id}">
          <span class="pcard-cat-link-text">View category details</span>
          <span class="pcard-cat-link-count">${categories} ${categories === 1 ? 'category' : 'categories'} &rarr;</span>
        </button>
      </div>
    ` : `
      <div class="pcard-box pcard-budget-box">
        <div class="pcard-box-top">
          <span class="pcard-box-label">PROJECT BUDGET</span>
          <span class="pcard-budget-pill status-no-budget">No budget</span>
        </div>
        <div class="pcard-no-budget-row">
          <span class="pcard-no-budget-text">Set a target budget to track progress</span>
          <button type="button" class="pcard-set-budget-btn" data-card-action="edit-project" data-id="${p.id}">+ Set budget</button>
        </div>
        <div class="pcard-divider"></div>
        <button type="button" class="pcard-cat-link" data-card-action="category-details" data-id="${p.id}">
          <span class="pcard-cat-link-text">View category details</span>
          <span class="pcard-cat-link-count">${categories} ${categories === 1 ? 'category' : 'categories'} &rarr;</span>
        </button>
      </div>
    `;

        return `
      <article class="project-card ${isClosed ? 'is-closed' : ''}">
        <div class="pcard-body">
          <div class="pcard-header">
            <div class="pcard-identity">
              <img class="pcard-avatar" src="${escapeHtml(avatarUrl)}" alt="${escapeHtml(ownerName)}" />
              <div class="pcard-title-wrap">
                <h3 class="pcard-title" title="${escapeHtml(p.name)}">${escapeHtml(p.name)}</h3>
                <p class="pcard-subtitle" title="${escapeHtml(ownerName)} • ${escapeHtml(monthLabel)}">${escapeHtml(ownerName)}</p>
              </div>
            </div>
            <div class="pcard-header-right">
              ${isClosed ? '<span class="pcard-closed-pill">Closed</span>' : ''}
              <div class="pcard-menu-wrap">
                <button type="button" class="pcard-menu-toggle" aria-label="Project options" aria-expanded="false" title="Project actions">
                  <svg width="16" height="16" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
                    <circle cx="12" cy="5" r="1.8"/><circle cx="12" cy="12" r="1.8"/><circle cx="12" cy="19" r="1.8"/>
                  </svg>
                </button>
                <div class="pcard-menu-dropdown" role="menu">
                  <button type="button" class="pcard-menu-item" data-card-action="edit-project" data-id="${p.id}" role="menuitem">
                    Edit Project
                  </button>
                  <button type="button" class="pcard-menu-item" data-card-action="toggle-status" data-id="${p.id}" role="menuitem">
                    ${isClosed ? 'Reopen Project' : 'Close Project'}
                  </button>
                  ${isClosed ? `
                    <button type="button" class="pcard-menu-item pcard-menu-danger" data-card-action="delete-project" data-id="${p.id}" data-name="${escapeHtml(p.name)}" role="menuitem">
                      Delete Project
                    </button>
                  ` : ''}
                </div>
              </div>
            </div>
          </div>

          <div class="pcard-box pcard-spent-box">
            <span class="pcard-box-label">TOTAL SPENT</span>
            <div class="pcard-spent-row">
              <strong class="pcard-spent-amount">${money.format(spent)}</strong>
              <span class="pcard-entries-pill">${entries} ${entries === 1 ? 'entry' : 'entries'}</span>
            </div>
          </div>

          ${budgetBoxHtml}

          <div class="pcard-contributors">
            <span class="pcard-contributors-label">Contributors:</span>
            <div class="pcard-contributors-avatars">
              <img class="pcard-contrib-avatar" src="${escapeHtml(avatarUrl)}" alt="${escapeHtml(ownerName)}" title="${escapeHtml(ownerName)}" />
            </div>
          </div>

          <div class="pcard-footer-actions">
            ${!isClosed ? `
              <button type="button" class="pcard-btn pcard-btn-primary" data-card-action="add-expense" data-id="${p.id}">
                + Expense
              </button>
            ` : ''}
            <button type="button" class="pcard-btn pcard-btn-outline" data-card-action="accounting" data-id="${p.id}">
              Accounting
            </button>
            <button type="button" class="pcard-btn pcard-btn-outline" data-card-action="report" data-id="${p.id}">
              Report
            </button>
          </div>
        </div>
      </article>
    `;
    }).join('');
}

function buildGroupedProjectOptions(projects) {
    if (!projects.length) return '';
    const groups = new Map();
    for (const p of projects) {
        const m = p.projectMonth || 'Other';
        if (!groups.has(m)) groups.set(m, []);
        groups.get(m).push(p);
    }
    const sortedKeys = Array.from(groups.keys()).sort((a, b) => b.localeCompare(a));
    return sortedKeys.map(monthKey => {
        const monthLabel = formatProjectMonth(monthKey, 'long');
        const items = groups.get(monthKey).map(p =>
            `<option value="${p.id}">${escapeHtml(p.name)}</option>`
        ).join('');
        return `<optgroup label="${escapeHtml(monthLabel)}">${items}</optgroup>`;
    }).join('');
}

function renderProjectQuickChips(visibleProjects, activeMonthFilter) {
    if (!projectQuickChipsBar) return;
    const activeId = activeProjectSelect ? activeProjectSelect.value : '';
    const totalCount = visibleProjects.reduce((sum, p) => sum + (Number(p.expenseCount) || 0), 0);
    const totalSum = visibleProjects.reduce((sum, p) => sum + (Number(p.totalAmount) || 0), 0);

    const allChipLabel = activeMonthFilter
        ? `All in ${formatProjectMonth(activeMonthFilter, 'short')}`
        : 'All Projects';

    const chips = [
        `<button type="button" class="project-chip ${!activeId ? 'active' : ''}" data-project-id="">
      <span class="project-chip-name">${escapeHtml(allChipLabel)}</span>
      <span class="project-chip-meta">${totalCount} • ${money.format(totalSum)}</span>
    </button>`
    ];

    for (const p of visibleProjects) {
        const isActive = String(p.id) === String(activeId);
        const monthBadge = !activeMonthFilter
            ? `<span class="project-chip-month">${escapeHtml(formatProjectMonth(p.projectMonth, 'short'))}</span>`
            : '';
        chips.push(`
      <button type="button" class="project-chip ${isActive ? 'active' : ''}" data-project-id="${p.id}" title="${escapeHtml(p.description || p.name)}">
        <span class="project-chip-name">${escapeHtml(p.name)}</span>
        ${monthBadge}
        <span class="project-chip-meta">${p.expenseCount || 0} • ${money.format(p.totalAmount || 0)}</span>
      </button>
    `);
    }

    chips.push(`
    <button type="button" class="project-chip project-chip-add" data-action="create-project" title="Create a new project">
      + New Project
    </button>
  `);

    projectQuickChipsBar.innerHTML = chips.join('');
}

function renderManageProjectsList() {
    if (!manageProjectsList) return;
    if (!allProjects.length) {
        manageProjectsList.innerHTML = `
      <div class="empty-state">
        <p class="empty-title">No projects created yet</p>
        <p class="empty-desc">Click "+ New Project" to create your first project under any month.</p>
      </div>`;
        return;
    }

    const groups = new Map();
    for (const p of allProjects) {
        const m = p.projectMonth || 'Other';
        if (!groups.has(m)) groups.set(m, []);
        groups.get(m).push(p);
    }
    const sortedMonths = Array.from(groups.keys()).sort((a, b) => b.localeCompare(a));

    manageProjectsList.innerHTML = sortedMonths.map(monthKey => {
        const monthProjects = groups.get(monthKey);
        const monthTotal = monthProjects.reduce((sum, p) => sum + (Number(p.totalAmount) || 0), 0);
        return `
      <div class="project-month-group">
        <div class="project-month-group-header">
          <span class="project-month-group-title">${escapeHtml(formatProjectMonth(monthKey, 'long'))}</span>
          <span class="project-month-group-meta">${monthProjects.length} project${monthProjects.length === 1 ? '' : 's'} • ${money.format(monthTotal)}</span>
        </div>
        <div class="project-month-group-items">
          ${monthProjects.map(p => {
            const isClosed = (p.status || 'ACTIVE').toUpperCase() === 'CLOSED';
            return `
            <div class="project-manager-item">
              <div class="project-manager-info">
                <div class="project-manager-title-row">
                  <strong>${escapeHtml(p.name)}</strong>
                  <span class="project-manager-stats">${p.expenseCount || 0} entries • ${money.format(p.totalAmount || 0)}</span>
                </div>
                ${p.description ? `<p class="project-manager-desc">${escapeHtml(p.description)}</p>` : ''}
              </div>
              <div class="project-manager-actions">
                <button type="button" class="pm-btn pm-open" data-action="open" data-id="${p.id}">Select</button>
                <button type="button" class="pm-btn pm-edit" data-action="edit" data-id="${p.id}">Edit</button>
                <button type="button" class="pm-btn pm-delete" data-action="delete" data-id="${p.id}" data-name="${escapeHtml(p.name)}" ${isClosed ? '' : 'disabled title="Close this project before deleting"'}>Delete</button>
              </div>
            </div>
          `;
          }).join('')}
        </div>
      </div>
    `;
    }).join('');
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

    updateAddExpenseTotal();
}

function updateAddExpenseTotal(projectId = null) {
    if (!manageTotalAmount) return;
    const selectedProjectId = projectId !== null && projectId !== undefined
        ? String(projectId)
        : (expenseProject ? expenseProject.value : '');
    const project = allProjects.find(item => String(item.id) === selectedProjectId);
    const total = project ? Number(project.totalAmount) || 0 : 0;
    const items = project ? Number(project.expenseCount) || 0 : 0;

    manageTotalAmount.textContent = money.format(total);
    if (addExpenseTotalPill) {
        addExpenseTotalPill.title = project
            ? `${project.name}: ${money.format(total)} (${items} transaction${items === 1 ? '' : 's'})`
            : 'Select a project to see its total';
    }
}

function renderDashboard(expenses, summary) {
    const total = Number(summary.totalAmount) || 0;
    const items = Number(summary.totalItems) || 0;

    // Daily Average calculation based on active date filters or project span
    const today = new Date();
    const todayStr = DateRangeUtils.formatLocalDate(today);

    let daysCount = 1;
    let subText = '';

    if (fromFilter.value && toFilter.value) {
        daysCount = Math.max(1, DateRangeUtils.getDaysInclusive(fromFilter.value, toFilter.value));
        subText = `per day (over ${daysCount} days)`;
    } else if (fromFilter.value) {
        daysCount = Math.max(1, DateRangeUtils.getDaysInclusive(fromFilter.value, todayStr));
        subText = `per day (over ${daysCount} days)`;
    } else {
        const allInfo = DateRangeUtils.getAllTime(expenses, today);
        daysCount = Math.max(1, DateRangeUtils.getDaysInclusive(allInfo.from, allInfo.to));
        subText = `per day (across ${daysCount} day${daysCount === 1 ? '' : 's'})`;
    }

    const avgPerDay = total > 0 && daysCount > 0 ? (total / daysCount) : 0;

    // 1. KPIs
    kpiTotalAmount.textContent = money.format(total);
    const selectedProjId = activeProjectSelect ? activeProjectSelect.value : '';
    const selectedProjObj = selectedProjId ? allProjects.find(p => String(p.id) === String(selectedProjId)) : null;
    kpiTotalItems.textContent = selectedProjObj
        ? `${items} transaction${items === 1 ? '' : 's'} in ${selectedProjObj.name}`
        : `${items} transaction${items === 1 ? '' : 's'}`;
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
                ${expense.projectName ? `<span class="project-badge" title="${escapeHtml(formatProjectMonth(expense.projectMonth, 'long'))}">${escapeHtml(expense.projectName)}</span>` : ''}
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
    spendingTimelineChart.innerHTML =
        '<p class="empty">No spending activity to chart for this period.</p>';
    return;
  }

  const today = new Date();
  const todayStr = DateRangeUtils.formatLocalDate(today);

  // Exclude future-dated expenses from historical charts.
  const historicalExpenses = expenses.filter(
      e => e.expenseDate && e.expenseDate <= todayStr
  );

  if (!historicalExpenses.length) {
    spendingTimelineChart.innerHTML =
        '<p class="empty">No historical spending activity to chart for this period.</p>';
    return;
  }

  let rangeStartStr = fromFilter ? fromFilter.value : '';
  let rangeEndStr =
      (toFilter && toFilter.value) ? toFilter.value : todayStr;

  if (!rangeStartStr) {
    const allTime = DateRangeUtils.getAllTime(
        historicalExpenses,
        today
    );

    rangeStartStr = allTime.from;

    if (!(toFilter && toFilter.value)) {
      rangeEndStr = allTime.to;
    }
  }

  if (rangeStartStr > rangeEndStr) {
    rangeStartStr = rangeEndStr;
  }

  const dateMap = FinanceAnalytics.aggregateByDate(
      historicalExpenses,
      todayStr
  );

  const daysDiff = DateRangeUtils.getDaysInclusive(
      rangeStartStr,
      rangeEndStr
  );

  let sequence;

  if (daysDiff >= 1 && daysDiff <= 31) {
    sequence = FinanceAnalytics.generateDailySequence(
        rangeStartStr,
        rangeEndStr,
        dateMap
    );
  } else {
    const allDates = Array.from(dateMap.keys()).sort();

    if (allDates.length > 31) {
      const recentDates = allDates.slice(-31);

      sequence = FinanceAnalytics.generateDailySequence(
          recentDates[0],
          recentDates[recentDates.length - 1],
          dateMap
      );
    } else if (allDates.length > 0) {
      sequence = FinanceAnalytics.generateDailySequence(
          allDates[0],
          allDates[allDates.length - 1],
          dateMap
      );
    } else {
      sequence = [];
    }
  }

  if (!sequence.length) {
    spendingTimelineChart.innerHTML =
        '<p class="empty">No spending activity to chart for this period.</p>';
    return;
  }

  const maxVal = Math.max(
      ...sequence.map(item => Number(item.amount) || 0),
      1
  );

  // --------------------------------------------------
  // RESPONSIVE X-AXIS LABEL SPACING
  // --------------------------------------------------

  const chartWidth =
      spendingTimelineChart.getBoundingClientRect().width ||
      600;

  const minLabelWidth = 65;

  const maxVisibleLabels = Math.max(
      2,
      Math.floor(chartWidth / minLabelWidth)
  );

  const labelStep = Math.max(
      1,
      Math.ceil(sequence.length / maxVisibleLabels)
  );

  const shouldShowBarLabel = index => {
    return index % labelStep === 0;
  };

  // --------------------------------------------------
  // SPENDING TRAJECTORY SVG
  // --------------------------------------------------

  const svgW = 540;
  const svgH = 145;

  const padLeft = 48;
  const padRight = 18;
  const padTop = 16;
  const padBottom = 26;

  const plotW = svgW - padLeft - padRight;
  const plotH = svgH - padTop - padBottom;
  const yBase = padTop + plotH;

  const points = sequence.map((item, idx) => {
    const val = Math.max(0, Number(item.amount) || 0);

    const ratio = Math.min(
        1,
        Math.max(0, val / maxVal)
    );

    const x = sequence.length > 1
        ? padLeft + (idx / (sequence.length - 1)) * plotW
        : padLeft + plotW / 2;

    const y = yBase - ratio * plotH;

    return {
      ...item,
      val,
      x,
      y: Math.min(yBase, Math.max(padTop, y))
    };
  });

  let linePathD = '';
  let areaPathD = '';

  if (points.length === 1) {
    const p = points[0];

    linePathD =
        `M ${padLeft.toFixed(1)} ${p.y.toFixed(1)} ` +
        `L ${(padLeft + plotW).toFixed(1)} ${p.y.toFixed(1)}`;

    areaPathD =
        `M ${padLeft.toFixed(1)} ${p.y.toFixed(1)} ` +
        `L ${(padLeft + plotW).toFixed(1)} ${p.y.toFixed(1)} ` +
        `L ${(padLeft + plotW).toFixed(1)} ${yBase.toFixed(1)} ` +
        `L ${padLeft.toFixed(1)} ${yBase.toFixed(1)} Z`;

  } else if (points.length > 1) {
    linePathD = points.map((p, i) =>
        `${i === 0 ? 'M' : 'L'} ` +
        `${p.x.toFixed(1)} ${p.y.toFixed(1)}`
    ).join(' ');

    const firstP = points[0];
    const lastP = points[points.length - 1];

    areaPathD =
        `${linePathD} ` +
        `L ${lastP.x.toFixed(1)} ${yBase.toFixed(1)} ` +
        `L ${firstP.x.toFixed(1)} ${yBase.toFixed(1)} Z`;
  }

  const yTop = padTop;
  const yMid = padTop + plotH / 2;

  const formatYLabel = value =>
      value >= 1000
          ? `৳${(value / 1000).toFixed(1)}k`
          : `৳${Math.round(value)}`;

  // SVG has a fixed coordinate system, so calculate
  // spacing using the actual available plot width.
  const svgLabelGap = 60;

  const maxSvgLabels = Math.max(
      2,
      Math.floor(plotW / svgLabelGap)
  );

  const svgLabelStep = Math.max(
      1,
      Math.ceil(points.length / maxSvgLabels)
  );

  // --------------------------------------------------
  // RENDER CHARTS
  // --------------------------------------------------

  spendingTimelineChart.innerHTML = `
    <div class="chart-bars-wrap"
         style="display:flex; width:100%; min-width:0;">

      ${sequence.map((item, idx) => {
    const val = Math.max(0, Number(item.amount) || 0);
    const count = item.count || 0;

    const heightPct = val > 0
        ? Math.max(Math.round((val / maxVal) * 100), 6)
        : 0;

    const dayLabel = escapeHtml(item.label || item.date);

    let colorClass = 'bar-teal';

    if (val === 0) {
      colorClass = 'bar-zero';
    } else if (val >= 1000) {
      colorClass = 'bar-dark-teal';
    }

    const txCountLabel =
        `${count} transaction${count === 1 ? '' : 's'}`;

    const tooltipText =
        `${escapeHtml(item.fullLabel || item.date)}: ` +
        `${money.format(val)} (${txCountLabel})`;

    const showLabel = shouldShowBarLabel(idx);

    return `
          <div class="chart-col"
               style="flex:1 1 0; min-width:0;">

            <div class="chart-tooltip">
              ${tooltipText}
            </div>

            <div class="chart-bar-outer">
              <div class="chart-bar-inner ${colorClass}"
                   style="height:${heightPct}%;">
              </div>
            </div>

        <span class="chart-x-label"
            style="
            display:block;
            width:100%;
            height:18px;
            line-height:18px;
            flex-shrink:0;
            box-sizing:border-box;
            text-align:center;
            white-space:nowrap;
            overflow:visible;
            font-size:11px;
             ">
            ${showLabel ? dayLabel : '&nbsp;'}
        </span>     

          </div>
        `;
  }).join('')}

    </div>

    <div class="chart-legend">
      <span class="legend-item">
        <span class="legend-dot bar-teal"></span>
        &lt; ${money.symbol}1,000
      </span>

      <span class="legend-item">
        <span class="legend-dot bar-dark-teal"></span>
        &ge; ${money.symbol}1,000
      </span>
    </div>

    <!-- Spending Trend Line Graph -->
    <div class="line-trend-section">

      <div class="line-trend-header">
        <div class="line-trend-title">

          <svg width="15" height="15"
               viewBox="0 0 24 24"
               fill="none"
               stroke="currentColor"
               stroke-width="2.3"
               stroke-linecap="round"
               stroke-linejoin="round">
            <polyline
              points="22 12 18 12 15 21 9 3 6 12 2 12"/>
          </svg>

          <span>Spending Trajectory (Daily Trend)</span>
        </div>

        <span class="line-trend-meta">
          Daily spending pattern
        </span>
      </div>

      <div class="line-graph-svg-wrap">

        <svg class="line-graph-svg"
             viewBox="0 0 ${svgW} ${svgH}"
             preserveAspectRatio="none">

          <defs>
            <clipPath id="chartPlotClip">
              <rect
                x="${padLeft}"
                y="${padTop}"
                width="${plotW}"
                height="${plotH + 1}" />
            </clipPath>

            <linearGradient
              id="trendAreaGradient"
              x1="0" y1="0"
              x2="0" y2="1">

              <stop
                offset="0%"
                stop-color="currentColor"
                stop-opacity="0.32"
                style="color:var(--module-primary,#087f78);" />

              <stop
                offset="100%"
                stop-color="currentColor"
                stop-opacity="0.02"
                style="color:var(--module-primary,#087f78);" />
            </linearGradient>
          </defs>

          <!-- Horizontal grid lines -->
          <line class="trend-grid-line"
                x1="${padLeft}"
                y1="${yTop.toFixed(1)}"
                x2="${(padLeft + plotW).toFixed(1)}"
                y2="${yTop.toFixed(1)}" />

          <text class="trend-y-label"
                x="${(padLeft - 6).toFixed(1)}"
                y="${yTop.toFixed(1)}"
                text-anchor="end">
            ${formatYLabel(maxVal)}
          </text>

          <line class="trend-grid-line"
                x1="${padLeft}"
                y1="${yMid.toFixed(1)}"
                x2="${(padLeft + plotW).toFixed(1)}"
                y2="${yMid.toFixed(1)}" />

          <text class="trend-y-label"
                x="${(padLeft - 6).toFixed(1)}"
                y="${yMid.toFixed(1)}"
                text-anchor="end">
            ${formatYLabel(maxVal / 2)}
          </text>

          <line class="trend-axis-line"
                x1="${padLeft}"
                y1="${yBase.toFixed(1)}"
                x2="${(padLeft + plotW).toFixed(1)}"
                y2="${yBase.toFixed(1)}" />

          <text class="trend-y-label"
                x="${(padLeft - 6).toFixed(1)}"
                y="${yBase.toFixed(1)}"
                text-anchor="end">
            ৳0
          </text>

          <!-- Spending area and line -->
          ${areaPathD ? `
            <path
              class="trend-area-path"
              d="${areaPathD}"
              clip-path="url(#chartPlotClip)" />
          ` : ''}

          ${linePathD ? `
            <path
              class="trend-line-path"
              d="${linePathD}"
              clip-path="url(#chartPlotClip)" />
          ` : ''}

          <!-- Spending data points -->
          ${points.map(p => {
    const count = p.count || 0;

    const txCountLabel =
        `${count} transaction${count === 1 ? '' : 's'}`;

    return `
              <circle
                class="trend-point"
                cx="${p.x.toFixed(1)}"
                cy="${p.y.toFixed(1)}"
                r="3.5">

                <title>
                  ${escapeHtml(p.fullLabel || p.label || p.date)}:
                  ${money.format(p.val)}
                  (${txCountLabel})
                </title>

              </circle>
            `;
  }).join('')}

          <!-- Responsive SVG X-axis labels -->
          ${points.map((p, idx) => {
    const showLabel =
        idx % svgLabelStep === 0;

    if (!showLabel) return '';

    // Use a shorter label on the line graph.
    const labelStr = escapeHtml(
        p.label || p.date
    );

    return `
              <text
                class="trend-x-label"
                x="${p.x.toFixed(1)}"
                y="${(yBase + 16).toFixed(1)}"
                text-anchor="middle">
                ${labelStr}
              </text>
            `;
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
            ${expense.projectName ? `<span class="project-badge" title="${escapeHtml(formatProjectMonth(expense.projectMonth, 'long'))}">${escapeHtml(expense.projectName)}</span>` : ''}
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
    return new Intl.DateTimeFormat('en-GB', {
        day: 'numeric',
        month: 'short',
        year: 'numeric'
    }).format(new Date(`${date}T00:00:00`));
}

function formatShortDate(date) {
    return new Intl.DateTimeFormat('en-GB', {day: 'numeric', month: 'short'}).format(new Date(`${date}T00:00:00`));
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

function openAddExpenseModal(projectId = null) {
    if (!addExpenseDialog) return;
    if (formMessage) formMessage.textContent = '';

    const targetProjectId = projectId !== null && projectId !== undefined
        ? String(projectId)
        : (activeProjectSelect && activeProjectSelect.value ? activeProjectSelect.value : '');

    if (expenseProject && targetProjectId) {
        expenseProject.value = targetProjectId;
    }
    updateAddExpenseTotal(targetProjectId || null);
    if (expenseForm && expenseForm.expenseDate && !expenseForm.expenseDate.value) {
        expenseForm.expenseDate.value = DateRangeUtils.formatLocalDate(new Date());
    }

    if (typeof addExpenseDialog.showModal === 'function') {
        if (!addExpenseDialog.open) addExpenseDialog.showModal();
    } else {
        addExpenseDialog.classList.add('dialog-fallback-open');
        addExpenseDialog.setAttribute('open', '');
    }

    requestAnimationFrame(() => {
        if (expenseCategory && !expenseCategory.value) {
            expenseCategory.focus();
        } else if (expenseForm && expenseForm.amount) {
            expenseForm.amount.focus();
        }
    });
}

function closeAddExpenseModal() {
    if (!addExpenseDialog) return;
    if (typeof addExpenseDialog.close === 'function' && addExpenseDialog.open) {
        addExpenseDialog.close();
    } else {
        addExpenseDialog.removeAttribute('open');
    }
    addExpenseDialog.classList.remove('dialog-fallback-open');
}

if (openAddExpenseBtn) {
    openAddExpenseBtn.addEventListener('click', () => openAddExpenseModal());
}
if (openAddExpenseToolbarBtn) {
    openAddExpenseToolbarBtn.addEventListener('click', () => openAddExpenseModal());
}
if (closeAddExpenseDialog) {
    closeAddExpenseDialog.addEventListener('click', closeAddExpenseModal);
}
if (addExpenseDialog) {
    addExpenseDialog.addEventListener('click', event => {
        if (event.target === addExpenseDialog) closeAddExpenseModal();
    });
}
document.addEventListener('keydown', event => {
    if (event.key !== 'Escape' || !addExpenseDialog || !addExpenseDialog.classList.contains('dialog-fallback-open')) {
        return;
    }
    const nestedOpen = (categoryDialog && (categoryDialog.open || categoryDialog.classList.contains('dialog-fallback-open')))
        || (projectDialog && (projectDialog.open || projectDialog.classList.contains('dialog-fallback-open')));
    if (!nestedOpen) {
        closeAddExpenseModal();
    }
});

// Form Handlers
expenseForm.addEventListener('submit', async event => {
    event.preventDefault();
    formMessage.textContent = '';
    const data = Object.fromEntries(new FormData(expenseForm));
    const submittedProjectId = data.projectId;
    if (!submittedProjectId) {
        formMessage.textContent = 'Please select or create a project first.';
        showToast('Project Required', 'Select an existing project or create a new one first.', 'error');
        return;
    }
    data.projectId = Number(submittedProjectId);
    data.amount = Number(data.amount);
    data.title = (data.note && data.note.trim()) ? data.note.trim() : data.category;
    try {
        const response = await apiFetch('/api/expenses', {
            method: 'POST',
            headers: {'Content-Type': 'application/json'},
            body: JSON.stringify(data)
        });
        if (!response.ok) throw new Error(await errorMessage(response, 'Could not add the expense.'));
        expenseForm.reset();
        expenseForm.expenseDate.value = DateRangeUtils.formatLocalDate(new Date());
        if (expenseProject && submittedProjectId) {
            expenseProject.value = submittedProjectId;
        }
        closeAddExpenseModal();
        showToast('Expense Added', `"${data.title}" was recorded successfully.`, 'success');
        currentExpensePage = 1;
        await Promise.all([loadProjects(), loadExpenses()]);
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
            headers: {'Content-Type': 'application/json'},
            body: JSON.stringify({name: categoryName.value})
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
function openCategoryModal() {
    categoryMessage.textContent = '';
    if (typeof categoryDialog.showModal === 'function') {
        categoryDialog.showModal();
    } else {
        categoryDialog.classList.add('dialog-fallback-open');
        categoryDialog.setAttribute('open', '');
    }
    categoryName.focus();
}

document.querySelector('#openCategoryDialog').addEventListener('click', openCategoryModal);
if (openCategoryFromSectionBtn) {
    openCategoryFromSectionBtn.addEventListener('click', openCategoryModal);
}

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
    const {action, id, name} = target.dataset;
    if (!action) return;

    hideCategoryAlert();

    if (action === 'edit') {
        const updatedName = window.prompt('Rename category to:', name);
        if (!updatedName?.trim()) return;
        try {
            const response = await apiFetch(`/api/categories/${id}`, {
                method: 'PUT',
                headers: {'Content-Type': 'application/json'},
                body: JSON.stringify({name: updatedName.trim()})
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
            const response = await apiFetch(`/api/categories/${id}`, {method: 'DELETE'});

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

// Project Dialog & Toolbar Handlers
function openProjectModal(projectToEdit = null, context = 'toolbar') {
    if (!projectDialog) return;
    projectFormContext = context;
    projectMessage.textContent = '';

    if (projectToEdit) {
        projectDialogTitle.textContent = 'Edit Project';
        projectDialogSubtitle.textContent = 'Update project name, month, budget, or status.';
        saveProjectSubmitBtn.textContent = 'Save Changes';
        projectIdInput.value = projectToEdit.id;
        projectNameInput.value = projectToEdit.name || '';
        projectMonthInput.value = projectToEdit.projectMonth || getCurrentMonthKey();
        if (projectMonthFieldWrap) projectMonthFieldWrap.style.display = '';
        if (projectMonthInput) projectMonthInput.required = true;
        if (projectMonthBudgetFields) projectMonthBudgetFields.style.gridTemplateColumns = '';
        if (projectBudgetInput) {
            projectBudgetInput.value = (projectToEdit.budget !== null && projectToEdit.budget !== undefined) ? projectToEdit.budget : '';
        }
        if (projectStatusFieldWrap) projectStatusFieldWrap.style.display = 'block';
        if (projectStatusSelect) projectStatusSelect.value = (projectToEdit.status || 'ACTIVE').toUpperCase();
        projectDescriptionInput.value = projectToEdit.description || '';
    } else {
        projectDialogTitle.textContent = 'Create New Project';
        projectDialogSubtitle.textContent = 'New projects are automatically assigned to the current month.';
        saveProjectSubmitBtn.textContent = 'Create Project';
        projectIdInput.value = '';
        projectNameInput.value = '';
        projectMonthInput.value = getCurrentMonthKey();
        if (projectMonthFieldWrap) projectMonthFieldWrap.style.display = 'none';
        if (projectMonthInput) projectMonthInput.required = false;
        if (projectMonthBudgetFields) projectMonthBudgetFields.style.gridTemplateColumns = '1fr';
        if (projectBudgetInput) projectBudgetInput.value = '';
        if (projectStatusFieldWrap) projectStatusFieldWrap.style.display = 'none';
        if (projectStatusSelect) projectStatusSelect.value = 'ACTIVE';
        projectDescriptionInput.value = '';
    }

    if (typeof projectDialog.showModal === 'function') {
        projectDialog.showModal();
    } else {
        projectDialog.classList.add('dialog-fallback-open');
        projectDialog.setAttribute('open', '');
    }
    projectNameInput.focus();
}

function closeProjectModal() {
    if (!projectDialog) return;
    if (typeof projectDialog.close === 'function' && projectDialog.open) {
        projectDialog.close();
    } else {
        projectDialog.removeAttribute('open');
    }
    projectDialog.classList.remove('dialog-fallback-open');
}

function openManageProjectsModal() {
    if (!manageProjectsDialog) return;
    renderManageProjectsList();
    if (typeof manageProjectsDialog.showModal === 'function') {
        manageProjectsDialog.showModal();
    } else {
        manageProjectsDialog.classList.add('dialog-fallback-open');
        manageProjectsDialog.setAttribute('open', '');
    }
}

function closeManageProjectsModal() {
    if (!manageProjectsDialog) return;
    if (typeof manageProjectsDialog.close === 'function' && manageProjectsDialog.open) {
        manageProjectsDialog.close();
    } else {
        manageProjectsDialog.removeAttribute('open');
    }
    manageProjectsDialog.classList.remove('dialog-fallback-open');
}

if (openNewProjectBtn) {
    openNewProjectBtn.addEventListener('click', () => openProjectModal(null, 'toolbar'));
}
if (projectsSectionCreateBtn) {
    projectsSectionCreateBtn.addEventListener('click', () => openProjectModal(null, 'toolbar'));
}
if (emptyStateCreateProjectBtn) {
    emptyStateCreateProjectBtn.addEventListener('click', () => openProjectModal(null, 'toolbar'));
}
if (openProjectDialogFromForm) {
    openProjectDialogFromForm.addEventListener('click', () => openProjectModal(null, 'expenseForm'));
}
if (openManageProjectsBtn) {
    openManageProjectsBtn.addEventListener('click', openManageProjectsModal);
}
if (createProjectFromManagerBtn) {
    createProjectFromManagerBtn.addEventListener('click', () => openProjectModal(null, 'manager'));
}
if (cancelProjectDialog) {
    cancelProjectDialog.addEventListener('click', closeProjectModal);
}
if (closeManageProjectsDialog) {
    closeManageProjectsDialog.addEventListener('click', closeManageProjectsModal);
}
if (projectDialog) {
    projectDialog.addEventListener('click', event => {
        if (event.target === projectDialog) closeProjectModal();
    });
}
if (manageProjectsDialog) {
    manageProjectsDialog.addEventListener('click', event => {
        if (event.target === manageProjectsDialog) closeManageProjectsModal();
    });
}

function closeProjectCategoryDetailsModal() {
    if (!projectCategoryDetailsDialog) return;
    if (typeof projectCategoryDetailsDialog.close === 'function' && projectCategoryDetailsDialog.open) {
        projectCategoryDetailsDialog.close();
    } else {
        projectCategoryDetailsDialog.removeAttribute('open');
    }
    projectCategoryDetailsDialog.classList.remove('dialog-fallback-open');
}

if (closeProjectCatDetailsDialog) {
    closeProjectCatDetailsDialog.addEventListener('click', closeProjectCategoryDetailsModal);
}
if (projectCategoryDetailsDialog) {
    projectCategoryDetailsDialog.addEventListener('click', event => {
        if (event.target === projectCategoryDetailsDialog) closeProjectCategoryDetailsModal();
    });
}

async function openProjectCategoryDetailsModal(projectId) {
    const project = allProjects.find(p => String(p.id) === String(projectId));
    if (!project || !projectCategoryDetailsDialog) return;

    projectCatDetailsTitle.textContent = `${project.name} — Categories`;
    projectCatDetailsSubtitle.textContent = `${formatProjectMonth(project.projectMonth, 'long')} • ${project.expenseCount || 0} entries (${money.format(project.totalAmount || 0)})`;
    projectCatDetailsBody.innerHTML = '<p class="empty">Loading category breakdown...</p>';

    if (typeof projectCategoryDetailsDialog.showModal === 'function') {
        projectCategoryDetailsDialog.showModal();
    } else {
        projectCategoryDetailsDialog.classList.add('dialog-fallback-open');
        projectCategoryDetailsDialog.setAttribute('open', '');
    }

    try {
        const res = await apiFetch(`/api/expenses/summary?projectId=${project.id}`);
        if (!res.ok) throw new Error('Could not load category summary.');
        const summary = await res.json();
        const total = Number(summary.totalAmount) || 0;
        const entries = Object.entries(summary.totalByCategory || {}).sort((a, b) => Number(b[1]) - Number(a[1]));

        if (!entries.length) {
            projectCatDetailsBody.innerHTML = '<p class="empty">No expenses logged in this project yet.</p>';
            return;
        }

        projectCatDetailsBody.innerHTML = entries.map(([catName, catTotal], idx) => {
            const amt = Number(catTotal) || 0;
            const pct = total > 0 ? ((amt / total) * 100).toFixed(1) : '0';
            const gradient = PALETTE[idx % PALETTE.length];
            return `
        <div class="breakdown-item">
          <div class="breakdown-info">
            <div class="breakdown-name-group">
              <span class="breakdown-name">${escapeHtml(catName)}</span>
            </div>
            <div class="breakdown-stats">
              <span class="breakdown-amount">${money.format(amt)}</span>
              <span class="breakdown-percentage">${pct}%</span>
            </div>
          </div>
          <div class="progress-track" aria-hidden="true">
            <div class="progress-fill" style="width: ${pct}%; background: ${gradient};"></div>
          </div>
        </div>
      `;
        }).join('');
    } catch (err) {
        projectCatDetailsBody.innerHTML = `<p class="empty">${escapeHtml(err.message)}</p>`;
    }
}

if (projectsStatusTabs) {
    projectsStatusTabs.addEventListener('click', event => {
        const btn = event.target.closest('.projects-status-btn');
        if (!btn) return;
        projectsStatusFilter = btn.dataset.status || 'ALL';
        projectsStatusTabs.querySelectorAll('.projects-status-btn').forEach(b => {
            b.classList.toggle('active', b === btn);
        });
        renderProjectsCardsGrid();
    });
}

function closeAllProjectCardMenus() {
    if (!projectsCardsGrid) return;
    projectsCardsGrid.querySelectorAll('.pcard-menu-wrap.open').forEach(wrap => {
        wrap.classList.remove('open');
        const toggle = wrap.querySelector('.pcard-menu-toggle');
        if (toggle) toggle.setAttribute('aria-expanded', 'false');
    });
}

document.addEventListener('click', event => {
    if (!event.target.closest('.pcard-menu-wrap')) {
        closeAllProjectCardMenus();
    }
});

if (projectsCardsGrid) {
    projectsCardsGrid.addEventListener('click', async event => {
        const menuToggle = event.target.closest('.pcard-menu-toggle');
        if (menuToggle) {
            event.stopPropagation();
            const wrap = menuToggle.closest('.pcard-menu-wrap');
            const wasOpen = wrap && wrap.classList.contains('open');
            closeAllProjectCardMenus();
            if (wrap && !wasOpen) {
                wrap.classList.add('open');
                menuToggle.setAttribute('aria-expanded', 'true');
            }
            return;
        }

        const btn = event.target.closest('[data-card-action]');
        if (!btn) return;
        closeAllProjectCardMenus();
        const action = btn.dataset.cardAction;
        const id = btn.dataset.id;
        const project = allProjects.find(p => String(p.id) === String(id));
        if (!project) return;

        if (action === 'add-expense') {
            openAddExpenseModal(project.id);
        } else if (action === 'accounting' || action === 'report') {
            if (projectMonthFilter && projectMonthFilter.value && projectMonthFilter.value !== project.projectMonth) {
                projectMonthFilter.value = project.projectMonth;
                renderProjectsUI();
            }
            if (activeProjectSelect) activeProjectSelect.value = String(project.id);
            if (expenseProject) expenseProject.value = String(project.id);
            updateAddExpenseTotal(project.id);
            const activeMonthFilter = projectMonthFilter ? projectMonthFilter.value : '';
            const visibleProjects = activeMonthFilter
                ? allProjects.filter(p => p.projectMonth === activeMonthFilter)
                : allProjects;
            renderProjectQuickChips(visibleProjects, activeMonthFilter);

            switchMainTab(action === 'report' ? 'dashboard' : 'expenses');
            currentExpensePage = 1;
            await loadExpenses();
        } else if (action === 'category-details') {
            openProjectCategoryDetailsModal(project.id);
        } else if (action === 'edit-project') {
            openProjectModal(project, 'toolbar');
        } else if (action === 'toggle-status') {
            const isClosed = (project.status || 'ACTIVE').toUpperCase() === 'CLOSED';
            const endpoint = isClosed ? `/api/projects/${project.id}/reopen` : `/api/projects/${project.id}/close`;
            try {
                const res = await apiFetch(endpoint, {method: 'POST'});
                if (!res.ok) throw new Error(await errorMessage(res, 'Could not update project status.'));
                showToast(
                    isClosed ? 'Project Reopened' : 'Project Closed',
                    `"${project.name}" is now ${isClosed ? 'Active' : 'Closed'}.`,
                    'success'
                );
                await loadProjects();
            } catch (err) {
                showToast('Status Update Failed', err.message, 'error');
            }
        } else if (action === 'delete-project') {
            const count = Number(project.expenseCount) || 0;
            const confirmMsg = count > 0
                ? `Delete closed project "${project.name}" and its ${count} expense ${count === 1 ? 'entry' : 'entries'}? This action cannot be undone.`
                : `Delete closed project "${project.name}"?`;
            if (!window.confirm(confirmMsg)) return;
            try {
                const res = await apiFetch(`/api/projects/${project.id}`, {method: 'DELETE'});
                if (!res.ok) throw new Error(await errorMessage(res, 'Could not delete project.'));
                showToast('Project Deleted', `Project "${project.name}" was removed.`, 'success');
                await loadProjects();
                await loadExpenses();
            } catch (err) {
                showToast('Cannot Delete Project', err.message, 'error');
            }
        }
    });
}

if (projectForm) {
    projectForm.addEventListener('submit', async event => {
        event.preventDefault();
        projectMessage.textContent = '';
        const editingId = projectIdInput.value;
        const rawBudget = projectBudgetInput ? projectBudgetInput.value.trim() : '';
        const payload = {
            name: projectNameInput.value.trim(),
            projectMonth: editingId ? projectMonthInput.value : getCurrentMonthKey(),
            description: projectDescriptionInput.value.trim(),
            budget: rawBudget !== '' ? Number(rawBudget) : null,
            status: editingId && projectStatusSelect ? projectStatusSelect.value : 'ACTIVE'
        };

        try {
            const response = await apiFetch(editingId ? `/api/projects/${editingId}` : '/api/projects', {
                method: editingId ? 'PUT' : 'POST',
                headers: {'Content-Type': 'application/json'},
                body: JSON.stringify(payload)
            });
            if (!response.ok) throw new Error(await errorMessage(response, 'Could not save project.'));
            const saved = await response.json();
            closeProjectModal();

            // If filtering by a different month, switch month filter to the saved project's month or clear it
            if (projectMonthFilter && projectMonthFilter.value && projectMonthFilter.value !== saved.projectMonth) {
                projectMonthFilter.value = saved.projectMonth;
            }

            await loadProjects();

            if (projectFormContext === 'expenseForm' && expenseProject) {
                expenseProject.value = String(saved.id);
                updateAddExpenseTotal(saved.id);
            } else if (projectFormContext === 'toolbar' && activeProjectSelect) {
                activeProjectSelect.value = String(saved.id);
                if (expenseProject) expenseProject.value = String(saved.id);
                updateAddExpenseTotal(saved.id);
                renderProjectQuickChips(
                    projectMonthFilter && projectMonthFilter.value
                        ? allProjects.filter(p => p.projectMonth === projectMonthFilter.value)
                        : allProjects,
                    projectMonthFilter ? projectMonthFilter.value : ''
                );
            }

            showToast(
                editingId ? 'Project Updated' : 'Project Created',
                `"${saved.name}" (${formatProjectMonth(saved.projectMonth, 'short')}) saved.`,
                'success'
            );
            currentExpensePage = 1;
            await loadExpenses();
        } catch (error) {
            projectMessage.textContent = error.message;
        }
    });
}

if (manageProjectsList) {
    manageProjectsList.addEventListener('click', async event => {
        const btn = event.target.closest('[data-action]');
        if (!btn) return;
        const {action, id, name} = btn.dataset;
        const project = allProjects.find(p => String(p.id) === String(id));

        if (action === 'open' && project) {
            if (projectMonthFilter) projectMonthFilter.value = project.projectMonth || '';
            renderProjectsUI();
            if (activeProjectSelect) activeProjectSelect.value = String(project.id);
            if (expenseProject) expenseProject.value = String(project.id);
            updateAddExpenseTotal(project.id);
            renderProjectQuickChips(
                projectMonthFilter && projectMonthFilter.value
                    ? allProjects.filter(p => p.projectMonth === projectMonthFilter.value)
                    : allProjects,
                projectMonthFilter ? projectMonthFilter.value : ''
            );
            closeManageProjectsModal();
            currentExpensePage = 1;
            await loadExpenses();
        } else if (action === 'edit' && project) {
            openProjectModal(project, 'manager');
        } else if (action === 'delete') {
            if (btn.disabled) return;
            const count = project ? (Number(project.expenseCount) || 0) : 0;
            const confirmMsg = count > 0
                ? `Delete closed project "${name || ''}" and its ${count} expense ${count === 1 ? 'entry' : 'entries'}? This action cannot be undone.`
                : `Delete closed project "${name || ''}"?`;
            if (!window.confirm(confirmMsg)) return;
            try {
                const response = await apiFetch(`/api/projects/${id}`, {method: 'DELETE'});
                if (!response.ok) {
                    const msg = await errorMessage(response, 'Could not delete project.');
                    showToast('Cannot Delete Project', msg, 'error');
                    return;
                }
                showToast('Project Deleted', `Project "${name || ''}" was removed.`, 'success');
                await loadProjects();
                await loadExpenses();
            } catch (err) {
                showToast('Network Error', err.message, 'error');
            }
        }
    });
}

if (activeProjectSelect) {
    activeProjectSelect.addEventListener('change', () => {
        currentExpensePage = 1;
        if (activeProjectSelect.value && expenseProject) {
            expenseProject.value = activeProjectSelect.value;
            updateAddExpenseTotal(activeProjectSelect.value);
        }
        const activeMonthFilter = projectMonthFilter ? projectMonthFilter.value : '';
        const visibleProjects = activeMonthFilter
            ? allProjects.filter(p => p.projectMonth === activeMonthFilter)
            : allProjects;
        renderProjectQuickChips(visibleProjects, activeMonthFilter);
        loadExpenses().catch(showLoadError);
    });
}

if (expenseProject) {
    expenseProject.addEventListener('change', () => {
        updateAddExpenseTotal(expenseProject.value);
    });
}

if (projectQuickChipsBar) {
    projectQuickChipsBar.addEventListener('click', event => {
        const addBtn = event.target.closest('[data-action="create-project"]');
        if (addBtn) {
            openProjectModal(null, 'toolbar');
            return;
        }
        const chip = event.target.closest('.project-chip[data-project-id]');
        if (!chip) return;
        const projectId = chip.dataset.projectId || '';
        if (activeProjectSelect) {
            activeProjectSelect.value = projectId;
        }
        if (projectId && expenseProject) {
            expenseProject.value = projectId;
            updateAddExpenseTotal(projectId);
        }
        const activeMonthFilter = projectMonthFilter ? projectMonthFilter.value : '';
        const visibleProjects = activeMonthFilter
            ? allProjects.filter(p => p.projectMonth === activeMonthFilter)
            : allProjects;
        renderProjectQuickChips(visibleProjects, activeMonthFilter);
        currentExpensePage = 1;
        loadExpenses().catch(showLoadError);
    });
}

// Filters
for (const filter of [categoryFilter, fromFilter, toFilter]) {
    filter.addEventListener('change', () => {
        currentExpensePage = 1;
        loadExpenses().catch(showLoadError);
    });
}

// Edit Expense Modal Handlers
function openEditExpenseModal(id) {
    const expense = currentExpenses.find(e => String(e.id) === String(id));
    if (!expense) return;

    editExpenseId.value = expense.id;
    if (editExpenseProject) {
        editExpenseProject.value = expense.projectId ? String(expense.projectId) : '';
    }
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
        data.projectId = data.projectId ? Number(data.projectId) : null;
        delete data.id;
        data.title = (data.note && data.note.trim()) ? data.note.trim() : (data.category || (editExpenseTitle ? editExpenseTitle.value : ''));

        try {
            const response = await apiFetch(`/api/expenses/${id}`, {
                method: 'PUT',
                headers: {'Content-Type': 'application/json'},
                body: JSON.stringify(data)
            });
            if (!response.ok) throw new Error(await errorMessage(response, 'Could not update expense.'));
            closeEditExpenseModal();
            showToast('Expense Updated', `"${data.title}" was updated successfully.`, 'success');
            currentExpensePage = 1;
            await Promise.all([loadProjects(), loadExpenses()]);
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
    const {action, id} = target.dataset;
    if (!action || !id) return;

    if (action === 'delete') {
        if (!window.confirm('Delete this transaction?')) return;
        try {
            const response = await apiFetch(`/api/expenses/${id}`, {method: 'DELETE'});
            if (!response.ok) {
                const msg = await errorMessage(response, `Could not delete expense (HTTP ${response.status}).`);
                showToast('Cannot Delete Expense', msg, 'error');
                return;
            }
            showToast('Expense Deleted', 'Transaction removed.', 'success');
            currentExpensePage = 1;
            await Promise.all([loadProjects(), loadExpenses()]);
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
            if (listPanel) listPanel.scrollIntoView({behavior: 'smooth', block: 'start'});
        } else if (nextBtn) {
            const totalPages = Math.ceil(currentExpenses.length / EXPENSES_PER_PAGE);
            if (currentExpensePage < totalPages) {
                currentExpensePage++;
                renderExpenses(currentExpenses);
                const listPanel = document.querySelector('.list-panel');
                if (listPanel) listPanel.scrollIntoView({behavior: 'smooth', block: 'start'});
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
    },
    ledger: {
        title: 'Personal Ledger',
        subtitle: 'Track payables, receivables, and settlements.',
        pageTitle: 'Personal Ledger | Finance Hub',
        badge: 'FINANCE HUB • LEDGER'
    }
};

const moduleSwitchExpenses = document.querySelector('#moduleSwitchExpenses');
const moduleSwitchTrips = document.querySelector('#moduleSwitchTrips');
const moduleSwitchLedger = document.querySelector('#moduleSwitchLedger');
const moduleHeaderTitle = document.querySelector('#moduleHeaderTitle');
const moduleHeaderSubtitle = document.querySelector('#moduleHeaderSubtitle');
const moduleBrandBadgeText = document.querySelector('#moduleBrandBadgeText');
const expensesNavGroup = document.querySelector('#expensesNavGroup');
const tripsNavGroup = document.querySelector('#tripsNavGroup');
const ledgerNavGroup = document.querySelector('#ledgerNavGroup');
const viewTripsBtn = document.querySelector('#viewTripsBtn');
const tripsSection = document.querySelector('#tripsSection');
const ledgerSection = document.querySelector('#ledgerSection');

let currentActiveModule = 'expenses';

function switchModule(moduleName, saveState = true) {
    if (!Object.prototype.hasOwnProperty.call(MODULES, moduleName)) {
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
    [moduleSwitchExpenses, moduleSwitchTrips, moduleSwitchLedger].forEach((btn, index) => {
        if (!btn) return;
        const isActive = ['expenses', 'trips', 'ledger'][index] === moduleName;
        btn.classList.toggle('active', isActive);
        btn.setAttribute('aria-selected', isActive ? 'true' : 'false');
    });

    // 5. Update Navigation Groups
    if (expensesNavGroup) expensesNavGroup.style.display = isExp ? 'flex' : 'none';
    if (tripsNavGroup) tripsNavGroup.style.display = moduleName === 'trips' ? 'flex' : 'none';
    if (ledgerNavGroup) ledgerNavGroup.style.display = moduleName === 'ledger' ? 'flex' : 'none';

    // 6. Update View Sections
    if (isExp) {
        const isProjectsView = viewProjectsBtn && viewProjectsBtn.classList.contains('active');
        const isExpensesView = viewExpensesBtn && viewExpensesBtn.classList.contains('active');
        const isCategoriesView = viewCategoriesBtn && viewCategoriesBtn.classList.contains('active');
        const isDashboardView = !isProjectsView && !isExpensesView && !isCategoriesView;
        const showProjectToolbar = isDashboardView || isExpensesView;
        if (projectsSection) projectsSection.classList.toggle('active', isProjectsView);
        if (dashboardSection) dashboardSection.classList.toggle('active', isDashboardView);
        if (expensesSection) expensesSection.classList.toggle('active', isExpensesView);
        if (categoriesSection) categoriesSection.classList.toggle('active', isCategoriesView);
        if (tripsSection) tripsSection.classList.remove('active');
        if (ledgerSection) ledgerSection.classList.remove('active');
        if (projectToolbarBar) projectToolbarBar.style.display = showProjectToolbar ? 'flex' : 'none';
        if (projectQuickChipsBar) projectQuickChipsBar.style.display = showProjectToolbar ? 'flex' : 'none';
    } else if (moduleName === 'trips') {
        if (projectsSection) projectsSection.classList.remove('active');
        if (dashboardSection) dashboardSection.classList.remove('active');
        if (expensesSection) expensesSection.classList.remove('active');
        if (categoriesSection) categoriesSection.classList.remove('active');
        if (tripsSection) tripsSection.classList.add('active');
        if (ledgerSection) ledgerSection.classList.remove('active');
        if (projectToolbarBar) projectToolbarBar.style.display = 'none';
        if (projectQuickChipsBar) projectQuickChipsBar.style.display = 'none';

        // Trigger trip manager load
        if (window.tripManager && typeof window.tripManager.onViewActivated === 'function') {
            window.tripManager.onViewActivated();
        }
    } else {
        if (projectsSection) projectsSection.classList.remove('active');
        if (dashboardSection) dashboardSection.classList.remove('active');
        if (expensesSection) expensesSection.classList.remove('active');
        if (categoriesSection) categoriesSection.classList.remove('active');
        if (tripsSection) tripsSection.classList.remove('active');
        if (ledgerSection) ledgerSection.classList.add('active');
        if (projectToolbarBar) projectToolbarBar.style.display = 'none';
        if (projectQuickChipsBar) projectQuickChipsBar.style.display = 'none';
        if (typeof window.activateLedgerView === 'function') window.activateLedgerView();
    }

    // 7. Persist in localStorage (keep default on expenses so initial load never auto-switches to trips)
    if (saveState) {
        try {
            if (moduleName === 'expenses') {
                localStorage.setItem('finance_hub_module', 'expenses');
            } else {
                localStorage.removeItem('finance_hub_module');
            }
        } catch (e) {
        }
    }
}

function switchMainTab(target) {
    if (target === 'trips' || target === 'ledger') {
        switchModule(target);
        return;
    }

    switchModule('expenses', false);
    const isProjects = target === 'projects';
    const isDashboard = target === 'dashboard';
    const isExpenses = target === 'expenses';
    const isCategories = target === 'categories';
    const showProjectToolbar = isDashboard || isExpenses;

    const navPairs = [
        [viewProjectsBtn, isProjects],
        [viewDashboardBtn, isDashboard],
        [viewExpensesBtn, isExpenses],
        [viewCategoriesBtn, isCategories]
    ];
    navPairs.forEach(([btn, active]) => {
        if (!btn) return;
        btn.classList.toggle('active', active);
        btn.setAttribute('aria-selected', active ? 'true' : 'false');
    });

    if (projectsSection) projectsSection.classList.toggle('active', isProjects);
    if (dashboardSection) dashboardSection.classList.toggle('active', isDashboard);
    if (expensesSection) expensesSection.classList.toggle('active', isExpenses);
    if (categoriesSection) categoriesSection.classList.toggle('active', isCategories);
    if (tripsSection) tripsSection.classList.remove('active');
    if (projectToolbarBar) projectToolbarBar.style.display = showProjectToolbar ? 'flex' : 'none';
    if (projectQuickChipsBar) projectQuickChipsBar.style.display = showProjectToolbar ? 'flex' : 'none';
}

if (moduleSwitchExpenses) {
    moduleSwitchExpenses.addEventListener('click', () => switchModule('expenses'));
}
if (moduleSwitchTrips) {
    moduleSwitchTrips.addEventListener('click', () => switchModule('trips'));
}
if (moduleSwitchLedger) {
    moduleSwitchLedger.addEventListener('click', () => switchModule('ledger'));
}

// Keyboard navigation for Module Switcher
[moduleSwitchExpenses, moduleSwitchTrips, moduleSwitchLedger].forEach((btn, index, buttons) => {
    if (!btn) return;
    btn.addEventListener('keydown', e => {
        if (e.key === 'ArrowRight' || e.key === 'ArrowDown' || e.key === 'ArrowLeft' || e.key === 'ArrowUp') {
            e.preventDefault();
            const direction = e.key === 'ArrowRight' || e.key === 'ArrowDown' ? 1 : -1;
            const nextIndex = (index + direction + buttons.length) % buttons.length;
            buttons[nextIndex].focus();
            switchModule(['expenses', 'trips', 'ledger'][nextIndex]);
        }
    });
});

if (viewProjectsBtn) viewProjectsBtn.addEventListener('click', () => switchMainTab('projects'));
if (viewDashboardBtn) viewDashboardBtn.addEventListener('click', () => switchMainTab('dashboard'));
if (viewExpensesBtn) viewExpensesBtn.addEventListener('click', () => switchMainTab('expenses'));
if (viewCategoriesBtn) viewCategoriesBtn.addEventListener('click', () => switchMainTab('categories'));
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
        currentUserProfile = {
            name: data.name || 'Account Owner',
            picture: avatarUrl
        };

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
        } catch (e) {
        }

        // Only switch to trips on startup if explicitly requested via invitation token or hash
        const initialModule = (function () {
            const urlParams = new URLSearchParams(window.location.search);
            if (urlParams.has('trip_invite') || urlParams.has('inviteToken') || window.location.hash === '#trips') {
                return 'trips';
            }
            return 'expenses';
        })();
        switchModule(initialModule, false);
        if (initialModule === 'expenses') {
            switchMainTab('projects');
        }

        Promise.all([loadCategories(), loadProjects()])
            .then(() => loadExpenses())
            .catch(showLoadError);
    }
});
