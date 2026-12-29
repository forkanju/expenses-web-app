import { test, describe } from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';

// Test implementation replicating app.js DateRangeUtils & FinanceAnalytics
const DateRangeUtils = {
  formatLocalDate(d = new Date()) {
    const dateObj = (d instanceof Date) ? d : new Date(d);
    const year = dateObj.getFullYear();
    const month = String(dateObj.getMonth() + 1).padStart(2, '0');
    const day = String(dateObj.getDate()).padStart(2, '0');
    return `${year}-${month}-${day}`;
  },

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

  formatShortDayMonth(date) {
    const d = (date instanceof Date) ? date : this.parseLocalDate(date);
    if (!d) return '';
    return new Intl.DateTimeFormat('en-GB', { day: 'numeric', month: 'short' }).format(d);
  },

  formatFullDate(date) {
    const d = (date instanceof Date) ? date : this.parseLocalDate(date);
    if (!d) return '';
    return new Intl.DateTimeFormat('en-GB', { day: 'numeric', month: 'short', year: 'numeric' }).format(d);
  },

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

  getDaysInclusive(fromStr, toStr) {
    const dFrom = this.parseLocalDate(fromStr);
    const dTo = this.parseLocalDate(toStr);
    if (!dFrom || !dTo || dFrom > dTo) return 0;
    return Math.round((dTo - dFrom) / (1000 * 60 * 60 * 24)) + 1;
  }
};

const FinanceAnalytics = {
  aggregateByDate(expenses, maxDateStr = null) {
    const dateMap = new Map();
    for (const exp of expenses) {
      if (!exp.expenseDate) continue;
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

  generateMonthlySequence(startStr, endStr, expenses, maxDateStr = null) {
    const sequence = [];
    const dStart = DateRangeUtils.parseLocalDate(startStr);
    const dEnd = DateRangeUtils.parseLocalDate(endStr);
    if (!dStart || !dEnd || dStart > dEnd) return sequence;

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

  determineMode(rangeType, fromStr, toStr) {
    if (rangeType === 'this-week' || rangeType === 'this-month' || rangeType === 'last-30') {
      return 'daily';
    }
    if (rangeType === 'this-year') {
      return 'monthly';
    }
    const days = DateRangeUtils.getDaysInclusive(fromStr, toStr);
    return days <= 31 ? 'daily' : 'monthly';
  }
};

describe('DateRangeUtils & Date Filter Requirements', () => {
  test('This Week on Wednesday (Nov 18, 2026): starts Sunday Nov 15, ends Today Nov 18', () => {
    const wednesday = new Date(2026, 10, 18); // Nov 18, 2026 is Wednesday
    assert.equal(wednesday.getDay(), 3);
    const week = DateRangeUtils.getThisWeek(wednesday);
    assert.equal(week.from, '2026-11-15'); // Sunday
    assert.equal(week.to, '2026-11-18'); // Wednesday (Today, never future dates)
    const days = DateRangeUtils.getDaysInclusive(week.from, week.to);
    assert.equal(days, 4); // Sun, Mon, Tue, Wed = 4 days
  });

  test('This Week on Sunday (Nov 15, 2026): shows only Sunday', () => {
    const sunday = new Date(2026, 10, 15);
    assert.equal(sunday.getDay(), 0);
    const week = DateRangeUtils.getThisWeek(sunday);
    assert.equal(week.from, '2026-11-15');
    assert.equal(week.to, '2026-11-15');
    assert.equal(DateRangeUtils.getDaysInclusive(week.from, week.to), 1);
  });

  test('This Month on Nov 18, 2026: starts Nov 1, ends Nov 18 (18 days)', () => {
    const date = new Date(2026, 10, 18);
    const month = DateRangeUtils.getThisMonth(date);
    assert.equal(month.from, '2026-11-01');
    assert.equal(month.to, '2026-11-18');
    assert.equal(DateRangeUtils.getDaysInclusive(month.from, month.to), 18);
  });

  test('Last 30 Days: exactly 30 calendar days inclusive through Today', () => {
    const date = new Date(2026, 10, 18);
    const last30 = DateRangeUtils.getLast30Days(date);
    assert.equal(last30.to, '2026-11-18');
    const days = DateRangeUtils.getDaysInclusive(last30.from, last30.to);
    assert.equal(days, 30);
  });

  test('This Year on Nov 18, 2026: starts Jan 1, ends Nov 18', () => {
    const date = new Date(2026, 10, 18);
    const year = DateRangeUtils.getThisYear(date);
    assert.equal(year.from, '2026-01-01');
    assert.equal(year.to, '2026-11-18');
  });

  test('All Time: finds earliest historical expense date, ignores future dates', () => {
    const today = new Date(2026, 10, 18);
    const expenses = [
      { expenseDate: '2026-03-10', amount: 500 },
      { expenseDate: '2025-12-01', amount: 1200 },
      { expenseDate: '2026-12-25', amount: 800 } // future date
    ];
    const all = DateRangeUtils.getAllTime(expenses, today);
    assert.equal(all.from, '2025-12-01');
    assert.equal(all.to, '2026-11-18');
  });
});

describe('FinanceAnalytics Daily & Monthly Sequences & Transaction Counts', () => {
  test('Daily sequence tracks amount and transaction count, filling zero-spending days', () => {
    const expenses = [
      { expenseDate: '2026-11-01', amount: 800 },
      { expenseDate: '2026-11-01', amount: 1200 }, // Total 2000, 2 transactions
      { expenseDate: '2026-11-03', amount: 350 }   // Total 350, 1 transaction
    ];
    const dateMap = FinanceAnalytics.aggregateByDate(expenses, '2026-11-04');
    const seq = FinanceAnalytics.generateDailySequence('2026-11-01', '2026-11-04', dateMap);
    assert.equal(seq.length, 4);

    // 2026-11-01
    assert.equal(seq[0].date, '2026-11-01');
    assert.equal(seq[0].label, '1');
    assert.equal(seq[0].amount, 2000);
    assert.equal(seq[0].count, 2);

    // 2026-11-02 (empty day)
    assert.equal(seq[1].date, '2026-11-02');
    assert.equal(seq[1].amount, 0);
    assert.equal(seq[1].count, 0);

    // 2026-11-03
    assert.equal(seq[2].date, '2026-11-03');
    assert.equal(seq[2].amount, 350);
    assert.equal(seq[2].count, 1);

    // 2026-11-04 (empty day)
    assert.equal(seq[3].date, '2026-11-04');
    assert.equal(seq[3].amount, 0);
    assert.equal(seq[3].count, 0);
  });

  test('Monthly sequence tracks amount and transaction count', () => {
    const expenses = [
      { expenseDate: '2026-01-10', amount: 1000 },
      { expenseDate: '2026-01-20', amount: 2000 },
      { expenseDate: '2026-11-05', amount: 1500 }
    ];
    const seq = FinanceAnalytics.generateMonthlySequence('2026-01-01', '2026-11-18', expenses, '2026-11-18');
    assert.equal(seq.length, 11); // Jan through Nov
    assert.equal(seq[0].date, '2026-01');
    assert.equal(seq[0].amount, 3000);
    assert.equal(seq[0].count, 2);
    assert.equal(seq[1].date, '2026-02');
    assert.equal(seq[1].amount, 0);
    assert.equal(seq[1].count, 0);
    assert.equal(seq[10].date, '2026-11');
    assert.equal(seq[10].amount, 1500);
    assert.equal(seq[10].count, 1);
  });
});

describe('Spending Timeline Granularity', () => {
  test('timeline uses daily sequences for every date range', () => {
    const appJs = fs.readFileSync(path.resolve(process.cwd(), 'src/main/resources/static/app.js'), 'utf8');
    const start = appJs.indexOf('function renderTimelineChart(');
    const end = appJs.indexOf('\nfunction renderExpenses(', start);
    const timelineRenderer = appJs.slice(start, end);

    assert.ok(timelineRenderer.includes('FinanceAnalytics.generateDailySequence'));
    assert.ok(!timelineRenderer.includes('FinanceAnalytics.generateMonthlySequence'));
    assert.ok(timelineRenderer.includes('Spending Trajectory (Daily Trend)'));
  });
});

describe('Teal Shade Color Assignment & Thresholds', () => {
  function getBarClass(val) {
    if (val === 0) return 'bar-zero';
    if (val >= 1000) return 'bar-dark-teal';
    return 'bar-teal';
  }

  test('Zero spending receives bar-zero', () => {
    assert.equal(getBarClass(0), 'bar-zero');
  });

  test('Spending < ৳1000 receives bar-teal (default teal)', () => {
    assert.equal(getBarClass(50), 'bar-teal');
    assert.equal(getBarClass(500), 'bar-teal');
    assert.equal(getBarClass(999.99), 'bar-teal');
  });

  test('Spending >= ৳1000 receives bar-dark-teal (dark teal)', () => {
    assert.equal(getBarClass(1000), 'bar-dark-teal');
    assert.equal(getBarClass(1000.01), 'bar-dark-teal');
    assert.equal(getBarClass(4500), 'bar-dark-teal');
  });
});

describe('Linear Interpolation & Bounded Zero Baseline Mathematical Invariant', () => {
  test('Every point in linear interpolation is strictly bounded between padTop and yBase (never below zero)', () => {
    const padTop = 16;
    const padBottom = 26;
    const svgH = 145;
    const plotH = svgH - padTop - padBottom;
    const yBase = padTop + plotH; // 119.0

    const testAmounts = [2000, 0, 100, 1400, 0, 0, 50, 3000, 0];
    const maxVal = Math.max(...testAmounts, 1);

    const points = testAmounts.map((amt, idx) => {
      const ratio = Math.min(1, Math.max(0, amt / maxVal));
      const y = yBase - (ratio * plotH);
      const clampedY = Math.min(yBase, Math.max(padTop, y));
      return { amt, y: clampedY };
    });

    for (const p of points) {
      assert.ok(p.y >= padTop, `Point ${p.y} must be >= padTop (${padTop})`);
      assert.ok(p.y <= yBase, `Point ${p.y} must be <= yBase (${yBase})`);
      if (p.amt === 0) {
        assert.equal(p.y, yBase, 'Zero amounts must sit exactly on yBase');
      }
    }

    // Mathematical convexity verification: For any convex combination y(t) = (1-t)y1 + t*y2
    for (let i = 0; i < points.length - 1; i++) {
      const y1 = points[i].y;
      const y2 = points[i + 1].y;
      for (let step = 0; step <= 10; step++) {
        const t = step / 10;
        const interpY = (1 - t) * y1 + t * y2;
        assert.ok(interpY <= yBase + 1e-9, `Interpolated y (${interpY}) must never exceed zero line (${yBase})`);
        assert.ok(interpY >= padTop - 1e-9, `Interpolated y (${interpY}) must never exceed top line (${padTop})`);
      }
    }
  });
});

describe('Project-Wise Expense Manager Configuration & DOM Structure', () => {
  test('index.html uses project-only filtering and defaults to the Projects view', () => {
    const htmlPath = path.resolve(process.cwd(), 'src/main/resources/static/index.html');
    const html = fs.readFileSync(htmlPath, 'utf8');

    assert.ok(!html.includes('id="quickDatePresets"'), 'quickDatePresets month-wise preset bar must be removed');
    assert.ok(html.includes('id="projectToolbarBar"'), 'projectToolbarBar must exist in index.html');
    assert.ok(!html.includes('id="projectMonthFilter"'), 'month filter must not exist in index.html');
    assert.ok(html.includes('id="activeProjectSelect"'), 'activeProjectSelect must exist in index.html');
    assert.ok(html.includes('id="viewProjectsBtn" role="tab" aria-selected="true"'), 'Projects must be selected by default');
    assert.ok(
      html.indexOf('id="viewDashboardBtn"') < html.indexOf('id="viewProjectsBtn"') &&
        html.indexOf('id="viewProjectsBtn"') < html.indexOf('id="viewExpensesBtn"') &&
        html.indexOf('id="viewExpensesBtn"') < html.indexOf('id="viewCategoriesBtn"'),
      'workspace links must be ordered Dashboard, Projects, Expenses, Categories'
    );
    assert.ok(html.includes('id="openNewProjectBtn"'), 'openNewProjectBtn must exist in index.html');
    assert.ok(html.includes('id="projectQuickChipsBar"'), 'projectQuickChipsBar must exist in index.html');
    assert.ok(html.includes('id="expenseProject"'), 'expenseProject select must exist in Add Expense form');
    assert.ok(html.includes('id="editExpenseProject"'), 'editExpenseProject select must exist in Edit Expense dialog');
    assert.ok(html.includes('id="projectsSection"'), 'projectsSection card grid container must exist in index.html');
    assert.ok(html.includes('id="projectsCardsGrid"'), 'projectsCardsGrid must exist in index.html');
    assert.ok(html.includes('id="projectBudgetInput"'), 'projectBudgetInput must exist in projectDialog');
    assert.ok(html.includes('id="projectCategoryDetailsDialog"'), 'projectCategoryDetailsDialog must exist in index.html');
    const appJs = fs.readFileSync(path.resolve(process.cwd(), 'src/main/resources/static/app.js'), 'utf8');
    assert.ok(appJs.includes("switchMainTab('projects')"), 'startup must open the Projects view by default');
    assert.ok(html.includes('id="projectDialog"'), 'projectDialog modal must exist in index.html');
    assert.ok(html.includes('id="manageProjectsDialog"'), 'manageProjectsDialog modal must exist in index.html');
  });

  test('app.js loads projects on startup and does not force month-wise preset filtering', () => {
    const appJsPath = path.resolve(process.cwd(), 'src/main/resources/static/app.js');
    const appJs = fs.readFileSync(appJsPath, 'utf8');

    assert.ok(appJs.includes('loadProjects()'), 'app.js must call loadProjects()');
    assert.ok(appJs.includes('/api/projects'), 'app.js must integrate with /api/projects');
    assert.ok(!appJs.includes("applyDateFilterPreset('this-month')"), 'app.js must not force "this-month" preset on startup');
  });

  test('new projects use the current month without showing the month field', () => {
    const htmlPath = path.resolve(process.cwd(), 'src/main/resources/static/index.html');
    const appJsPath = path.resolve(process.cwd(), 'src/main/resources/static/app.js');
    const html = fs.readFileSync(htmlPath, 'utf8');
    const appJs = fs.readFileSync(appJsPath, 'utf8');

    assert.ok(html.includes('id="projectMonthFieldWrap"'), 'month field must remain available for editing projects');
    assert.ok(
      appJs.includes("projectMonthFieldWrap.style.display = 'none'"),
      'month field must be hidden when creating a project'
    );
    assert.ok(
      appJs.includes('projectMonth: editingId ? projectMonthInput.value : getCurrentMonthKey()'),
      'new projects must always use the current month'
    );
  });

  test('Add Expense total follows its selected project immediately', () => {
    const appJs = fs.readFileSync(path.resolve(process.cwd(), 'src/main/resources/static/app.js'), 'utf8');

    assert.ok(appJs.includes('function updateAddExpenseTotal(projectId = null)'),
      'Add Expense total must be derived from the selected project');
    assert.ok(appJs.includes('allProjects.find(item => String(item.id) === selectedProjectId)') &&
      appJs.includes('Number(project.totalAmount)'),
      'Add Expense total must use the selected project total rather than the last loaded summary');
    assert.ok(appJs.includes("expenseProject.addEventListener('change'") &&
      appJs.includes('updateAddExpenseTotal(targetProjectId || null)'),
      'changing or opening the Add Expense project must refresh its total immediately');
  });

  test('Add Expense date value is left-aligned on mobile', () => {
    const stylesCss = fs.readFileSync(path.resolve(process.cwd(), 'src/main/resources/static/styles.css'), 'utf8');
    assert.ok(
      stylesCss.includes('#addExpenseDialog input[type="date"]::-webkit-date-and-time-value {\n    text-align: left;') &&
        stylesCss.includes('justify-content: flex-start;'),
      'mobile Add Expense date value must align with the other form fields'
    );
  });

  test('Delete Project option is enabled only for closed projects alongside Edit and Reopen', () => {
    const appJs = fs.readFileSync(path.resolve(process.cwd(), 'src/main/resources/static/app.js'), 'utf8');
    assert.ok(
      appJs.includes("${isClosed ? `\n                    <button type=\"button\" class=\"pcard-menu-item pcard-menu-danger\" data-card-action=\"delete-project\""),
      'project card menu must show Delete Project only for closed projects'
    );
    assert.ok(
      appJs.includes("${isClosed ? '' : 'disabled title=\"Close this project before deleting\"'}"),
      'Manage Projects modal must disable Delete for active projects'
    );
  });
});

describe('Trip Card Projects-Style Financial Summary', () => {
  test('trip.js keeps trip financial values in the new card layout', () => {
    const tripJsPath = path.resolve(process.cwd(), 'src/main/resources/static/trip.js');
    const tripJs = fs.readFileSync(tripJsPath, 'utf8');
    const stylesCss = fs.readFileSync(path.resolve(process.cwd(), 'src/main/resources/static/styles.css'), 'utf8');

    assert.ok(
      tripJs.includes('trip-card-box trip-card-spent-box'),
      'trip.js must render a total spent box in trip cards'
    );
    assert.ok(
      tripJs.includes('TOTAL SPENT'),
      'trip.js must render the total spent label'
    );
    assert.ok(
      tripJs.includes('You paid'),
      'trip.js must render the current user paid amount'
    );
    assert.ok(
      tripJs.includes('Your share'),
      'trip.js must render the current user share amount'
    );
    assert.ok(
      tripJs.includes('trip.totalCost') || tripJs.includes('totalCostNum'),
      'trip.js must use trip.totalCost'
    );
    assert.ok(
      stylesCss.includes('.trips-overview-controls {\n    width: 100%;\n    min-width: 0;\n    flex-wrap: nowrap;') &&
        stylesCss.includes('.trips-filter-tabs {\n    flex: 1 1 0;\n    min-width: 0;\n    width: auto;'),
      'mobile trip filters and the New Trip button must stay on the same row'
    );
    assert.ok(
      tripJs.includes('trip.paidUpfront') || tripJs.includes('trip.totalPaid'),
      'trip.js must use trip.paidUpfront or trip.totalPaid'
    );
    assert.ok(
      tripJs.includes('trip.shareCost') || tripJs.includes('trip.totalShare'),
      'trip.js must use trip.shareCost or trip.totalShare'
    );
    assert.ok(
      tripJs.includes('data-action="add-trip-expense"') && tripJs.includes('openTripExpenseFromCard'),
      'trip cards must open the trip expense dialog without navigating to the workspace'
    );
  });
});

describe('Personal Ledger page navigation', () => {
  test('ledger is a full-page tab alongside Expense Tracker and Trip Manager', () => {
    const indexHtml = fs.readFileSync(path.resolve(process.cwd(), 'src/main/resources/static/index.html'), 'utf8');
    const appJs = fs.readFileSync(path.resolve(process.cwd(), 'src/main/resources/static/app.js'), 'utf8');
    const ledgerJs = fs.readFileSync(path.resolve(process.cwd(), 'src/main/resources/static/ledger.js'), 'utf8');
    const stylesCss = fs.readFileSync(path.resolve(process.cwd(), 'src/main/resources/static/styles.css'), 'utf8');

    assert.ok(indexHtml.includes('id="moduleSwitchLedger"'), 'header must include a Personal Ledger tab');
    assert.ok(indexHtml.includes('<section id="ledgerSection" class="view-panel"'), 'ledger must render as a page section');
    assert.ok(!indexHtml.includes('<dialog id="ledgerDialog"'), 'ledger page must not be a dialog');
    assert.ok(indexHtml.includes('id="ledgerNavGroup"'), 'ledger page must have a Workspace sidebar navigation group');
    assert.ok(appJs.includes("ledgerNavGroup.style.display = moduleName === 'ledger' ? 'flex' : 'none'"),
      'Workspace sidebar must remain available when the ledger module is active');
    assert.ok(appJs.includes("switchModule('ledger')"), 'module switcher must navigate to the ledger');
    assert.ok(appJs.includes("setAttribute('data-module', moduleName)"), 'ledger must activate its own theme');
    assert.ok(stylesCss.includes('[data-module="ledger"]') && stylesCss.includes('--module-primary: #C2185B;'),
      'ledger must use the radish pink color theme');
    assert.ok(
      ['expenses', 'trips', 'ledger'].every(moduleName =>
        indexHtml.includes(`module-logo-${moduleName}`)
      ),
      'each module must have its own relevant brand icon'
    );
    assert.ok(
      stylesCss.includes('background: var(--module-primary);') &&
        stylesCss.includes('background: var(--module-accent);'),
      'brand icon and selected Workspace item must use the active module theme'
    );
    assert.ok(
      stylesCss.includes('.topbar-right {\n    display: contents;') &&
        stylesCss.includes('.topbar-right .profile-dropdown-wrapper,\n  .topbar-right .header-login-btn {\n    grid-column: 2;\n    grid-row: 1;'),
      'mobile profile control must sit beside the module title'
    );
    assert.ok(ledgerJs.includes('window.activateLedgerView'), 'ledger data must load when its page is activated');
    assert.ok(
      indexHtml.includes('<dialog class="ledger-entry-dialog" id="ledgerEntryDetailsDialog"') &&
        ledgerJs.includes('ledgerSideDrawer.showModal()'),
      'clicking an entry must open its details in a popup dialog'
    );
    assert.ok(
      !indexHtml.includes('id="drawerActivityTimeline"'),
      'entry details popup must not show the removed Activity Timeline panel'
    );
    assert.ok(
      indexHtml.includes('<line x1="17" y1="7" x2="7" y2="17"/>') &&
        indexHtml.includes('<polyline points="13 17 7 17 7 11"/>') &&
        indexHtml.includes('<line x1="7" y1="17" x2="17" y2="7"/>') &&
        indexHtml.includes('<polyline points="11 7 17 7 17 13"/>'),
      'receivable and payable KPI arrows must point bottom-left and top-right respectively'
    );
    assert.ok(
      ledgerJs.includes('collapse.style.display = isExpanded || isDesktop ? \'none\' : \'block\'') &&
        ledgerJs.includes('if (desktopRow && isDesktop)'),
      'desktop expansion must show only one Activity Timeline while mobile keeps its card accordion'
    );
    assert.ok(
      indexHtml.includes('class="ledger-filter-pill active" data-filter="PENDING"') &&
        ledgerJs.includes("let activeFilter = 'PENDING';"),
      'ledger must default to Pending filter'
    );
    assert.ok(
      ledgerJs.includes("if (activeFilter === 'RECEIVABLE' && (entry.type !== 'RECEIVABLE' || (entry.status !== 'PENDING' && entry.status !== 'PARTIALLY_SETTLED'))) return false;") &&
        ledgerJs.includes("if (activeFilter === 'PAYABLE' && (entry.type !== 'PAYABLE' || (entry.status !== 'PENDING' && entry.status !== 'PARTIALLY_SETTLED'))) return false;"),
      'Receivable and Payable filters must show only pending (including partially settled) entries'
    );
    assert.ok(
      ledgerJs.includes("if (activeFilter === 'PENDING' && entry.status !== 'PENDING' && entry.status !== 'PARTIALLY_SETTLED') return false;") &&
        ledgerJs.includes("if (activeFilter === 'SETTLED' && entry.status !== 'SETTLED') return false;"),
      'Pending filter must include partially settled entries while Settled only includes fully settled entries'
    );
    assert.ok(
      ledgerJs.includes('<strong class="${amountClass}">${amountSign}${formatCurrency(remainingAmt)}</strong>') &&
        ledgerJs.includes('<span class="initial-amount-text">Initial: ${formatCurrency(originalAmt)}</span>'),
      'partially settled ledger entries must display remaining due as the main amount with initial amount smaller below'
    );
  });
});
