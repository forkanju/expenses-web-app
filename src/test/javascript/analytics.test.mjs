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
        label: DateRangeUtils.formatShortDayMonth(curr),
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

describe('Date Filter Preset Configuration & DOM Order', () => {
  test('index.html places "this-month" as first preset button with "active" class', () => {
    const htmlPath = path.resolve(process.cwd(), 'src/main/resources/static/index.html');
    const html = fs.readFileSync(htmlPath, 'utf8');

    // Extract quickDatePresets section
    const match = html.match(/<div class="quick-presets" id="quickDatePresets"[^>]*>([\s\S]*?)<\/div>/);
    assert.ok(match, 'quickDatePresets element must exist in index.html');

    const inner = match[1];
    const buttonMatches = [...inner.matchAll(/<button[^>]*data-range="([^"]+)"[^>]*>([^<]+)<\/button>/g)];
    assert.ok(buttonMatches.length >= 4, 'Should have at least 4 preset buttons');

    // First button must be 'this-month' (sobar age / left e)
    const firstButton = buttonMatches[0];
    assert.equal(firstButton[1], 'this-month', 'First preset button must be "this-month"');
    assert.match(firstButton[0], /class="[^"]*\bactive\b[^"]*"/, 'First preset button ("this-month") must have "active" class');

    // Check all preset types and ensure 'this-month' is at index 0
    const ranges = buttonMatches.map(m => m[1]);
    assert.equal(ranges[0], 'this-month');
    assert.ok(ranges.includes('all'), '"all" button must still exist');
  });

  test('app.js configures default preset to "this-month" on startup', () => {
    const appJsPath = path.resolve(process.cwd(), 'src/main/resources/static/app.js');
    const appJs = fs.readFileSync(appJsPath, 'utf8');

    assert.ok(
      appJs.includes("applyDateFilterPreset('this-month')"),
      'app.js must call applyDateFilterPreset("this-month") on initialization'
    );
  });
});

describe('Trip Card Financial Summary Display (Total Cost, Paid Upfront and Share Cost)', () => {
  test('trip.js renders Total Cost, Paid Upfront and Share Cost in renderTripsGrid', () => {
    const tripJsPath = path.resolve(process.cwd(), 'src/main/resources/static/trip.js');
    const tripJs = fs.readFileSync(tripJsPath, 'utf8');

    assert.ok(
      tripJs.includes('trip-card-balances'),
      'trip.js must render .trip-card-balances container in trip cards'
    );
    assert.ok(
      tripJs.includes('Total Cost'),
      'trip.js must render "Total Cost" label'
    );
    assert.ok(
      tripJs.includes('Paid Upfront'),
      'trip.js must render "Paid Upfront" label'
    );
    assert.ok(
      tripJs.includes('Share Cost'),
      'trip.js must render "Share Cost" label'
    );
    assert.ok(
      tripJs.includes('trip.totalCost') || tripJs.includes('totalCostNum'),
      'trip.js must use trip.totalCost'
    );
    assert.ok(
      tripJs.includes('trip.paidUpfront') || tripJs.includes('trip.totalPaid'),
      'trip.js must use trip.paidUpfront or trip.totalPaid'
    );
    assert.ok(
      tripJs.includes('trip.shareCost') || tripJs.includes('trip.totalShare'),
      'trip.js must use trip.shareCost or trip.totalShare'
    );
  });
});
