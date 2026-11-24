/**
 * Personal Ledger Module (হিসাব খাতা / ধার-দেনা ট্র্যাকার)
 * Minimal, short & precise UI for tracking receivables & payables:
 * - Who owes me how much (Receivable / Lent / Amar theke nise)
 * - How much I owe someone (Payable / Borrowed / Ami niyechi)
 * - Date-wise transaction history
 * - Partial settlement entries (আংশিক বা কিস্তিতে পরিশোধ / আদায়)
 * - Complete payment settlement history & timeline
 * - Person-wise balance summaries
 */
(function () {
  'use strict';

  // State
  let allEntries = [];
  let summaryData = null;
  let activeFilter = 'ALL'; // 'ALL', 'RECEIVABLE', 'PAYABLE', 'PENDING', 'PARTIALLY_SETTLED', 'SETTLED'
  let searchQuery = '';
  let editingEntryId = null;
  let currentPaymentEntry = null;

  // DOM Elements - Main Ledger Dialog
  const openLedgerBtn = document.querySelector('#openLedgerBtn');
  const ledgerPendingPill = document.querySelector('#ledgerPendingPill');
  const ledgerDialog = document.querySelector('#ledgerDialog');
  const closeLedgerDialogBtn = document.querySelector('#closeLedgerDialogBtn');
  const closeLedgerDialogBottomBtn = document.querySelector('#closeLedgerDialogBottomBtn');

  // KPI elements
  const ledgerTotalReceivable = document.querySelector('#ledgerTotalReceivable');
  const ledgerReceivableCount = document.querySelector('#ledgerReceivableCount');
  const ledgerTotalPayable = document.querySelector('#ledgerTotalPayable');
  const ledgerPayableCount = document.querySelector('#ledgerPayableCount');
  const ledgerNetBalance = document.querySelector('#ledgerNetBalance');
  const ledgerNetStatus = document.querySelector('#ledgerNetStatus');

  // Toolbar & Search
  const ledgerSearchInput = document.querySelector('#ledgerSearchInput');
  const ledgerClearSearchBtn = document.querySelector('#ledgerClearSearchBtn');
  const toggleLedgerFormBtn = document.querySelector('#toggleLedgerFormBtn');
  const ledgerFilterPills = document.querySelectorAll('.ledger-filter-pill');

  // Form Elements
  const ledgerFormContainer = document.querySelector('#ledgerFormContainer');
  const ledgerFormHeader = document.querySelector('.ledger-form-header');
  const ledgerFormBadge = document.querySelector('#ledgerFormBadge');
  const ledgerFormTitle = document.querySelector('#ledgerFormTitle');
  const cancelLedgerFormTopBtn = document.querySelector('#cancelLedgerFormTopBtn');
  const cancelLedgerFormBtn = document.querySelector('#cancelLedgerFormBtn');
  const ledgerForm = document.querySelector('#ledgerForm');
  const ledgerEntryId = document.querySelector('#ledgerEntryId');
  const ledgerPersonName = document.querySelector('#ledgerPersonName');
  const ledgerAmount = document.querySelector('#ledgerAmount');
  const ledgerEntryDate = document.querySelector('#ledgerEntryDate');
  const ledgerDueDate = document.querySelector('#ledgerDueDate');
  const ledgerNote = document.querySelector('#ledgerNote');
  const ledgerMarkSettledImmediate = document.querySelector('#ledgerMarkSettledImmediate');
  const ledgerFormMessage = document.querySelector('#ledgerFormMessage');
  const ledgerPersonDatalist = document.querySelector('#ledgerPersonDatalist');

  // View Panels
  const ledgerEntriesPanel = document.querySelector('#ledgerEntriesPanel');
  const ledgerEntriesContainer = document.querySelector('#ledgerEntriesContainer');
  const ledgerFooterStats = document.querySelector('#ledgerFooterStats');

  // Drawer Elements (Side details & actions panel)
  const ledgerSideDrawer = document.querySelector('#ledgerSideDrawer');
  const closeLedgerDrawerBtn = document.querySelector('#closeLedgerDrawerBtn');
  const ledgerDrawerBackdrop = document.querySelector('#ledgerDrawerBackdrop');
  const drawerPersonAvatar = document.querySelector('#drawerPersonAvatar');
  const drawerPersonName = document.querySelector('#drawerPersonName');
  const drawerTypeBadge = document.querySelector('#drawerTypeBadge');
  const drawerStatusBadge = document.querySelector('#drawerStatusBadge');
  const drawerTotalAmount = document.querySelector('#drawerTotalAmount');
  const drawerDueAmount = document.querySelector('#drawerDueAmount');
  const drawerSettledAmount = document.querySelector('#drawerSettledAmount');
  const drawerProgressBar = document.querySelector('#drawerProgressBar');
  const drawerEntryDate = document.querySelector('#drawerEntryDate');
  const drawerDueDate = document.querySelector('#drawerDueDate');
  const drawerNoteBox = document.querySelector('#drawerNoteBox');
  const drawerActivityTimeline = document.querySelector('#drawerActivityTimeline');
  const drawerPaymentBtn = document.querySelector('#drawerPaymentBtn');
  const drawerPaymentTitle = document.querySelector('#drawerPaymentTitle');
  const drawerPaymentSubtitle = document.querySelector('#drawerPaymentSubtitle');
  const drawerSettleToggleBtn = document.querySelector('#drawerSettleToggleBtn');
  const drawerSettleIcon = document.querySelector('#drawerSettleIcon');
  const drawerSettleTitle = document.querySelector('#drawerSettleTitle');
  const drawerSettleSubtitle = document.querySelector('#drawerSettleSubtitle');
  const drawerEditBtn = document.querySelector('#drawerEditBtn');
  const drawerDeleteBtn = document.querySelector('#drawerDeleteBtn');

  let activeDrawerEntry = null;

  // Payment Settlement Dialog Elements
  const ledgerPaymentDialog = document.querySelector('#ledgerPaymentDialog');
  const closePaymentDialogBtn = document.querySelector('#closePaymentDialogBtn');
  const closePaymentDialogBottomBtn = document.querySelector('#closePaymentDialogBottomBtn');
  const contextPersonName = document.querySelector('#contextPersonName');
  const contextTypeLabel = document.querySelector('#contextTypeLabel');
  const contextTypeBadge = document.querySelector('#contextTypeBadge');
  const contextTotalAmount = document.querySelector('#contextTotalAmount');
  const contextSettledAmount = document.querySelector('#contextSettledAmount');
  const contextRemainingAmount = document.querySelector('#contextRemainingAmount');
  const contextProgressFill = document.querySelector('#contextProgressFill');
  const contextProgressText = document.querySelector('#contextProgressText');

  const recordPaymentSection = document.querySelector('#recordPaymentSection');
  const recordPaymentForm = document.querySelector('#recordPaymentForm');
  const paymentLedgerEntryId = document.querySelector('#paymentLedgerEntryId');
  const paymentAmount = document.querySelector('#paymentAmount');
  const paymentDate = document.querySelector('#paymentDate');
  const paymentNote = document.querySelector('#paymentNote');
  const paymentFormMessage = document.querySelector('#paymentFormMessage');
  const tabPaymentSettlement = document.querySelector('#tabPaymentSettlement');
  const tabPaymentAddAmount = document.querySelector('#tabPaymentAddAmount');
  const paymentActionType = document.querySelector('#paymentActionType');
  const paymentAmountLabel = document.querySelector('#paymentAmountLabel');
  const savePaymentBtnText = document.querySelector('#savePaymentBtnText');
  const quickAmountChips = document.querySelector('#quickAmountChips');
  const quickAddChips = document.querySelector('#quickAddChips');
  const chipFullDueText = document.querySelector('#chipFullDueText');
  const chipHalfDueText = document.querySelector('#chipHalfDueText');
  const chipQuarterDueText = document.querySelector('#chipQuarterDueText');
  const fullySettledBox = document.querySelector('#fullySettledBox');
  const historyCount = document.querySelector('#historyCount');
  const paymentHistoryList = document.querySelector('#paymentHistoryList');

  // Safe fetch helper fallback if window.apiFetch is not present yet
  async function safeApiFetch(url, options = {}) {
    if (typeof window.apiFetch === 'function') {
      return await window.apiFetch(url, options);
    }
    const method = (options.method || 'GET').toUpperCase();
    const headers = Object.assign({ 'Content-Type': 'application/json' }, options.headers || {});
    if (['POST', 'PUT', 'DELETE', 'PATCH'].includes(method)) {
      const match = document.cookie.match(/(?:^|;\s*)XSRF-TOKEN=([^;]+)/);
      if (match) headers['X-XSRF-TOKEN'] = decodeURIComponent(match[1]);
    }
    return await fetch(url, Object.assign({}, options, { headers }));
  }

  function formatCurrency(amount) {
    const num = Number(amount) || 0;
    return `৳${num.toLocaleString('en-US', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`;
  }

  function formatDate(dateStr) {
    if (!dateStr) return '—';
    const parts = dateStr.split('-');
    if (parts.length === 3) {
      const d = new Date(Number(parts[0]), Number(parts[1]) - 1, Number(parts[2]));
      return d.toLocaleDateString('en-GB', { day: 'numeric', month: 'short', year: 'numeric' });
    }
    return dateStr;
  }

  function getTodayString() {
    const now = new Date();
    const year = now.getFullYear();
    const month = String(now.getMonth() + 1).padStart(2, '0');
    const day = String(now.getDate()).padStart(2, '0');
    return `${year}-${month}-${day}`;
  }

  function escapeHtml(text) {
    if (!text) return '';
    return text.toString()
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#039;');
  }

  function getInitials(name) {
    if (!name) return '?';
    const parts = name.trim().split(/\s+/);
    if (parts.length === 1) return parts[0].slice(0, 2).toUpperCase();
    return (parts[0][0] + parts[parts.length - 1][0]).toUpperCase();
  }

  // Generate deterministic background color for avatar based on name
  function getAvatarColor(name) {
    const colors = [
      { bg: '#e0f2fe', text: '#0369a1' },
      { bg: '#dcfce7', text: '#15803d' },
      { bg: '#fef3c7', text: '#b45309' },
      { bg: '#f3e8ff', text: '#7e22ce' },
      { bg: '#ffe4e6', text: '#be123c' },
      { bg: '#ccfbf1', text: '#0f766e' },
      { bg: '#ffedd5', text: '#c2410c' }
    ];
    let hash = 0;
    for (let i = 0; i < (name || '').length; i++) {
      hash = name.charCodeAt(i) + ((hash << 5) - hash);
    }
    const idx = Math.abs(hash) % colors.length;
    return colors[idx];
  }

  // Load All Ledger Data
  async function loadLedgerData() {
    try {
      const [entriesRes, summaryRes] = await Promise.all([
        safeApiFetch('/api/ledger'),
        safeApiFetch('/api/ledger/summary')
      ]);

      if (entriesRes.ok) {
        allEntries = await entriesRes.json();
      }
      if (summaryRes.ok) {
        summaryData = await summaryRes.json();
      }

      // If payment modal is open, refresh current entry
      if (currentPaymentEntry && ledgerPaymentDialog && ledgerPaymentDialog.open) {
        const freshEntry = allEntries.find(e => e.id === currentPaymentEntry.id);
        if (freshEntry) {
          openPaymentDialog(freshEntry);
        }
      }

      // If drawer is open, refresh active drawer entry
      if (activeDrawerEntry && ledgerSideDrawer && ledgerSideDrawer.classList.contains('open')) {
        const freshDrawerEntry = allEntries.find(e => e.id === activeDrawerEntry.id);
        if (freshDrawerEntry) {
          openDrawer(freshDrawerEntry);
        } else {
          closeDrawer();
        }
      }

      updateSummaryUI();
      updatePersonDatalist();
      renderViews();
    } catch (err) {
      console.error('Error loading ledger data:', err);
    }
  }

  // Update Summary KPI Cards & Button Badge
  function updateSummaryUI() {
    if (!summaryData) return;

    const receivable = Number(summaryData.totalReceivable) || 0;
    const payable = Number(summaryData.totalPayable) || 0;
    const net = Number(summaryData.netBalance) || 0;
    const pendingCount = (Number(summaryData.pendingCount) || 0) + (Number(summaryData.partiallySettledCount) || 0);

    if (ledgerTotalReceivable) ledgerTotalReceivable.textContent = formatCurrency(receivable);
    if (ledgerTotalPayable) ledgerTotalPayable.textContent = formatCurrency(payable);
    if (ledgerNetBalance) ledgerNetBalance.textContent = formatCurrency(Math.abs(net));

    // Update pending badge on "Show Ledger" trigger button
    if (ledgerPendingPill) {
      if (pendingCount > 0) {
        ledgerPendingPill.textContent = pendingCount;
        ledgerPendingPill.style.display = 'inline-flex';
      } else {
        ledgerPendingPill.style.display = 'none';
      }
    }

    // Count captions
    let pendingReceivableCount = 0;
    let pendingPayableCount = 0;
    allEntries.forEach(e => {
      if (e.status !== 'SETTLED' && Number(e.remainingAmount) > 0) {
        if (e.type === 'RECEIVABLE') pendingReceivableCount++;
        else if (e.type === 'PAYABLE') pendingPayableCount++;
      }
    });

    if (ledgerReceivableCount) {
      ledgerReceivableCount.textContent = `${pendingReceivableCount} due ${pendingReceivableCount === 1 ? 'entry' : 'entries'}`;
    }
    if (ledgerPayableCount) {
      ledgerPayableCount.textContent = `${pendingPayableCount} due ${pendingPayableCount === 1 ? 'entry' : 'entries'}`;
    }

    if (ledgerNetStatus) {
      if (net > 0) {
        ledgerNetStatus.textContent = 'Net Receivable';
        ledgerNetStatus.className = 'kpi-caption text-success';
      } else if (net < 0) {
        ledgerNetStatus.textContent = 'Net Payable';
        ledgerNetStatus.className = 'kpi-caption text-danger';
      } else {
        ledgerNetStatus.textContent = 'All accounts settled';
        ledgerNetStatus.className = 'kpi-caption text-muted';
      }
    }
  }

  // Populate <datalist> for person autocomplete
  function updatePersonDatalist() {
    if (!ledgerPersonDatalist) return;
    const uniquePersons = new Set();
    allEntries.forEach(e => {
      if (e.personName) uniquePersons.add(e.personName.trim());
    });
    ledgerPersonDatalist.innerHTML = Array.from(uniquePersons)
      .sort((a, b) => a.localeCompare(b))
      .map(name => `<option value="${escapeHtml(name)}">`)
      .join('');
  }

  // Render current views based on active tab and filters
  function renderViews() {
    renderEntries();
  }

  // Filter entries
  function getFilteredEntries() {
    return allEntries.filter(entry => {
      // Filter by type or status
      if (activeFilter === 'RECEIVABLE' && entry.type !== 'RECEIVABLE') return false;
      if (activeFilter === 'PAYABLE' && entry.type !== 'PAYABLE') return false;
      if (activeFilter === 'PENDING' && entry.status !== 'PENDING') return false;
      if (activeFilter === 'PARTIALLY_SETTLED' && entry.status !== 'PARTIALLY_SETTLED') return false;
      if (activeFilter === 'SETTLED' && entry.status !== 'SETTLED') return false;

      // Filter by search query
      if (searchQuery) {
        const query = searchQuery.toLowerCase();
        const matchesPerson = entry.personName && entry.personName.toLowerCase().includes(query);
        const matchesNote = entry.note && entry.note.toLowerCase().includes(query);
        const matchesDate = entry.entryDate && entry.entryDate.includes(query);
        if (!matchesPerson && !matchesNote && !matchesDate) return false;
      }

      return true;
    });
  }

  // Render Date-wise Entries List
  function renderEntries() {
    if (!ledgerEntriesContainer) return;

    const filtered = getFilteredEntries();

    if (ledgerFooterStats) {
      ledgerFooterStats.textContent = `${filtered.length} of ${allEntries.length} entries shown`;
    }

    if (filtered.length === 0) {
      const hasFilter = searchQuery || activeFilter !== 'ALL';
      ledgerEntriesContainer.innerHTML = `
        <div class="ledger-empty-state">
          <div class="empty-icon-circle">
            <svg width="32" height="32" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
              <path d="M4 19.5v-15A2.5 2.5 0 0 1 6.5 2H20v20H6.5a2.5 2.5 0 0 1-2.5-2.5Z"/>
              <line x1="9" y1="9" x2="15" y2="9"/>
              <line x1="9" y1="13" x2="13" y2="13"/>
            </svg>
          </div>
          <h4>No Ledger Records Found</h4>
          <p>${hasFilter
            ? 'No entries match your current filter or search criteria.'
            : 'Track money you lent (kar kache paben) or borrowed (kake deben). Click "+ Add Entry" to record your first transaction.'}</p>
          ${hasFilter
            ? `<button type="button" class="preset-btn" id="ledgerResetFiltersBtn">Reset Filters</button>`
            : `<button type="button" class="submit-button" id="ledgerEmptyAddBtn" style="display:inline-flex; width:auto; padding:7px 18px; margin-top:8px;">+ Add New Entry</button>`}
        </div>
      `;

      const resetBtn = ledgerEntriesContainer.querySelector('#ledgerResetFiltersBtn');
      if (resetBtn) {
        resetBtn.addEventListener('click', () => {
          activeFilter = 'ALL';
          searchQuery = '';
          if (ledgerSearchInput) ledgerSearchInput.value = '';
          if (ledgerClearSearchBtn) ledgerClearSearchBtn.style.display = 'none';
          updateFilterPillsUI();
          renderViews();
        });
      }

      const emptyAddBtn = ledgerEntriesContainer.querySelector('#ledgerEmptyAddBtn');
      if (emptyAddBtn) {
        emptyAddBtn.addEventListener('click', () => openForm());
      }
      return;
    }

    let html = '<div class="ledger-table-wrap"><table class="ledger-table"><thead><tr>' +
      '<th>Date</th>' +
      '<th>Person</th>' +
      '<th>Type</th>' +
      '<th>Amount &amp; Balance</th>' +
      '<th>Status</th>' +
      '<th class="text-right">Actions</th>' +
      '</tr></thead><tbody>';

    filtered.forEach(entry => {
      const isReceivable = entry.type === 'RECEIVABLE';
      const isSettled = entry.status === 'SETTLED';
      const isPartial = entry.status === 'PARTIALLY_SETTLED';
      const avatar = getAvatarColor(entry.personName);

      const typeBadge = isReceivable
        ? `<span class="ledger-badge badge-receivable">🟢 Receivable</span>`
        : `<span class="ledger-badge badge-payable">🔴 Payable</span>`;

      const amountSign = isReceivable ? '+' : '−';
      const amountClass = isReceivable ? 'amount-receivable' : 'amount-payable';

      // Status pill
      let statusBadge = '';
      if (isSettled) {
        statusBadge = `<span class="status-badge settled" title="Fully settled">✓ Settled</span>`;
      } else if (isPartial) {
        statusBadge = `<span class="status-badge partial" title="Partially paid">🔄 Partial</span>`;
      } else {
        statusBadge = `<span class="status-badge pending" title="Unsettled">⏳ Pending</span>`;
      }

      // Amounts & Progress
      const originalAmt = Number(entry.amount) || 0;
      const settledAmt = Number(entry.settledAmount) || 0;
      const remainingAmt = Number(entry.remainingAmount) || 0;
      const percent = originalAmt > 0 ? Math.min(100, Math.round((settledAmt / originalAmt) * 100)) : 0;

      let balanceBlock = `
        <div class="cell-amount-block">
          <strong class="${amountClass}">${amountSign}${formatCurrency(originalAmt)}</strong>
      `;

      if (isPartial) {
        balanceBlock += `
          <span class="remaining-due-text">Due: <strong>${formatCurrency(remainingAmt)}</strong></span>
          <span class="settled-paid-text">Paid: ${formatCurrency(settledAmt)} (${percent}%)</span>
          <div class="mini-progress-track" title="${percent}% settled">
            <div class="mini-progress-bar" style="width: ${percent}%;"></div>
          </div>
        `;
      } else if (isSettled) {
        balanceBlock += `
          <span class="settled-paid-text">✓ Fully Paid (${formatCurrency(settledAmt)})</span>
        `;
      }
      balanceBlock += `</div>`;

      const noteIndicator = entry.note ? `<span class="note-has-dot" title="Has note: ${escapeHtml(entry.note)}">📝</span>` : '';
      const hasActivity = entry.payments && entry.payments.length > 0;
      const totalSteps = (entry.payments ? entry.payments.length : 0) + 1;

      const activityToggleHtml = hasActivity ? `
        <div class="entry-activity-wrap">
          <button type="button" class="btn-toggle-activity" data-id="${entry.id}" title="Toggle activity steps timeline">
            <svg class="activity-pulse-icon" width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round">
              <polyline points="22 12 18 12 15 21 9 3 6 12 2 12"/>
            </svg>
            <span>Activity Timeline (${totalSteps} steps)</span>
            <span class="activity-chevron">▾</span>
          </button>
          <div class="entry-activity-collapse" id="activityCollapse_${entry.id}" style="display: none;">
            ${renderActivityTimelineHtml(entry, true)}
          </div>
        </div>
      ` : '';

      html += `
        <tr class="ledger-row ${isSettled ? 'row-settled' : ''}" data-entry-id="${entry.id}">
          <td class="col-date">
            <span class="date-main">${formatDate(entry.entryDate)}</span>
          </td>
          <td class="col-person">
            <div class="person-cell">
              <span class="person-mini-avatar" style="background:${avatar.bg}; color:${avatar.text};">
                ${getInitials(entry.personName)}
              </span>
              <div class="person-meta-wrap">
                <strong class="person-name-text">${escapeHtml(entry.personName)}</strong>
                <span class="person-mobile-date">${formatDate(entry.entryDate)}</span>
              </div>
              ${noteIndicator}
            </div>
          </td>
          <td class="col-type">${typeBadge}</td>
          <td class="col-amount">
            ${balanceBlock}
          </td>
          <td class="col-status">
            ${statusBadge}
          </td>
          <td class="col-actions text-right">
            <button type="button" class="btn-open-row-drawer" data-id="${entry.id}" title="View details, note, due date & actions (⋮)">
              <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round">
                <circle cx="12" cy="12" r="1.5"/>
                <circle cx="12" cy="5" r="1.5"/>
                <circle cx="12" cy="19" r="1.5"/>
              </svg>
            </button>
          </td>
          ${hasActivity ? `<td class="col-activity-cell" style="display: contents;">${activityToggleHtml}</td>` : ''}
        </tr>
        ${hasActivity ? `
        <tr class="activity-row-desktop" id="activityRowDesktop_${entry.id}" style="display: none;">
          <td colspan="6">
            <div class="desktop-timeline-inner" style="padding: 10px 16px;">
              <div style="font-size: 0.82rem; font-weight: 750; margin-bottom: 8px; color: var(--text);">
                ∿ Activity Timeline for ${escapeHtml(entry.personName)} (${totalSteps} steps):
              </div>
              ${renderActivityTimelineHtml(entry, false)}
            </div>
          </td>
        </tr>` : ''}
      `;
    });

    html += '</tbody></table></div>';
    ledgerEntriesContainer.innerHTML = html;

    // Attach event listeners to row action buttons & drawer
    attachRowActionListeners();
  }

  // Attach action button events
  function attachRowActionListeners() {
    // Activity toggle button
    ledgerEntriesContainer.querySelectorAll('.btn-toggle-activity').forEach(btn => {
      btn.addEventListener('click', (e) => {
        e.stopPropagation();
        const id = btn.dataset.id;
        const collapse = ledgerEntriesContainer.querySelector(`#activityCollapse_${id}`);
        const desktopRow = ledgerEntriesContainer.querySelector(`#activityRowDesktop_${id}`);
        const isExpanded = btn.classList.contains('expanded');

        btn.classList.toggle('expanded', !isExpanded);
        if (collapse) collapse.style.display = isExpanded ? 'none' : 'block';
        if (desktopRow && window.innerWidth > 640) {
          desktopRow.style.display = isExpanded ? 'none' : 'table-row';
        }
      });
    });

    // 3-dots button click opens drawer
    ledgerEntriesContainer.querySelectorAll('.btn-open-row-drawer').forEach(btn => {
      btn.addEventListener('click', (e) => {
        e.stopPropagation();
        const id = Number(btn.dataset.id);
        const entry = allEntries.find(it => it.id === id);
        if (entry) {
          openDrawer(entry);
        }
      });
    });

    // Row click opens drawer
    ledgerEntriesContainer.querySelectorAll('.ledger-row').forEach(row => {
      row.addEventListener('click', (e) => {
        const id = Number(row.dataset.entryId);
        const entry = allEntries.find(it => it.id === id);
        if (entry) {
          openDrawer(entry);
        }
      });
    });

    // Attach delete listeners on timeline steps in cards/desktop rows
    attachTimelineDeleteListeners(ledgerEntriesContainer);
  }

  // ====================================================
  // LEDGER DETAILS & ACTIONS SIDE DRAWER (SIDEBAR)
  // ====================================================

  function openDrawer(entry) {
    if (!ledgerSideDrawer || !entry) return;
    activeDrawerEntry = entry;

    const isReceivable = entry.type === 'RECEIVABLE';
    const isSettled = entry.status === 'SETTLED';
    const isPartial = entry.status === 'PARTIALLY_SETTLED';
    const avatar = getAvatarColor(entry.personName);

    const originalAmt = Number(entry.amount) || 0;
    const settledAmt = Number(entry.settledAmount) || 0;
    const remainingAmt = Number(entry.remainingAmount) || 0;
    const percent = originalAmt > 0 ? Math.min(100, Math.round((settledAmt / originalAmt) * 100)) : 0;

    if (drawerPersonAvatar) {
      drawerPersonAvatar.textContent = getInitials(entry.personName);
      drawerPersonAvatar.style.background = avatar.bg;
      drawerPersonAvatar.style.color = avatar.text;
    }
    if (drawerPersonName) drawerPersonName.textContent = entry.personName;

    if (drawerTypeBadge) {
      drawerTypeBadge.textContent = isReceivable ? 'Receivable' : 'Payable';
      drawerTypeBadge.className = `ledger-badge ${isReceivable ? 'badge-receivable' : 'badge-payable'}`;
    }

    if (drawerStatusBadge) {
      if (isSettled) {
        drawerStatusBadge.textContent = '✓ Settled';
        drawerStatusBadge.className = 'status-badge settled';
      } else if (isPartial) {
        drawerStatusBadge.textContent = '🔄 Partial';
        drawerStatusBadge.className = 'status-badge partial';
      } else {
        drawerStatusBadge.textContent = '⏳ Pending';
        drawerStatusBadge.className = 'status-badge pending';
      }
    }

    if (drawerTotalAmount) drawerTotalAmount.textContent = formatCurrency(originalAmt);
    if (drawerDueAmount) drawerDueAmount.textContent = formatCurrency(remainingAmt);
    if (drawerSettledAmount) drawerSettledAmount.textContent = formatCurrency(settledAmt);
    if (drawerProgressBar) drawerProgressBar.style.width = `${percent}%`;

    if (drawerEntryDate) drawerEntryDate.textContent = formatDate(entry.entryDate);
    if (drawerDueDate) {
      if (entry.dueDate) {
        const today = getTodayString();
        const isOverdue = entry.dueDate < today && !isSettled;
        drawerDueDate.innerHTML = isOverdue
          ? `<span class="text-danger font-bold">${formatDate(entry.dueDate)} (Overdue)</span>`
          : formatDate(entry.dueDate);
      } else {
        drawerDueDate.textContent = 'None';
      }
    }

    if (drawerNoteBox) {
      drawerNoteBox.textContent = entry.note ? entry.note : 'No note added for this transaction.';
    }

    if (drawerActivityTimeline) {
      drawerActivityTimeline.innerHTML = renderActivityTimelineHtml(entry, false);
      attachTimelineDeleteListeners(drawerActivityTimeline, entry);
    }

    // Button titles & states
    if (drawerPaymentTitle) {
      drawerPaymentTitle.textContent = isSettled ? 'View Payment History' : 'Record Settlement / Payment';
    }
    if (drawerPaymentSubtitle) {
      drawerPaymentSubtitle.textContent = isSettled ? 'View settled payment history records' : 'Add partial payment or settle remaining balance';
    }

    if (drawerSettleIcon) drawerSettleIcon.textContent = isSettled ? '↩' : '✓';
    if (drawerSettleTitle) drawerSettleTitle.textContent = isSettled ? 'Reopen Transaction' : 'Mark as Settled';
    if (drawerSettleSubtitle) {
      drawerSettleSubtitle.textContent = isSettled ? 'Restore entry back to pending' : 'One-click full settlement';
    }

    ledgerSideDrawer.classList.add('open');
    ledgerSideDrawer.setAttribute('aria-hidden', 'false');
    if (ledgerDrawerBackdrop) {
      ledgerDrawerBackdrop.classList.add('open');
      ledgerDrawerBackdrop.style.display = 'block';
    }
  }

  function closeDrawer() {
    if (ledgerSideDrawer) {
      ledgerSideDrawer.classList.remove('open');
      ledgerSideDrawer.setAttribute('aria-hidden', 'true');
    }
    if (ledgerDrawerBackdrop) {
      ledgerDrawerBackdrop.classList.remove('open');
      setTimeout(() => {
        if (!ledgerSideDrawer.classList.contains('open') && ledgerDrawerBackdrop) {
          ledgerDrawerBackdrop.style.display = 'none';
        }
      }, 200);
    }
    activeDrawerEntry = null;
  }

  function updateFilterPillsUI() {
    ledgerFilterPills.forEach(pill => {
      pill.classList.toggle('active', pill.dataset.filter === activeFilter);
    });
  }

  // Form Management (Create / Edit)
  function openForm(entry = null) {
    if (!ledgerFormContainer) return;
    editingEntryId = entry ? entry.id : null;

    if (entry) {
      if (ledgerFormTitle) ledgerFormTitle.textContent = 'Edit Ledger Transaction';
      if (ledgerFormBadge) ledgerFormBadge.textContent = '✏️ Edit Entry';
      if (toggleLedgerFormBtn) {
        toggleLedgerFormBtn.classList.remove('active');
        const span = toggleLedgerFormBtn.querySelector('span');
        if (span) span.textContent = 'Add Entry';
      }
      if (ledgerEntryId) ledgerEntryId.value = entry.id;
      if (ledgerPersonName) ledgerPersonName.value = entry.personName || '';
      if (ledgerAmount) ledgerAmount.value = entry.amount || '';
      if (ledgerEntryDate) ledgerEntryDate.value = entry.entryDate || '';
      if (ledgerDueDate) ledgerDueDate.value = entry.dueDate || '';
      if (ledgerNote) ledgerNote.value = entry.note || '';

      const typeRadio = document.querySelector(`input[name="ledgerType"][value="${entry.type}"]`);
      if (typeRadio) typeRadio.checked = true;

      if (ledgerMarkSettledImmediate) {
        ledgerMarkSettledImmediate.checked = entry.status === 'SETTLED';
      }
    } else {
      if (ledgerFormTitle) ledgerFormTitle.textContent = 'Add New Entry';
      if (ledgerFormBadge) ledgerFormBadge.textContent = '➕ Add Entry';
      if (toggleLedgerFormBtn) {
        toggleLedgerFormBtn.classList.add('active');
        const span = toggleLedgerFormBtn.querySelector('span');
        if (span) span.textContent = 'Cancel';
      }
      if (ledgerForm) ledgerForm.reset();
      if (ledgerEntryId) ledgerEntryId.value = '';
      if (ledgerEntryDate) ledgerEntryDate.value = getTodayString();
      if (ledgerDueDate) ledgerDueDate.value = '';

      // Default type to RECEIVABLE
      const typeRadio = document.querySelector('input[name="ledgerType"][value="RECEIVABLE"]');
      if (typeRadio) typeRadio.checked = true;
    }

    if (ledgerFormMessage) {
      ledgerFormMessage.textContent = '';
      ledgerFormMessage.className = 'message';
    }

    ledgerFormContainer.style.display = 'block';
    if (window.innerWidth <= 640 && toggleLedgerFormBtn) {
      toggleLedgerFormBtn.scrollIntoView({ behavior: 'smooth', block: 'start' });
    } else {
      ledgerFormContainer.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
    }
    if (ledgerPersonName) {
      setTimeout(() => ledgerPersonName.focus(), 150);
    }
  }

  function closeForm() {
    if (ledgerFormContainer) ledgerFormContainer.style.display = 'none';
    if (ledgerForm) ledgerForm.reset();
    editingEntryId = null;
    if (ledgerFormMessage) ledgerFormMessage.textContent = '';
    if (toggleLedgerFormBtn) {
      toggleLedgerFormBtn.classList.remove('active');
      const span = toggleLedgerFormBtn.querySelector('span');
      if (span) span.textContent = 'Add Entry';
    }
  }

  async function handleFormSubmit(e) {
    e.preventDefault();
    if (!ledgerForm) return;

    const typeRadio = document.querySelector('input[name="ledgerType"]:checked');
    const type = typeRadio ? typeRadio.value : 'RECEIVABLE';
    const personName = (ledgerPersonName.value || '').trim();
    const amount = parseFloat(ledgerAmount.value);
    const entryDate = ledgerEntryDate.value;
    const dueDate = ledgerDueDate.value || null;
    const note = (ledgerNote.value || '').trim();
    const isSettled = ledgerMarkSettledImmediate && ledgerMarkSettledImmediate.checked;

    if (!personName) {
      showFormMessage('Please enter a person name.', true);
      ledgerPersonName.focus();
      return;
    }

    if (!amount || isNaN(amount) || amount <= 0) {
      showFormMessage('Please enter a valid positive amount.', true);
      ledgerAmount.focus();
      return;
    }

    if (!entryDate) {
      showFormMessage('Please select a transaction date.', true);
      ledgerEntryDate.focus();
      return;
    }

    const payload = {
      personName,
      type,
      amount,
      entryDate,
      dueDate: dueDate || null,
      status: isSettled ? 'SETTLED' : 'PENDING',
      note: note || null,
      settledDate: isSettled ? getTodayString() : null
    };

    const submitBtn = ledgerForm.querySelector('#saveLedgerEntryBtn');
    if (submitBtn) submitBtn.disabled = true;

    try {
      const url = editingEntryId ? `/api/ledger/${editingEntryId}` : '/api/ledger';
      const method = editingEntryId ? 'PUT' : 'POST';

      const res = await safeApiFetch(url, {
        method,
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(payload)
      });

      if (!res.ok) {
        const errData = await res.json().catch(() => ({}));
        showFormMessage(errData.message || 'Failed to save ledger entry. Please try again.', true);
        return;
      }

      closeForm();
      await loadLedgerData();
    } catch (err) {
      console.error('Error saving ledger entry:', err);
      showFormMessage('Network or server error while saving.', true);
    } finally {
      if (submitBtn) submitBtn.disabled = false;
    }
  }

  function showFormMessage(msg, isError = false) {
    if (!ledgerFormMessage) return;
    ledgerFormMessage.textContent = msg;
    ledgerFormMessage.className = isError ? 'message error' : 'message success';
  }

  // ====================================================
  // ACTIVITY TIMELINE BUILDER & RENDERER (LIKE ATTACHED IMAGE)
  // ====================================================

  function buildActivityTimelineSteps(entry) {
    if (!entry) return [];
    const steps = [];
    const payments = Array.isArray(entry.payments) ? [...entry.payments] : [];

    // Calculate initial principal by deducting any ADD_AMOUNT payments from total amount
    const sumAdded = payments
      .filter(p => p.paymentType === 'ADD_AMOUNT')
      .reduce((sum, p) => sum + (Number(p.amount) || 0), 0);
    const initialAmt = Math.max(0, (Number(entry.amount) || 0) - sumAdded);

    // Initial step
    steps.push({
      type: 'INITIAL',
      title: entry.type === 'RECEIVABLE'
        ? `Initial entry: Lent ${formatCurrency(initialAmt)}`
        : `Initial entry: Borrowed ${formatCurrency(initialAmt)}`,
      date: entry.entryDate,
      note: entry.note,
      amountStr: formatCurrency(initialAmt),
      amtClass: entry.type === 'RECEIVABLE' ? 'amt-green' : 'amt-red',
      nodeClass: 'node-initial',
      nodeIcon: '📝',
      canDelete: false
    });

    // Intermediate payments / added amounts sorted chronologically
    payments.sort((a, b) => {
      const da = a.paymentDate || '';
      const db = b.paymentDate || '';
      if (da !== db) return da.localeCompare(db);
      return (Number(a.id) || 0) - (Number(b.id) || 0);
    });

    payments.forEach(p => {
      const isAdd = p.paymentType === 'ADD_AMOUNT';
      const numAmt = Number(p.amount) || 0;
      if (isAdd) {
        steps.push({
          type: 'ADD_AMOUNT',
          id: p.id,
          title: entry.type === 'RECEIVABLE'
            ? `Added more: Lent +${formatCurrency(numAmt)}`
            : `Added more: Borrowed +${formatCurrency(numAmt)}`,
          date: p.paymentDate,
          note: p.note,
          amountStr: `+${formatCurrency(numAmt)}`,
          amtClass: 'amt-blue',
          nodeClass: 'node-add',
          nodeIcon: '➕',
          canDelete: true,
          deleteTitle: 'Delete additional amount'
        });
      } else {
        steps.push({
          type: 'SETTLEMENT',
          id: p.id,
          title: entry.type === 'RECEIVABLE'
            ? `Payment received: −${formatCurrency(numAmt)}`
            : `Payment made: −${formatCurrency(numAmt)}`,
          date: p.paymentDate,
          note: p.note,
          amountStr: `−${formatCurrency(numAmt)}`,
          amtClass: 'amt-green',
          nodeClass: 'node-settlement',
          nodeIcon: '💵',
          canDelete: true,
          deleteTitle: 'Delete settlement payment'
        });
      }
    });

    // Final step if settled
    if (entry.status === 'SETTLED') {
      steps.push({
        type: 'SETTLED',
        title: 'All dues fully settled',
        date: entry.settledDate || getTodayString(),
        note: null,
        amountStr: '✓ Closed',
        amtClass: 'amt-green',
        nodeClass: 'node-settled',
        nodeIcon: '✓',
        canDelete: false
      });
    }

    return steps;
  }

  function renderActivityTimelineHtml(entry, isCardCompact = false) {
    const steps = buildActivityTimelineSteps(entry);
    if (!steps || steps.length === 0) {
      return `<p class="empty-history-text">No activity recorded yet.</p>`;
    }

    let html = '<div class="activity-timeline-list">';
    steps.forEach(step => {
      const noteBlock = step.note ? `<div class="activity-step-quote">“${escapeHtml(step.note)}”</div>` : '';
      const delBtn = (!isCardCompact && step.canDelete)
        ? `<button type="button" class="btn-delete-step" data-entry-id="${entry.id}" data-payment-id="${step.id}" data-amount="${step.amountStr}" title="${step.deleteTitle}">✕</button>`
        : '';

      html += `
        <div class="activity-timeline-item">
          <div class="activity-node ${step.nodeClass}">${step.nodeIcon}</div>
          <div class="activity-step-body">
            <div class="activity-step-head">
              <div class="activity-step-info">
                <div class="activity-step-title">${escapeHtml(step.title)}</div>
                <div class="activity-step-date">${formatDate(step.date)}</div>
              </div>
              <div class="activity-step-amt-group">
                <span class="activity-step-amt ${step.amtClass || ''}">${step.amountStr}</span>
                ${delBtn}
              </div>
            </div>
            ${noteBlock}
          </div>
        </div>
      `;
    });
    html += '</div>';
    return html;
  }

  function attachTimelineDeleteListeners(container, targetEntry = null) {
    if (!container) return;
    container.querySelectorAll('.btn-delete-step').forEach(btn => {
      btn.addEventListener('click', async (e) => {
        e.stopPropagation();
        const entryId = btn.dataset.entryId || (targetEntry ? targetEntry.id : null) || (currentPaymentEntry ? currentPaymentEntry.id : null);
        const paymentId = btn.dataset.paymentId;
        const amt = btn.dataset.amount;
        if (!entryId || !paymentId) return;

        if (!confirm(`Delete transaction record (${amt}) from history?`)) return;

        btn.disabled = true;
        try {
          const res = await safeApiFetch(`/api/ledger/${entryId}/payments/${paymentId}`, {
            method: 'DELETE'
          });
          if (res.ok) {
            await loadLedgerData();
          } else {
            const err = await res.json().catch(() => ({}));
            alert(err.message || 'Failed to delete transaction record.');
          }
        } catch (error) {
          console.error('Error deleting transaction record:', error);
        } finally {
          btn.disabled = false;
        }
      });
    });
  }

  function switchPaymentActionTab(mode) {
    if (!paymentActionType) return;
    paymentActionType.value = mode;

    if (mode === 'ADD_AMOUNT') {
      if (tabPaymentAddAmount) tabPaymentAddAmount.classList.add('active');
      if (tabPaymentSettlement) tabPaymentSettlement.classList.remove('active');
      if (paymentAmountLabel) paymentAmountLabel.textContent = 'Additional Amount (BDT) (আরও টাকা দেওয়া / নেওয়া)*';
      if (savePaymentBtnText) savePaymentBtnText.textContent = 'Add to Balance';
      if (quickAmountChips) quickAmountChips.style.display = 'none';
      if (quickAddChips) quickAddChips.style.display = 'flex';
      if (paymentNote) paymentNote.placeholder = 'e.g. Additional loan for shopping, travel, emergency';
      if (paymentAmount) {
        paymentAmount.removeAttribute('max');
        paymentAmount.value = '';
      }
    } else {
      if (tabPaymentSettlement) tabPaymentSettlement.classList.add('active');
      if (tabPaymentAddAmount) tabPaymentAddAmount.classList.remove('active');
      if (paymentAmountLabel) paymentAmountLabel.textContent = 'Payment Amount (BDT)*';
      if (savePaymentBtnText) savePaymentBtnText.textContent = 'Record Payment';
      if (quickAmountChips) quickAmountChips.style.display = 'flex';
      if (quickAddChips) quickAddChips.style.display = 'none';
      if (paymentNote) paymentNote.placeholder = 'e.g. bKash, Cash, Nagad, Bank transfer';
      if (currentPaymentEntry && paymentAmount) {
        const remaining = Number(currentPaymentEntry.remainingAmount) || 0;
        paymentAmount.value = remaining > 0 ? remaining.toFixed(2) : '';
        paymentAmount.max = remaining.toFixed(2);
      }
    }
    if (paymentFormMessage) paymentFormMessage.textContent = '';
  }

  // ====================================================
  // PARTIAL SETTLEMENT & HISTORY MODAL
  // ====================================================

  function openPaymentDialog(entry) {
    if (!ledgerPaymentDialog) return;
    currentPaymentEntry = entry;

    const isReceivable = entry.type === 'RECEIVABLE';
    const total = Number(entry.amount) || 0;
    const settled = Number(entry.settledAmount) || 0;
    const remaining = Number(entry.remainingAmount) || 0;
    const percent = total > 0 ? Math.min(100, Math.round((settled / total) * 100)) : 0;

    if (paymentLedgerEntryId) paymentLedgerEntryId.value = entry.id;
    if (contextPersonName) contextPersonName.textContent = entry.personName;
    if (contextTypeLabel) {
      contextTypeLabel.textContent = isReceivable
        ? 'Receivable from:'
        : 'Payable to:';
    }
    if (contextTypeBadge) {
      contextTypeBadge.innerHTML = isReceivable
        ? `<span class="ledger-badge badge-receivable">🟢 Receivable</span>`
        : `<span class="ledger-badge badge-payable">🔴 Payable</span>`;
    }

    if (contextTotalAmount) contextTotalAmount.textContent = formatCurrency(total);
    if (contextSettledAmount) contextSettledAmount.textContent = formatCurrency(settled);
    if (contextRemainingAmount) contextRemainingAmount.textContent = formatCurrency(remaining);

    if (contextProgressFill) contextProgressFill.style.width = `${percent}%`;
    if (contextProgressText) contextProgressText.textContent = `${percent}% settled (${formatCurrency(settled)} / ${formatCurrency(total)})`;

    if (paymentDate) paymentDate.value = getTodayString();
    if (paymentNote) paymentNote.value = '';
    if (paymentFormMessage) paymentFormMessage.textContent = '';

    // Quick chips update
    if (chipFullDueText) chipFullDueText.textContent = formatCurrency(remaining);
    if (chipHalfDueText) chipHalfDueText.textContent = formatCurrency(remaining * 0.5);
    if (chipQuarterDueText) chipQuarterDueText.textContent = formatCurrency(remaining * 0.25);

    // Tab & form display: if fully settled, default to ADD_AMOUNT tab so user can add more loan
    if (remaining <= 0.001) {
      switchPaymentActionTab('ADD_AMOUNT');
      if (tabPaymentSettlement) tabPaymentSettlement.style.display = 'none';
      if (fullySettledBox) fullySettledBox.style.display = 'flex';
      if (recordPaymentSection) recordPaymentSection.style.display = 'block';
    } else {
      switchPaymentActionTab('SETTLEMENT');
      if (tabPaymentSettlement) tabPaymentSettlement.style.display = 'inline-flex';
      if (fullySettledBox) fullySettledBox.style.display = 'none';
      if (recordPaymentSection) recordPaymentSection.style.display = 'block';
    }

    // Render activity timeline in modal
    if (paymentHistoryList) {
      paymentHistoryList.innerHTML = renderActivityTimelineHtml(entry, false);
      attachTimelineDeleteListeners(paymentHistoryList, entry);
    }
    const steps = buildActivityTimelineSteps(entry);
    if (historyCount) historyCount.textContent = steps.length;

    // Open modal
    if (typeof ledgerPaymentDialog.showModal === 'function') {
      ledgerPaymentDialog.showModal();
    } else {
      ledgerPaymentDialog.classList.add('dialog-fallback-open');
      ledgerPaymentDialog.setAttribute('open', '');
    }
  }

  function closePaymentDialog() {
    if (!ledgerPaymentDialog) return;
    if (typeof ledgerPaymentDialog.close === 'function') {
      ledgerPaymentDialog.close();
    } else {
      ledgerPaymentDialog.classList.remove('dialog-fallback-open');
      ledgerPaymentDialog.removeAttribute('open');
    }
    currentPaymentEntry = null;
    if (paymentFormMessage) paymentFormMessage.textContent = '';
  }

  // Handle Payment / Add Amount Submit
  async function handlePaymentSubmit(e) {
    e.preventDefault();
    if (!currentPaymentEntry) return;

    const amt = parseFloat(paymentAmount.value);
    const date = paymentDate.value;
    const note = (paymentNote.value || '').trim();
    const actionType = paymentActionType ? paymentActionType.value : 'SETTLEMENT';

    const remaining = Number(currentPaymentEntry.remainingAmount) || 0;

    if (!amt || isNaN(amt) || amt <= 0) {
      showPaymentMessage('Please enter a positive amount.', true);
      paymentAmount.focus();
      return;
    }

    if (actionType === 'SETTLEMENT' && amt > remaining + 0.001) {
      showPaymentMessage(`Payment cannot exceed remaining due of ${formatCurrency(remaining)}.`, true);
      paymentAmount.focus();
      return;
    }

    if (!date) {
      showPaymentMessage('Please select a date.', true);
      paymentDate.focus();
      return;
    }

    const payload = {
      amount: amt,
      paymentDate: date,
      note: note || null,
      paymentType: actionType
    };

    const submitBtn = recordPaymentForm.querySelector('#savePaymentBtn');
    if (submitBtn) submitBtn.disabled = true;

    try {
      const res = await safeApiFetch(`/api/ledger/${currentPaymentEntry.id}/payments`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(payload)
      });

      if (!res.ok) {
        const err = await res.json().catch(() => ({}));
        showPaymentMessage(err.message || 'Failed to record transaction. Please try again.', true);
        return;
      }

      showPaymentMessage(actionType === 'ADD_AMOUNT' ? 'Additional amount added successfully!' : 'Payment recorded successfully!', false);
      if (paymentNote) paymentNote.value = '';
      await loadLedgerData();
    } catch (err) {
      console.error('Error saving payment/transaction:', err);
      showPaymentMessage('Network error while saving.', true);
    } finally {
      if (submitBtn) submitBtn.disabled = false;
    }
  }

  function showPaymentMessage(msg, isError = false) {
    if (!paymentFormMessage) return;
    paymentFormMessage.textContent = msg;
    paymentFormMessage.className = isError ? 'message error' : 'message success';
  }

  // Open & Close Dialog Modal
  function openLedgerDialog() {
    if (!ledgerDialog) return;
    if (typeof ledgerDialog.showModal === 'function') {
      ledgerDialog.showModal();
    } else {
      ledgerDialog.classList.add('dialog-fallback-open');
      ledgerDialog.setAttribute('open', '');
    }
    loadLedgerData();
  }

  function closeLedgerDialog() {
    if (!ledgerDialog) return;
    closeDrawer();
    closeForm();
    if (typeof ledgerDialog.close === 'function') {
      ledgerDialog.close();
    } else {
      ledgerDialog.classList.remove('dialog-fallback-open');
      ledgerDialog.removeAttribute('open');
    }
  }

  // Setup Event Listeners
  function initEvents() {
    // Open Main Dialog
    if (openLedgerBtn) {
      openLedgerBtn.addEventListener('click', openLedgerDialog);
    }

    // Close Main Dialog
    if (closeLedgerDialogBtn) {
      closeLedgerDialogBtn.addEventListener('click', closeLedgerDialog);
    }
    if (closeLedgerDialogBottomBtn) {
      closeLedgerDialogBottomBtn.addEventListener('click', closeLedgerDialog);
    }

    // Close on backdrop click (Main Dialog)
    if (ledgerDialog) {
      ledgerDialog.addEventListener('click', (e) => {
        const rect = ledgerDialog.getBoundingClientRect();
        const isInDialog = (
          rect.top <= e.clientY && e.clientY <= rect.top + rect.height &&
          rect.left <= e.clientX && e.clientX <= rect.left + rect.width
        );
        if (!isInDialog) {
          closeLedgerDialog();
        }
      });
    }

    // Drawer Close Buttons
    if (closeLedgerDrawerBtn) {
      closeLedgerDrawerBtn.addEventListener('click', closeDrawer);
    }
    if (ledgerDrawerBackdrop) {
      ledgerDrawerBackdrop.addEventListener('click', closeDrawer);
    }

    // Drawer Record Payment Action
    if (drawerPaymentBtn) {
      drawerPaymentBtn.addEventListener('click', () => {
        if (!activeDrawerEntry) return;
        const entry = activeDrawerEntry;
        closeDrawer();
        openPaymentDialog(entry);
      });
    }

    // Drawer Settle / Reopen Toggle Action
    if (drawerSettleToggleBtn) {
      drawerSettleToggleBtn.addEventListener('click', async () => {
        if (!activeDrawerEntry) return;
        const entry = activeDrawerEntry;
        const newStatus = entry.status === 'SETTLED' ? 'PENDING' : 'SETTLED';
        drawerSettleToggleBtn.disabled = true;
        try {
          const res = await safeApiFetch(`/api/ledger/${entry.id}/status`, {
            method: 'PATCH',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ status: newStatus, settledDate: newStatus === 'SETTLED' ? getTodayString() : null })
          });
          if (res.ok) {
            closeDrawer();
            await loadLedgerData();
          }
        } catch (err) {
          console.error('Failed to toggle status from drawer:', err);
        } finally {
          drawerSettleToggleBtn.disabled = false;
        }
      });
    }

    // Drawer Edit Action
    if (drawerEditBtn) {
      drawerEditBtn.addEventListener('click', () => {
        if (!activeDrawerEntry) return;
        const entry = activeDrawerEntry;
        closeDrawer();
        openForm(entry);
      });
    }

    // Drawer Delete Action
    if (drawerDeleteBtn) {
      drawerDeleteBtn.addEventListener('click', async () => {
        if (!activeDrawerEntry) return;
        const entry = activeDrawerEntry;
        const person = entry.personName || 'this record';
        const amount = entry.amount ? formatCurrency(entry.amount) : '';
        if (!confirm(`Delete ledger entry for ${person} (${amount}) and all its payment history?`)) return;

        drawerDeleteBtn.disabled = true;
        try {
          const res = await safeApiFetch(`/api/ledger/${entry.id}`, { method: 'DELETE' });
          if (res.ok) {
            closeDrawer();
            if (editingEntryId === entry.id) closeForm();
            if (currentPaymentEntry && currentPaymentEntry.id === entry.id) closePaymentDialog();
            await loadLedgerData();
          }
        } catch (err) {
          console.error('Failed to delete entry from drawer:', err);
        } finally {
          drawerDeleteBtn.disabled = false;
        }
      });
    }

    // Escape key closes drawer if open
    document.addEventListener('keydown', (e) => {
      if (e.key === 'Escape' && ledgerSideDrawer && ledgerSideDrawer.classList.contains('open')) {
        e.stopPropagation();
        closeDrawer();
      }
    });

    // Payment Dialog Close
    if (closePaymentDialogBtn) closePaymentDialogBtn.addEventListener('click', closePaymentDialog);
    if (closePaymentDialogBottomBtn) closePaymentDialogBottomBtn.addEventListener('click', closePaymentDialog);

    if (ledgerPaymentDialog) {
      ledgerPaymentDialog.addEventListener('click', (e) => {
        const rect = ledgerPaymentDialog.getBoundingClientRect();
        const isInDialog = (
          rect.top <= e.clientY && e.clientY <= rect.top + rect.height &&
          rect.left <= e.clientX && e.clientX <= rect.left + rect.width
        );
        if (!isInDialog) {
          closePaymentDialog();
        }
      });
    }

    // Record Payment Form Submit
    if (recordPaymentForm) {
      recordPaymentForm.addEventListener('submit', handlePaymentSubmit);
    }

    // Action Tabs in Payment Modal
    if (tabPaymentSettlement) {
      tabPaymentSettlement.addEventListener('click', () => switchPaymentActionTab('SETTLEMENT'));
    }
    if (tabPaymentAddAmount) {
      tabPaymentAddAmount.addEventListener('click', () => switchPaymentActionTab('ADD_AMOUNT'));
    }

    // Quick Ratio Chips (Settlement)
    if (quickAmountChips) {
      quickAmountChips.addEventListener('click', (e) => {
        const chip = e.target.closest('.quick-chip-btn');
        if (!chip || !currentPaymentEntry) return;
        const ratio = parseFloat(chip.dataset.ratio);
        const remaining = Number(currentPaymentEntry.remainingAmount) || 0;
        const val = (remaining * ratio).toFixed(2);
        if (paymentAmount) {
          paymentAmount.value = val;
          paymentAmount.focus();
        }
      });
    }

    // Quick Add Chips (Add More Amount)
    if (quickAddChips) {
      quickAddChips.addEventListener('click', (e) => {
        const chip = e.target.closest('.quick-add-chip-btn');
        if (!chip) return;
        const addVal = chip.dataset.add;
        if (paymentAmount) {
          paymentAmount.value = addVal;
          paymentAmount.focus();
        }
      });
    }

    // Toggle Add Entry Form
    if (toggleLedgerFormBtn) {
      toggleLedgerFormBtn.addEventListener('click', () => {
        if (ledgerFormContainer && ledgerFormContainer.style.display !== 'none' && !editingEntryId) {
          closeForm();
        } else {
          openForm();
        }
      });
    }

    // Cancel Form
    if (cancelLedgerFormTopBtn) cancelLedgerFormTopBtn.addEventListener('click', closeForm);
    if (cancelLedgerFormBtn) cancelLedgerFormBtn.addEventListener('click', closeForm);

    // Form Submit
    if (ledgerForm) ledgerForm.addEventListener('submit', handleFormSubmit);

    // Filter Pills
    ledgerFilterPills.forEach(pill => {
      pill.addEventListener('click', () => {
        activeFilter = pill.dataset.filter;
        updateFilterPillsUI();
        renderViews();
      });
    });

    // Search filter with 120ms debounce for mobile performance
    let searchDebounceTimer = null;
    if (ledgerSearchInput) {
      ledgerSearchInput.addEventListener('input', () => {
        const val = ledgerSearchInput.value.trim();
        if (ledgerClearSearchBtn) {
          ledgerClearSearchBtn.style.display = val ? 'inline-flex' : 'none';
        }
        clearTimeout(searchDebounceTimer);
        searchDebounceTimer = setTimeout(() => {
          searchQuery = val;
          renderViews();
        }, 120);
      });
    }

    if (ledgerClearSearchBtn) {
      ledgerClearSearchBtn.addEventListener('click', () => {
        clearTimeout(searchDebounceTimer);
        searchQuery = '';
        if (ledgerSearchInput) ledgerSearchInput.value = '';
        ledgerClearSearchBtn.style.display = 'none';
        renderViews();
      });
    }
  }

  // Pre-load badge count on startup
  async function initStartupBadge() {
    try {
      const res = await safeApiFetch('/api/ledger/summary');
      if (res.ok) {
        const sum = await res.json();
        summaryData = sum;
        const pendingCount = (Number(sum.pendingCount) || 0) + (Number(sum.partiallySettledCount) || 0);
        if (ledgerPendingPill && pendingCount > 0) {
          ledgerPendingPill.textContent = pendingCount;
          ledgerPendingPill.style.display = 'inline-flex';
        }
      }
    } catch (e) {
      // Unauthenticated or network issue on boot, ignore quietly
    }
  }

  // Initialize
  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', () => {
      initEvents();
      initStartupBadge();
    });
  } else {
    initEvents();
    initStartupBadge();
  }

  // Expose for debugging if needed
  window.refreshPersonalLedger = loadLedgerData;
})();
