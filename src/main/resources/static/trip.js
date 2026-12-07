/**
 * Trip Manager Module - Collaborative Group Travel Expenses,
 * Flexible Expense Sharing & Financial Settlement Engine.
 */
(function () {
  'use strict';

  // State
  const state = {
    trips: [],
    activeTripId: null,
    activeTrip: null,
    activeSummary: null,
    activeMembers: [],
    activeCategories: [],
    activeExpenses: [],
    activeSettlements: null,
    tripFilter: 'all',
    // Expense form state
    expenseDialogMode: 'create', // 'create' | 'edit'
    editingExpenseId: null,
    selectedMemberIds: new Set(),
    customSplitMap: new Map(), // memberId -> number
    splitType: 'EQUAL' // 'EQUAL' | 'CUSTOM_AMOUNT'
  };

  const AVATAR_COLORS = [
    '#0f766e', '#2563eb', '#7c3aed', '#d97706',
    '#e11d48', '#0284c7', '#4f46e5', '#059669'
  ];

  function getAvatarColor(name) {
    if (!name) return AVATAR_COLORS[0];
    let hash = 0;
    for (let i = 0; i < name.length; i++) {
      hash = name.charCodeAt(i) + ((hash << 5) - hash);
    }
    const index = Math.abs(hash) % AVATAR_COLORS.length;
    return AVATAR_COLORS[index];
  }

  function getInitials(name) {
    if (!name) return '?';
    const parts = name.trim().split(/\s+/);
    if (parts.length === 1) return parts[0].substring(0, 2).toUpperCase();
    return (parts[0][0] + parts[parts.length - 1][0]).toUpperCase();
  }

  function renderAvatarHtml(pictureUrl, displayName, sizeClass = '') {
    if (pictureUrl && !pictureUrl.includes('placeholder')) {
      return `
        <div class="member-avatar-wrap ${sizeClass}">
          <img class="member-avatar-img" src="${window.escapeHtml(pictureUrl)}" alt="${window.escapeHtml(displayName || 'User')}" onerror="this.parentElement.innerHTML='<span class=\\'member-initials-avatar\\' style=\\'background:${getAvatarColor(displayName)}\\'>${window.escapeHtml(getInitials(displayName))}</span>'">
        </div>
      `;
    }
    const color = getAvatarColor(displayName);
    const initials = getInitials(displayName);
    return `
      <div class="member-avatar-wrap ${sizeClass}">
        <span class="member-initials-avatar" style="background: ${color};">${window.escapeHtml(initials)}</span>
      </div>
    `;
  }

  function showModalSafe(dialog) {
    if (!dialog) return;
    if (typeof dialog.showModal === 'function') {
      dialog.showModal();
    } else {
      dialog.classList.add('dialog-fallback-open');
      dialog.setAttribute('open', '');
    }
  }

  function closeModalSafe(dialog) {
    if (!dialog) return;
    try {
      if (typeof dialog.close === 'function') {
        dialog.close();
      }
    } catch (_) {}
    dialog.removeAttribute('open');
    dialog.classList.remove('dialog-fallback-open');
  }

  /* ---------------------------------------------------- */
  /* Trips List View Operations                           */
  /* ---------------------------------------------------- */

  async function loadTrips() {
    try {
      const response = await window.apiFetch('/api/trips');
      if (!response.ok) {
        throw new Error(await window.errorMessage(response, 'Could not load trips.'));
      }
      state.trips = await response.json();
      renderTripsGrid();
    } catch (err) {
      console.error('Failed to load trips:', err);
      window.showToast('Error', err.message, 'error');
    }
  }

  function renderTripsGrid() {
    const grid = document.querySelector('#tripsGrid');
    const emptyState = document.querySelector('#tripsEmptyState');
    if (!grid) return;

    let filtered = state.trips;
    if (state.tripFilter === 'active') {
      filtered = state.trips.filter(t => t.status === 'ACTIVE');
    } else if (state.tripFilter === 'completed') {
      filtered = state.trips.filter(t => t.status === 'COMPLETED');
    }

    if (!filtered.length) {
      grid.innerHTML = '';
      if (emptyState) emptyState.style.display = 'block';
      return;
    }

    if (emptyState) emptyState.style.display = 'none';

    const currentUserName = document.querySelector('#userName')?.textContent || 'You';
    const currentUserAvatar = document.querySelector('#userAvatar')?.src || '';
    grid.innerHTML = filtered.map(trip => {
      const isOwner = trip.isOwner;
      const isCompleted = trip.status === 'COMPLETED';
      const isActive = trip.status === 'ACTIVE';
      const statusClass = isActive ? 'status-active' : (isCompleted ? 'status-completed' : 'status-cancelled');
      const datesText = (trip.startDate || trip.endDate)
        ? `${trip.startDate ? window.formatDate(trip.startDate) : ''} ${trip.endDate ? `– ${window.formatDate(trip.endDate)}` : ''}`
        : 'Dates not set';
      const paidNum = Number(trip.paidUpfront != null ? trip.paidUpfront : trip.totalPaid) || 0;
      const shareNum = Number(trip.shareCost != null ? trip.shareCost : trip.totalShare) || 0;
      const totalCostNum = Number(trip.totalCost != null ? trip.totalCost : trip.totalExpenseAmount) || 0;
      const memberCount = Number(trip.memberCount) || 0;

      return `
        <article class="trip-card ${isCompleted ? 'trip-settled' : ''}" data-trip-id="${trip.id}">
          <div class="trip-card-body">
            <div class="trip-card-heading">
              <div class="trip-card-identity">
                <span class="trip-card-avatar" aria-hidden="true">${window.escapeHtml(getInitials(trip.name))}</span>
                <div class="trip-card-title-wrap">
                  <h3 class="trip-card-title" title="${window.escapeHtml(trip.name)}">${window.escapeHtml(trip.name)}</h3>
                  <p class="trip-card-subtitle">${window.escapeHtml(trip.userRole || (isOwner ? 'OWNER' : 'MEMBER'))}</p>
                </div>
              </div>
              ${!isActive ? `<span class="trip-card-status ${statusClass}">${window.escapeHtml(trip.status)}</span>` : ''}
            </div>
            <div class="trip-card-box trip-card-spent-box">
              <span class="trip-card-box-label">TOTAL SPENT</span>
              <div class="trip-card-spent-row">
                <strong class="trip-card-spent-amount">${window.money.format(totalCostNum)}</strong>
                <span class="trip-card-count-pill">${memberCount} ${memberCount === 1 ? 'member' : 'members'}</span>
              </div>
            </div>
            <div class="trip-card-box trip-card-details-box">
              <div class="trip-card-box-top">
                <span class="trip-card-box-label">TRIP DETAILS</span>
                <span class="trip-card-currency">${window.escapeHtml(trip.currencyCode || 'BDT')}</span>
              </div>
              <div class="trip-card-detail-row">
                <span>Destination</span>
                <strong title="${window.escapeHtml(trip.destination || 'Not set')}">${window.escapeHtml(trip.destination || 'Not set')}</strong>
              </div>
              <div class="trip-card-detail-row">
                <span>Travel dates</span>
                <strong>${window.escapeHtml(datesText)}</strong>
              </div>
              ${trip.description ? `<p class="trip-card-description">${window.escapeHtml(trip.description)}</p>` : ''}
              <div class="trip-card-divider"></div>
              <div class="trip-card-detail-row">
                <span>You paid</span>
                <strong>${window.money.format(paidNum)}</strong>
              </div>
              <div class="trip-card-detail-row">
                <span>Your share</span>
                <strong>${window.money.format(shareNum)}</strong>
              </div>
            </div>
            <div class="trip-card-participants">
              <span class="trip-card-participants-label">Participants</span>
              <div class="trip-card-participants-info">
                <img class="trip-card-participant-avatar" src="${window.escapeHtml(currentUserAvatar)}" alt="${window.escapeHtml(currentUserName)}">
                <span>${memberCount} active ${memberCount === 1 ? 'member' : 'members'}</span>
              </div>
            </div>
            <div class="trip-card-footer">
                <button type="button" class="trip-card-btn trip-card-btn-primary" data-action="add-trip-expense" data-trip-id="${trip.id}" ${isCompleted ? 'title="Reopen this trip to add expenses"' : ''}>
                  + Add Expense
              </button>
              ${isOwner ? `
                <button type="button" class="trip-card-btn trip-card-btn-outline delete-trip-btn" data-action="delete-trip" data-trip-id="${trip.id}" data-trip-name="${window.escapeHtml(trip.name)}" title="Delete Trip">
                  Delete
                </button>
              ` : ''}
            </div>
          </div>
        </article>
      `;
    }).join('');
  }

  /* ---------------------------------------------------- */
  /* Trip Workspace (Detail View)                         */
  /* ---------------------------------------------------- */

  let activeTripLoadSequence = 0;
  let expenseContextLoadSequence = 0;

  function showTripDetailLoadingState() {
    const titleEl = document.querySelector('#tripDetailTitle');
    const descEl = document.querySelector('#tripDetailDesc');
    const statusBadge = document.querySelector('#tripStatusBadge');
    const roleBadge = document.querySelector('#tripRoleBadge');
    const destBadge = document.querySelector('#tripDestinationBadge');
    const datesText = document.querySelector('#tripDatesText');
    const memberCountText = document.querySelector('#tripMemberCountText');
    const totalSpentKPI = document.querySelector('#tripTotalSpentKPI');
    const totalSettledKPI = document.querySelector('#tripTotalSettledKPI');
    const settledBadge = document.querySelector('#tripSettledBadge');
    const settledBanner = document.querySelector('#tripSettledBanner');
    const toggleStatusBtn = document.querySelector('#toggleTripStatusBtn');
    const openAddExpenseBtn = document.querySelector('#openAddTripExpenseBtn');
    const openRecordSettlementBtn = document.querySelector('#openRecordSettlementBtn');

    if (titleEl) titleEl.textContent = 'Loading trip workspace...';
    if (descEl) descEl.textContent = 'Fetching collaborative financial data...';
    if (statusBadge) {
      statusBadge.textContent = 'LOADING';
      statusBadge.className = 'status-pill';
    }
    if (roleBadge) roleBadge.textContent = '...';
    if (destBadge) destBadge.style.display = 'none';
    if (datesText) datesText.textContent = 'Loading dates...';
    if (memberCountText) memberCountText.textContent = '...';
    if (totalSpentKPI) totalSpentKPI.textContent = '৳—';
    if (totalSettledKPI) totalSettledKPI.textContent = '৳—';
    if (settledBadge) settledBadge.style.display = 'none';
    if (settledBanner) settledBanner.style.display = 'none';
    if (toggleStatusBtn) toggleStatusBtn.style.display = 'none';
    const deleteTripBtn = document.querySelector('#openDeleteTripBtn');
    if (deleteTripBtn) deleteTripBtn.style.display = 'none';
    if (openAddExpenseBtn) openAddExpenseBtn.disabled = true;
    if (openRecordSettlementBtn) openRecordSettlementBtn.disabled = true;

    // Reset tab panels with loading placeholders so previous trip's charts/expenses NEVER show
    const memberCardsGrid = document.querySelector('#memberSummaryCardsGrid');
    if (memberCardsGrid) memberCardsGrid.innerHTML = '<div class="trip-loading-placeholder"><div class="mini-spinner"></div> Loading member summary...</div>';

    const catReport = document.querySelector('#tripCategoryReport');
    if (catReport) catReport.innerHTML = '<div class="trip-loading-placeholder"><div class="mini-spinner"></div> Loading category breakdown...</div>';

    const memberSpending = document.querySelector('#tripMemberSpendingReport');
    if (memberSpending) memberSpending.innerHTML = '<div class="trip-loading-placeholder"><div class="mini-spinner"></div> Loading spending shares...</div>';

    const timelineChart = document.querySelector('#tripTimelineChart');
    if (timelineChart) timelineChart.innerHTML = '<div class="trip-loading-placeholder"><div class="mini-spinner"></div> Loading spending activity...</div>';

    const expenseTableBody = document.querySelector('#tripExpensesTableBody');
    if (expenseTableBody) expenseTableBody.innerHTML = '<tr><td colspan="6" class="table-empty">Loading trip expenses...</td></tr>';

    const balanceGrid = document.querySelector('#memberBalanceGrid');
    if (balanceGrid) balanceGrid.innerHTML = '<div class="trip-loading-placeholder"><div class="mini-spinner"></div> Loading member balances...</div>';

    const recContainer = document.querySelector('#settlementRecommendationsContainer');
    if (recContainer) recContainer.innerHTML = '<div class="trip-loading-placeholder"><div class="mini-spinner"></div> Loading settlement recommendations...</div>';

    const paymentsTableBody = document.querySelector('#settlementPaymentsTableBody');
    if (paymentsTableBody) paymentsTableBody.innerHTML = '<tr><td colspan="5" class="table-empty">Loading recorded settlement payments...</td></tr>';
  }

  async function openTrip(tripId) {
    const targetTripId = Number(tripId);
    if (!targetTripId || isNaN(targetTripId)) return;

    // Increment load sequence to cancel/invalidate any in-flight requests from previous trips
    const currentLoadId = ++activeTripLoadSequence;
    state.activeTripId = targetTripId;

    // Immediately clear previous trip state to guarantee zero data bleed
    state.activeTrip = null;
    state.activeSummary = null;
    state.activeMembers = [];
    state.activeCategories = [];
    state.activeExpenses = [];
    state.activeSettlements = null;

    const tripsListView = document.querySelector('#tripsListView');
    const tripDetailView = document.querySelector('#tripDetailView');
    if (tripsListView) tripsListView.style.display = 'none';
    if (tripDetailView) tripDetailView.style.display = 'block';

    // Show clean loading state in detail view immediately
    showTripDetailLoadingState();

    // Switch to Summary Tab by default
    switchTripTab('summary');

    await refreshActiveTrip(targetTripId, currentLoadId);
  }

  async function openTripExpenseFromCard(tripId) {
    const targetTripId = Number(tripId);
    if (!targetTripId || Number.isNaN(targetTripId)) return;
    const loadId = ++expenseContextLoadSequence;

    try {
      const [tripRes, membersRes, categoriesRes] = await Promise.all([
        window.apiFetch(`/api/trips/${targetTripId}`),
        window.apiFetch(`/api/trips/${targetTripId}/members`),
        window.apiFetch(`/api/trips/${targetTripId}/categories`)
      ]);

      if (!tripRes.ok) throw new Error(await window.errorMessage(tripRes, 'Could not load trip details.'));
      if (!membersRes.ok) throw new Error(await window.errorMessage(membersRes, 'Could not load trip members.'));
      if (!categoriesRes.ok) throw new Error(await window.errorMessage(categoriesRes, 'Could not load trip categories.'));

      const [trip, members, categories] = await Promise.all([
        tripRes.json(),
        membersRes.json(),
        categoriesRes.json()
      ]);
      if (loadId !== expenseContextLoadSequence) return;
      if (trip.status === 'COMPLETED') {
        throw new Error('This trip is completed. Reopen it before adding expenses.');
      }

      state.activeTripId = targetTripId;
      state.activeTrip = trip;
      state.activeMembers = members.filter(member => !member.status || member.status === 'ACTIVE');
      state.activeCategories = categories;
      state.activeExpenses = [];
      openTripExpenseModal('create');
    } catch (err) {
      if (loadId !== expenseContextLoadSequence) return;
      console.error('Failed to prepare trip expense:', err);
      window.showToast('Error', err.message, 'error');
    }
  }

  function backToTripsList() {
    // Invalidate any in-flight requests
    ++activeTripLoadSequence;

    state.activeTripId = null;
    state.activeTrip = null;
    state.activeSummary = null;
    state.activeMembers = [];
    state.activeCategories = [];
    state.activeExpenses = [];
    state.activeSettlements = null;

    const tripsListView = document.querySelector('#tripsListView');
    const tripDetailView = document.querySelector('#tripDetailView');
    if (tripsListView) tripsListView.style.display = 'block';
    if (tripDetailView) tripDetailView.style.display = 'none';

    loadTrips();
  }

  async function refreshActiveTrip(targetTripId = null, expectedLoadId = null) {
    const tripId = Number(targetTripId || state.activeTripId);
    if (!tripId || isNaN(tripId)) return;

    const currentLoadId = expectedLoadId || ++activeTripLoadSequence;

    try {
      const [tripRes, summaryRes, membersRes, categoriesRes, expensesRes, settlementsRes] = await Promise.all([
        window.apiFetch(`/api/trips/${tripId}`),
        window.apiFetch(`/api/trips/${tripId}/summary`),
        window.apiFetch(`/api/trips/${tripId}/members`),
        window.apiFetch(`/api/trips/${tripId}/categories`),
        window.apiFetch(`/api/trips/${tripId}/expenses`),
        window.apiFetch(`/api/trips/${tripId}/settlements`)
      ]);

      // Guard: Discard stale response if another trip was opened while requests were in flight
      if (currentLoadId !== activeTripLoadSequence || state.activeTripId !== tripId) {
        return;
      }

      if (!tripRes.ok) throw new Error('Could not load trip details.');

      state.activeTrip = await tripRes.json();
      state.activeSummary = summaryRes.ok ? await summaryRes.json() : null;
      state.activeMembers = membersRes.ok ? (await membersRes.json()).filter(m => !m.status || m.status === 'ACTIVE') : [];
      state.activeCategories = categoriesRes.ok ? await categoriesRes.json() : [];
      state.activeExpenses = expensesRes.ok ? await expensesRes.json() : [];
      state.activeSettlements = settlementsRes.ok ? await settlementsRes.json() : null;

      // Guard again after JSON parsing
      if (currentLoadId !== activeTripLoadSequence || state.activeTripId !== tripId) {
        return;
      }

      // If this trip is completed / settled, synchronize its status in state.trips list
      if (state.activeTrip && state.trips && state.trips.length) {
        const found = state.trips.find(t => t.id === tripId);
        if (found) {
          found.status = state.activeTrip.status;
        }
      }

      renderActiveTripHeader();
      renderTripSummaryTab();
      renderTripExpensesTab();
      renderTripSettlementsTab();
    } catch (err) {
      if (currentLoadId === activeTripLoadSequence && state.activeTripId === tripId) {
        console.error('Failed to refresh trip:', err);
        window.showToast('Error', err.message, 'error');
      }
    }
  }

  function renderActiveTripHeader() {
    const trip = state.activeTrip;
    if (!trip) return;

    const titleEl = document.querySelector('#tripDetailTitle');
    const descEl = document.querySelector('#tripDetailDesc');
    const statusBadge = document.querySelector('#tripStatusBadge');
    const settledBadge = document.querySelector('#tripSettledBadge');
    const settledBanner = document.querySelector('#tripSettledBanner');
    const roleBadge = document.querySelector('#tripRoleBadge');
    const destBadge = document.querySelector('#tripDestinationBadge');
    const destText = document.querySelector('#tripDestinationText');
    const datesText = document.querySelector('#tripDatesText');
    const memberCountText = document.querySelector('#tripMemberCountText');
    const currencyText = document.querySelector('#tripCurrencyText');
    const totalSpentKPI = document.querySelector('#tripTotalSpentKPI');
    const totalSettledKPI = document.querySelector('#tripTotalSettledKPI');
    const toggleStatusBtn = document.querySelector('#toggleTripStatusBtn');
    const toggleStatusText = document.querySelector('#toggleTripStatusText');
    const openAddExpenseBtn = document.querySelector('#openAddTripExpenseBtn');
    const openRecordSettlementBtn = document.querySelector('#openRecordSettlementBtn');

    if (titleEl) titleEl.textContent = trip.name;
    if (descEl) descEl.textContent = trip.description || 'No description provided.';

    // Check if all member balances are settled
    const isSettled = (state.activeSettlements && (state.activeSettlements.status === 'SETTLED' || state.activeSettlements.overallStatus === 'SETTLED') && state.activeExpenses && state.activeExpenses.length > 0)
      || (state.activeSummary && state.activeSummary.settlementSummary && (state.activeSummary.settlementSummary.status === 'SETTLED' || state.activeSummary.settlementSummary.overallStatus === 'SETTLED') && Number(state.activeSummary.totalExpenseCount || 0) > 0);

    const isCompleted = trip.status === 'COMPLETED';

    if (statusBadge) {
      if (isCompleted) {
        statusBadge.innerHTML = `<svg width="11" height="11" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5"><polyline points="20 6 9 17 4 12"/></svg> COMPLETED`;
        statusBadge.className = 'status-pill status-completed';
      } else if (trip.status === 'CANCELLED') {
        statusBadge.textContent = 'CANCELLED';
        statusBadge.className = 'status-pill status-cancelled';
      } else {
        statusBadge.textContent = 'ACTIVE';
        statusBadge.className = 'status-pill status-active';
      }
    }

    // Settled badge & banner visibility
    if (settledBadge) {
      settledBadge.style.display = isSettled ? 'inline-flex' : 'none';
    }
    if (settledBanner) {
      settledBanner.style.display = isSettled ? 'flex' : 'none';
    }

    if (roleBadge) {
      roleBadge.textContent = trip.isOwner ? 'OWNER' : 'MEMBER';
    }

    if (destBadge && destText) {
      if (trip.destination) {
        destBadge.style.display = 'inline-flex';
        destText.textContent = trip.destination;
      } else {
        destBadge.style.display = 'none';
      }
    }

    if (datesText) {
      datesText.textContent = (trip.startDate || trip.endDate)
        ? `${trip.startDate ? window.formatDate(trip.startDate) : ''} ${trip.endDate ? `– ${window.formatDate(trip.endDate)}` : ''}`
        : 'Dates not set';
    }

    if (memberCountText) {
      memberCountText.textContent = `${trip.memberCount} Active Member${trip.memberCount === 1 ? '' : 's'}`;
    }

    if (currencyText) {
      currencyText.textContent = trip.currencyCode || 'BDT';
    }

    const totalSpent = state.activeSummary ? Number(state.activeSummary.totalExpenseAmount) || 0 : 0;
    const totalSettled = state.activeSummary ? Number(state.activeSummary.totalSettlementPayments) || 0 : 0;

    if (totalSpentKPI) totalSpentKPI.textContent = window.money.format(totalSpent);
    if (totalSettledKPI) totalSettledKPI.textContent = window.money.format(totalSettled);

    // Toggle trip completion action button (Owner only)
    if (toggleStatusBtn && toggleStatusText) {
      if (trip.isOwner) {
        toggleStatusBtn.style.display = 'inline-flex';
        toggleStatusText.textContent = isCompleted ? 'Reopen Trip' : 'Complete Trip';
      } else {
        toggleStatusBtn.style.display = 'none';
      }
    }

    const deleteTripBtn = document.querySelector('#openDeleteTripBtn');
    if (deleteTripBtn) {
      deleteTripBtn.style.display = trip.isOwner ? 'inline-flex' : 'none';
    }

    // Read-only safeguards if trip is completed
    if (openAddExpenseBtn) {
      openAddExpenseBtn.disabled = isCompleted;
      openAddExpenseBtn.title = isCompleted ? 'Trip is completed (Reopen to add more expenses)' : 'Add new expense';
    }
    if (openRecordSettlementBtn) {
      openRecordSettlementBtn.disabled = isCompleted || isSettled;
      openRecordSettlementBtn.title = isCompleted ? 'Trip is completed (Read-only)' : (isSettled ? 'All member accounts are settled' : 'Record payment');
    }
  }

  function switchTripTab(tabName) {
    const tabs = [
      { name: 'summary', btn: '#tabTripSummaryBtn', panel: '#tripSummaryTab' },
      { name: 'expenses', btn: '#tabTripExpensesBtn', panel: '#tripExpensesTab' },
      { name: 'settlements', btn: '#tabTripSettlementsBtn', panel: '#tripSettlementsTab' }
    ];

    tabs.forEach(t => {
      const isCurrent = t.name === tabName;
      const btn = document.querySelector(t.btn);
      const panel = document.querySelector(t.panel);
      if (btn) {
        btn.classList.toggle('active', isCurrent);
        btn.setAttribute('aria-selected', isCurrent ? 'true' : 'false');
      }
      if (panel) {
        panel.classList.toggle('active', isCurrent);
      }
    });
  }

  /* ---------------------------------------------------- */
  /* TAB 1: Summary & Target Budgets                      */
  /* ---------------------------------------------------- */

  function renderTripSummaryTab() {
    renderMemberSummaryCards();
    renderTripCategoryReport();
    renderTripMemberSpendingReport();
    renderTripTimelineChart();
  }

  function renderMemberSummaryCards() {
    const container = document.querySelector('#tripMemberSummaryCards');
    if (!container) return;

    if (!state.activeMembers.length) {
      container.innerHTML = '<p class="empty">No members added yet.</p>';
      return;
    }

    container.innerHTML = state.activeMembers.map(member => {
      const isOwner = member.role === 'OWNER';
      const hasBudget = member.targetBudget != null;
      const budgetNum = hasBudget ? Number(member.targetBudget) : 0;
      const paidNum = Number(member.totalPaid) || 0;
      const shareNum = Number(member.totalShare) || 0;
      const netNum = Number(member.netBalance) || 0;

      let netBadgeClass = 'settled';
      let netText = `${window.money.format(0)} (Balanced)`;
      if (netNum > 0.005) {
        netBadgeClass = 'creditor';
        netText = `+${window.money.format(netNum)} (Receives)`;
      } else if (netNum < -0.005) {
        netBadgeClass = 'debtor';
        netText = `${window.money.format(netNum)} (Owes)`;
      }

      let budgetHtml = `
        <div class="budget-progress-section">
          <div class="budget-progress-header">
            <span>No Target Budget</span>
            <button type="button" class="btn-text-action" data-action="edit-budget" data-member-id="${member.id}">+ Set Target</button>
          </div>
        </div>
      `;

      if (hasBudget && budgetNum > 0) {
        const pct = Math.min(Math.round((paidNum / budgetNum) * 100), 100);
        const isOver = paidNum > budgetNum;
        const diff = Math.abs(paidNum - budgetNum);
        budgetHtml = `
          <div class="budget-progress-section">
            <div class="budget-progress-header">
              <span>Target: <strong>${window.money.format(budgetNum)}</strong></span>
              <span>${isOver ? `<span style="color:var(--danger);font-weight:700;">+${window.money.format(diff)} over</span>` : `<span style="color:var(--primary);font-weight:700;">${window.money.format(diff)} left</span>`}</span>
            </div>
            <div class="budget-progress-track">
              <div class="budget-progress-fill ${isOver ? 'over' : 'under'}" style="width: ${pct}%;"></div>
            </div>
            <div style="display:flex; justify-content:flex-end;">
              <button type="button" class="btn-text-action" data-action="edit-budget" data-member-id="${member.id}" data-budget="${budgetNum}">Edit Target</button>
            </div>
          </div>
        `;
      }

      return `
        <div class="member-summary-card">
          <div class="member-card-header">
            ${renderAvatarHtml(member.pictureUrl, member.displayName, '')}
            <div class="member-header-info">
              <div class="member-header-name-row">
                <span class="member-header-name" title="${window.escapeHtml(member.displayName)}">${window.escapeHtml(member.displayName)}</span>
                <span class="status-pill ${isOwner ? 'role-pill' : ''}" style="font-size:0.68rem; padding: 1px 6px;">${member.role}</span>
              </div>
              <span class="member-header-sub">${member.invitedEmail ? window.escapeHtml(member.invitedEmail) : 'Offline Member'}</span>
            </div>
          </div>

          <div class="member-card-balances">
            <div class="balance-item-col">
              <span class="balance-item-label">Paid Upfront</span>
              <strong class="balance-item-val" style="color:var(--primary);">${window.money.format(paidNum)}</strong>
            </div>
            <div class="balance-item-col">
              <span class="balance-item-label">Share Cost</span>
              <strong class="balance-item-val">${window.money.format(shareNum)}</strong>
            </div>
          </div>

          <div style="display:flex; justify-content:space-between; align-items:center;">
            <span style="font-size:0.75rem; color:var(--text-muted); font-weight:700; text-transform:uppercase;">Net Balance:</span>
            <span class="net-badge ${netBadgeClass}">${window.escapeHtml(netText)}</span>
          </div>

          ${budgetHtml}
        </div>
      `;
    }).join('');
  }

  function renderTripCategoryReport() {
    const container = document.querySelector('#tripCategoryReport');
    if (!container) return;

    const breakdown = state.activeSummary ? state.activeSummary.categoryBreakdown : [];
    if (!breakdown || !breakdown.length) {
      container.innerHTML = '<p class="empty">No expenses recorded yet.</p>';
      return;
    }

    container.innerHTML = breakdown.map((cat, idx) => {
      const gradient = PALETTE[idx % PALETTE.length];
      return `
        <div class="breakdown-item">
          <div class="breakdown-header">
            <span class="breakdown-name">${window.escapeHtml(cat.categoryName)}</span>
            <span class="breakdown-amount">${window.money.format(cat.totalAmount)}</span>
          </div>
          <div class="breakdown-track">
            <div class="breakdown-fill" style="width: ${cat.percentage}%; background: ${gradient};"></div>
          </div>
          <div class="breakdown-footer">
            <span>${cat.count} transaction${cat.count === 1 ? '' : 's'}</span>
            <span>${cat.percentage.toFixed(1)}%</span>
          </div>
        </div>
      `;
    }).join('');
  }

  function renderTripMemberSpendingReport() {
    const container = document.querySelector('#tripMemberSpendingReport');
    if (!container) return;

    const list = state.activeSummary ? state.activeSummary.memberSpending : [];
    if (!list || !list.length) {
      container.innerHTML = '<p class="empty">No spending data.</p>';
      return;
    }

    container.innerHTML = list.map((m, idx) => {
      const gradient = PALETTE[idx % PALETTE.length];
      return `
        <div class="breakdown-item">
          <div class="breakdown-header">
            <div style="display:flex; align-items:center; gap:6px;">
              ${renderAvatarHtml(m.pictureUrl, m.memberName, 'avatar-mini')}
              <span class="breakdown-name">${window.escapeHtml(m.memberName)}</span>
            </div>
            <span class="breakdown-amount">${window.money.format(m.totalPaid)}</span>
          </div>
          <div class="breakdown-track">
            <div class="breakdown-fill" style="width: ${m.percentage}%; background: ${gradient};"></div>
          </div>
          <div class="breakdown-footer">
            <span>Paid by member</span>
            <span>${m.percentage.toFixed(1)}%</span>
          </div>
        </div>
      `;
    }).join('');
  }

  function renderTripTimelineChart() {
    const container = document.querySelector('#tripTimelineChart');
    if (!container) return;

    const timeline = state.activeSummary ? state.activeSummary.spendingTimeline : [];
    if (!timeline || !timeline.length) {
      container.innerHTML = '<p class="empty">No timeline activity to chart.</p>';
      return;
    }

    const maxVal = Math.max(...timeline.map(d => Number(d.amount)), 1);

    container.innerHTML = `
      <div class="chart-bars-wrap">
        ${timeline.map(item => {
          const val = Number(item.amount);
          const heightPct = Math.max(Math.round((val / maxVal) * 100), 8);
          const dayLabel = window.formatDate(item.date).split(' ')[0] + ' ' + window.formatDate(item.date).split(' ')[1];

          let colorClass = 'bar-default';
          if (val > 5000) colorClass = 'bar-red';
          else if (val > 2000) colorClass = 'bar-orange';
          else if (val > 500) colorClass = 'bar-yellow';

          return `
            <div class="chart-col">
              <div class="chart-tooltip">${window.escapeHtml(window.formatDate(item.date))}: ${window.money.format(val)} (${item.count} items)</div>
              <div class="chart-bar-outer">
                <div class="chart-bar-inner ${colorClass}" style="height: ${heightPct}%;"></div>
              </div>
              <span class="chart-x-label">${dayLabel}</span>
            </div>
          `;
        }).join('')}
      </div>
    `;
  }

  /* ---------------------------------------------------- */
  /* TAB 2: Trip Expenses & Splits View                   */
  /* ---------------------------------------------------- */

  function renderTripExpensesTab() {
    populateTripExpenseFilters();
    renderTripExpenseList();
  }

  function populateTripExpenseFilters() {
    const catFilter = document.querySelector('#tripFilterCategory');
    const payerFilter = document.querySelector('#tripFilterPayer');

    if (catFilter) {
      const selected = catFilter.value;
      catFilter.innerHTML = '<option value="">All categories</option>' +
        state.activeCategories.map(c => `<option value="${c.id}">${window.escapeHtml(c.name)}</option>`).join('');
      catFilter.value = selected;
    }

    if (payerFilter) {
      const selected = payerFilter.value;
      payerFilter.innerHTML = '<option value="">All members</option>' +
        state.activeMembers.map(m => `<option value="${m.id}">${window.escapeHtml(m.displayName)}</option>`).join('');
      payerFilter.value = selected;
    }
  }

  function renderTripExpenseList() {
    const container = document.querySelector('#tripExpenseList');
    if (!container) return;

    const catFilter = document.querySelector('#tripFilterCategory');
    const payerFilter = document.querySelector('#tripFilterPayer');
    const fromFilter = document.querySelector('#tripFilterFrom');
    const toFilter = document.querySelector('#tripFilterTo');

    let filtered = state.activeExpenses;

    if (catFilter && catFilter.value) {
      filtered = filtered.filter(e => String(e.categoryId) === String(catFilter.value));
    }
    if (payerFilter && payerFilter.value) {
      filtered = filtered.filter(e => String(e.paidByMemberId) === String(payerFilter.value));
    }
    if (fromFilter && fromFilter.value) {
      filtered = filtered.filter(e => e.expenseDate >= fromFilter.value);
    }
    if (toFilter && toFilter.value) {
      filtered = filtered.filter(e => e.expenseDate <= toFilter.value);
    }

    if (!filtered.length) {
      container.innerHTML = `
        <div class="empty-state">
          <p class="empty-title">No trip expenses found</p>
          <p class="empty-desc">Click "+ Add Expense" above to record a new transaction.</p>
        </div>
      `;
      return;
    }

    container.innerHTML = filtered.map(exp => {
      const splitsCount = exp.splits ? exp.splits.length : 0;
      const totalMembersCount = state.activeMembers.length;

      return `
        <article class="trip-expense-card" data-expense-id="${exp.id}">
          <div class="expense-card-main-row">
            <div class="expense-card-left">
              <div class="expense-cat-icon">
                <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="10"/><path d="m9 12 2 2 4-4"/></svg>
              </div>
              <div class="expense-details-col">
                <span class="expense-title-text">${window.escapeHtml(exp.title || exp.categoryName)}</span>
                <div class="expense-meta-info">
                  <span class="category-badge">${window.escapeHtml(exp.categoryName)}</span>
                  <span>${window.formatDate(exp.expenseDate)}</span>
                  <span>&bull;</span>
                  <span>Paid by: <strong>${window.escapeHtml(exp.paidByMemberName)}</strong></span>
                </div>
                ${exp.note ? `<p style="font-size:0.78rem; color:var(--text-secondary); margin:4px 0 0;">${window.escapeHtml(exp.note)}</p>` : ''}
              </div>
            </div>

            <div class="expense-card-right">
              <span class="expense-amount-val">${window.money.format(exp.amount)}</span>
              <div class="expense-actions-row">
                ${exp.canEdit ? `<button type="button" class="btn-small-action" data-action="edit-trip-expense" data-id="${exp.id}">Edit</button>` : ''}
                ${exp.canDelete ? `<button type="button" class="btn-small-action delete-action" data-action="delete-trip-expense" data-id="${exp.id}">Delete</button>` : ''}
              </div>
            </div>
          </div>

          <div class="expense-card-splits-row">
            <div class="shared-with-pill">
              <svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5"><path d="M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2"/><circle cx="9" cy="7" r="4"/></svg>
              <span>Shared with ${splitsCount} of ${totalMembersCount} members (${exp.splitType === 'CUSTOM_AMOUNT' ? 'Custom' : 'Equal'})</span>
            </div>

            <div class="splits-tray">
              ${(exp.splits || []).map(s => `
                <span class="split-tray-chip">
                  ${renderAvatarHtml(s.memberPictureUrl, s.memberDisplayName, 'avatar-tiny')}
                  <span>${window.escapeHtml(s.memberDisplayName)}:</span>
                  <strong class="split-tray-amount">${window.money.format(s.shareAmount)}</strong>
                </span>
              `).join('')}
            </div>
          </div>
        </article>
      `;
    }).join('');
  }

  /* ---------------------------------------------------- */
  /* TAB 3: Settlements & Balances View                   */
  /* ---------------------------------------------------- */

  function renderTripSettlementsTab() {
    const banner = document.querySelector('#tripSettlementBanner');
    const statusTitle = document.querySelector('#tripSettlementStatusTitle');
    const statusDesc = document.querySelector('#tripSettlementStatusDesc');
    const recList = document.querySelector('#tripRecommendedTransfersList');
    const tableBody = document.querySelector('#tripBalancesTableBody');
    const historyList = document.querySelector('#tripPaymentsHistoryList');

    const settlements = state.activeSettlements;
    if (!settlements) return;

    // Status Banner
    if (banner && statusTitle && statusDesc) {
      banner.className = `settlement-banner status-${settlements.status.toLowerCase().replace('_', '-')}`;
      if (settlements.status === 'SETTLED') {
        statusTitle.textContent = 'All Balances Settled';
        statusDesc.textContent = 'Every member is balanced. No pending settlement transfers needed!';
      } else if (settlements.status === 'PARTIALLY_SETTLED') {
        statusTitle.textContent = 'Partially Settled';
        statusDesc.textContent = 'Some settlement payments recorded, but outstanding debts remain.';
      } else {
        statusTitle.textContent = 'Settlements Outstanding';
        statusDesc.textContent = 'Follow the recommended transfers below to clear outstanding balances.';
      }
    }

    // Recommended Settlements
    if (recList) {
      const recs = settlements.recommendedSettlements || [];
      if (!recs.length) {
        recList.innerHTML = '<p class="empty" style="padding:16px;">No transfers required. All accounts are settled!</p>';
      } else {
        recList.innerHTML = recs.map(r => `
          <div class="recommendation-card">
            <div class="rec-card-flow">
              <div class="rec-party rec-payer-side">
                <div class="rec-party-main">
                  ${renderAvatarHtml(r.payerPictureUrl, r.payerMemberName, 'avatar-sm')}
                  <div class="rec-party-text">
                    <span class="rec-party-name" title="${window.escapeHtml(r.payerMemberName)}">${window.escapeHtml(r.payerMemberName)}</span>
                    <span class="rec-party-role">Sender</span>
                  </div>
                </div>
                <span class="rec-badge rec-badge-owes">OWES</span>
              </div>

              <div class="rec-flow-divider">
                <div class="rec-divider-line"></div>
                <div class="rec-amount-pill">
                  <svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5"><line x1="12" y1="5" x2="12" y2="19"/><polyline points="19 12 12 19 5 12"/></svg>
                  <span>${window.money.format(r.amount)}</span>
                </div>
                <div class="rec-divider-line"></div>
              </div>

              <div class="rec-party rec-receiver-side">
                <div class="rec-party-main">
                  ${renderAvatarHtml(r.receiverPictureUrl, r.receiverMemberName, 'avatar-sm')}
                  <div class="rec-party-text">
                    <span class="rec-party-name" title="${window.escapeHtml(r.receiverMemberName)}">${window.escapeHtml(r.receiverMemberName)}</span>
                    <span class="rec-party-role">Recipient</span>
                  </div>
                </div>
                <span class="rec-badge rec-badge-receives">RECEIVES</span>
              </div>
            </div>

            <button type="button" class="rec-settle-btn" data-action="quick-settle"
                    data-payer-id="${r.payerMemberId}"
                    data-receiver-id="${r.receiverMemberId}"
                    data-amount="${r.amount}">
              <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5"><rect x="1" y="4" width="22" height="16" rx="2" ry="2"/><line x1="1" y1="10" x2="23" y2="10"/></svg>
              <span>Record Payment of ${window.money.format(r.amount)}</span>
            </button>
          </div>
        `).join('');
      }
    }

    // Balances Ledger Table
    if (tableBody) {
      const balances = settlements.balances || [];
      tableBody.innerHTML = balances.map(b => {
        const netNum = Number(b.currentNetBalance) || 0;
        let netColor = 'var(--text)';
        let netPrefix = '';
        if (netNum > 0.005) {
          netColor = '#065f46';
          netPrefix = '+';
        } else if (netNum < -0.005) {
          netColor = '#991b1b';
        }

        const displayStatus = (b.settlementStatus === 'OUTSTANDING' || b.settlementStatus === 'UNSETTLED')
          ? 'UNSETTLED'
          : b.settlementStatus;
        const statusClass = displayStatus.toLowerCase().replace('_', '-');

        return `
          <tr>
            <td>
              <div style="display:flex; align-items:center; gap:8px;">
                ${renderAvatarHtml(b.pictureUrl, b.memberName, 'avatar-mini')}
                <strong>${window.escapeHtml(b.memberName)}</strong>
              </div>
            </td>
            <td><span class="status-pill ${b.role === 'OWNER' ? 'role-pill' : ''}" style="font-size:0.7rem;">${b.role}</span></td>
            <td>${b.targetBudget != null ? window.money.format(b.targetBudget) : '—'}</td>
            <td style="color:var(--primary); font-weight:700;">${window.money.format(b.totalPaid)}</td>
            <td>${window.money.format(b.totalShare)}</td>
            <td><strong style="color:${netColor}; font-size:0.95rem;">${netPrefix}${window.money.format(netNum)}</strong></td>
            <td><span class="status-pill status-${statusClass}">${displayStatus}</span></td>
          </tr>
        `;
      }).join('');
    }

    // Payments History List
    if (historyList) {
      const history = settlements.paymentsHistory || [];
      if (!history.length) {
        historyList.innerHTML = '<p class="empty" style="padding:16px;">No settlement payments recorded yet.</p>';
      } else {
        historyList.innerHTML = history.map(p => `
          <div class="payment-history-item">
            <div class="payment-history-transfer">
              ${renderAvatarHtml(p.payerPictureUrl, p.payerMemberName, 'avatar-mini')}
              <span><strong>${window.escapeHtml(p.payerMemberName)}</strong> paid <strong>${window.escapeHtml(p.receiverMemberName)}</strong></span>
              ${p.note ? `<span style="color:var(--text-muted); font-size:0.78rem;">(${window.escapeHtml(p.note)})</span>` : ''}
            </div>
            <div class="payment-history-meta">
              <span class="payment-history-amount">${window.money.format(p.amount)}</span>
              <span class="payment-history-date">${window.formatDate(p.paymentDate)}</span>
            </div>
          </div>
        `).join('');
      }
    }
  }

  /* ---------------------------------------------------- */
  /* THE CRITICAL FLEXIBLE SPLITTING UI ENGINE            */
  /* ---------------------------------------------------- */

  function openTripExpenseModal(mode = 'create', expenseId = null) {
    state.expenseDialogMode = mode;
    state.editingExpenseId = expenseId;

    const dialog = document.querySelector('#tripExpenseDialog');
    const title = document.querySelector('#tripExpenseDialogTitle');
    const subtitle = document.querySelector('#tripExpenseDialogSubtitle');
    const form = document.querySelector('#tripExpenseForm');
    const msg = document.querySelector('#tripExpenseMessage');
    const paidBySelect = document.querySelector('#tripExpensePaidBy');
    const catSelect = document.querySelector('#tripExpenseCategory');
    const amountInput = document.querySelector('#tripExpenseAmount');
    const titleInput = document.querySelector('#tripExpenseTitle');
    const dateInput = document.querySelector('#tripExpenseDate');
    const noteInput = document.querySelector('#tripExpenseNote');

    if (!dialog || !form) return;
    form.reset();
    if (msg) msg.textContent = '';

    const isOwner = state.activeTrip && state.activeTrip.isOwner;
    const currentMember = state.activeMembers.find(m => m.isCurrentUser);

    // Populate Categories
    if (catSelect) {
      catSelect.innerHTML = '<option value="">Select category</option>' +
        state.activeCategories.map(c => `<option value="${c.id}">${window.escapeHtml(c.name)}</option>`).join('');
    }

    // Populate Payer Select
    if (paidBySelect) {
      if (!isOwner && currentMember) {
        paidBySelect.innerHTML = `<option value="${currentMember.id}">${window.escapeHtml(currentMember.displayName)} (You)</option>`;
        paidBySelect.value = currentMember.id;
        paidBySelect.disabled = true;
      } else {
        paidBySelect.disabled = false;
        paidBySelect.innerHTML = state.activeMembers.map(m =>
          `<option value="${m.id}">${window.escapeHtml(m.displayName)}${m.isCurrentUser ? ' (You)' : ''}</option>`
        ).join('');
        if (currentMember) {
          paidBySelect.value = currentMember.id;
        }
      }
    }

    if (dateInput) {
      dateInput.value = (typeof formatLocalDate === 'function') ? formatLocalDate(new Date()) : new Date().toISOString().slice(0, 10);
    }

    state.selectedMemberIds.clear();
    state.customSplitMap.clear();

    if (mode === 'create') {
      if (title) title.textContent = 'Record Trip Expense';
      if (subtitle) subtitle.textContent = 'Log a shared expense with flexible member participation.';

      // Default: SELECT ALL ACTIVE MEMBERS!
      state.activeMembers.forEach(m => state.selectedMemberIds.add(m.id));
      setSplitType('EQUAL');
    } else {
      if (title) title.textContent = 'Edit Trip Expense';
      if (subtitle) subtitle.textContent = 'Update transaction details and participant allocations.';

      const exp = state.activeExpenses.find(e => String(e.id) === String(expenseId));
      if (exp) {
        if (amountInput) amountInput.value = exp.amount;
        if (titleInput) titleInput.value = exp.title || '';
        if (catSelect) catSelect.value = exp.categoryId;
        if (dateInput) dateInput.value = exp.expenseDate;
        if (paidBySelect) {
          if (!isOwner && currentMember) {
            paidBySelect.innerHTML = `<option value="${currentMember.id}">${window.escapeHtml(currentMember.displayName)} (You)</option>`;
            paidBySelect.value = currentMember.id;
            paidBySelect.disabled = true;
          } else {
            paidBySelect.disabled = false;
            paidBySelect.innerHTML = state.activeMembers.map(m =>
              `<option value="${m.id}">${window.escapeHtml(m.displayName)}${m.isCurrentUser ? ' (You)' : ''}</option>`
            ).join('');
            paidBySelect.value = exp.paidByMemberId;
          }
        }
        if (noteInput) noteInput.value = exp.note || '';

        // Restore saved participants
        (exp.splits || []).forEach(s => {
          state.selectedMemberIds.add(s.tripMemberId);
          if (exp.splitType === 'CUSTOM_AMOUNT') {
            state.customSplitMap.set(s.tripMemberId, Number(s.shareAmount));
          }
        });

        setSplitType(exp.splitType || 'EQUAL');
      }
    }

    renderParticipantChips();
    recalculateSplitPreview();
    showModalSafe(dialog);
    if (amountInput) amountInput.focus();
  }

  function setSplitType(type) {
    state.splitType = type;
    const equalRadio = document.querySelector('#splitTypeEqual');
    const customRadio = document.querySelector('#splitTypeCustom');
    const equalLabel = document.querySelector('#toggleSplitEqualLabel');
    const customLabel = document.querySelector('#toggleSplitCustomLabel');

    if (type === 'EQUAL') {
      if (equalRadio) equalRadio.checked = true;
      if (equalLabel) equalLabel.classList.add('active');
      if (customLabel) customLabel.classList.remove('active');
    } else {
      if (customRadio) customRadio.checked = true;
      if (customLabel) customLabel.classList.add('active');
      if (equalLabel) equalLabel.classList.remove('active');
    }

    renderParticipantChips();
    recalculateSplitPreview();
  }

  function renderParticipantChips() {
    const container = document.querySelector('#expenseParticipantsContainer');
    if (!container) return;

    container.innerHTML = state.activeMembers.map(m => {
      const isSelected = state.selectedMemberIds.has(m.id);
      return `
        <div class="participant-chip ${isSelected ? 'selected' : ''}" data-member-id="${m.id}">
          ${renderAvatarHtml(m.pictureUrl, m.displayName, 'avatar-mini')}
          <div class="chip-label-col">
            <span class="chip-name">${window.escapeHtml(m.displayName)}</span>
          </div>
          <div class="chip-checkbox">
            <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="3"><polyline points="20 6 9 17 4 12"/></svg>
          </div>
        </div>
      `;
    }).join('');
  }

  function recalculateSplitPreview() {
    const amountInput = document.querySelector('#tripExpenseAmount');
    const previewSummary = document.querySelector('#splitPreviewSummaryText');
    const diffBadge = document.querySelector('#splitPreviewDifferenceBadge');
    const allocationsList = document.querySelector('#splitPreviewAllocationsList');
    const submitBtn = document.querySelector('#submitTripExpenseBtn');

    if (!previewSummary || !allocationsList) return;

    const totalAmount = Number(amountInput ? amountInput.value : 0) || 0;
    const selectedCount = state.selectedMemberIds.size;
    const totalCount = state.activeMembers.length;

    previewSummary.textContent = `Shared with ${selectedCount} of ${totalCount} members`;

    if (selectedCount === 0) {
      if (diffBadge) {
        diffBadge.className = 'split-diff-badge status-diff';
        diffBadge.textContent = 'Select at least 1 member';
      }
      allocationsList.innerHTML = '<p class="help-text" style="color:var(--danger);">Please select at least one member to share this expense.</p>';
      if (submitBtn) submitBtn.disabled = true;
      return;
    }

    if (submitBtn) submitBtn.disabled = false;

    if (state.splitType === 'EQUAL') {
      const baseShare = Math.floor((totalAmount / selectedCount) * 100) / 100;
      const remainderCents = Math.round((totalAmount - (baseShare * selectedCount)) * 100);

      if (diffBadge) {
        diffBadge.className = 'split-diff-badge status-balanced';
        diffBadge.textContent = selectedCount > 0 ? `${window.money.format(totalAmount / selectedCount)} each` : '৳0.00 each';
      }

      let memberIdx = 0;
      allocationsList.innerHTML = state.activeMembers.map(m => {
        const isSelected = state.selectedMemberIds.has(m.id);
        let share = 0;
        if (isSelected) {
          share = baseShare + (memberIdx < remainderCents ? 0.01 : 0);
          memberIdx++;
        }

        return `
          <div class="split-preview-item" style="${isSelected ? '' : 'opacity: 0.45;'}">
            <span>${window.escapeHtml(m.displayName)}:</span>
            <strong>${window.money.format(share)}</strong>
          </div>
        `;
      }).join('');
    } else {
      // CUSTOM_AMOUNT mode:
      // Show inputs for selected members
      let sumAllocated = 0;
      state.selectedMemberIds.forEach(id => {
        sumAllocated += Number(state.customSplitMap.get(id)) || 0;
      });
      sumAllocated = Math.round(sumAllocated * 100) / 100;

      const diff = Math.round((totalAmount - sumAllocated) * 100) / 100;

      if (diffBadge) {
        if (Math.abs(diff) < 0.005) {
          diffBadge.className = 'split-diff-badge status-balanced';
          diffBadge.textContent = `${window.money.format(sumAllocated)} (Balanced)`;
          if (submitBtn) submitBtn.disabled = false;
        } else if (diff > 0) {
          diffBadge.className = 'split-diff-badge status-diff';
          diffBadge.textContent = `${window.money.format(diff)} remaining`;
          if (submitBtn) submitBtn.disabled = true;
        } else {
          diffBadge.className = 'split-diff-badge status-diff';
          diffBadge.textContent = `${window.money.format(Math.abs(diff))} over-allocated`;
          if (submitBtn) submitBtn.disabled = true;
        }
      }

      allocationsList.innerHTML = state.activeMembers.map(m => {
        const isSelected = state.selectedMemberIds.has(m.id);
        const customVal = state.customSplitMap.get(m.id) != null ? state.customSplitMap.get(m.id) : '';

        return `
          <div class="split-preview-item" style="${isSelected ? '' : 'opacity: 0.45;'}">
            <span>${window.escapeHtml(m.displayName)}:</span>
            ${isSelected ? `
              <div class="custom-split-input-wrap">
                <span class="currency-prefix">৳</span>
                <input type="number" class="custom-split-input" data-custom-member="${m.id}" min="0.00" step="0.01" value="${customVal}" placeholder="0.00">
              </div>
            ` : '<span>৳0.00</span>'}
          </div>
        `;
      }).join('');
    }
  }

  /* ---------------------------------------------------- */
  /* Event Listeners Setup                                */
  /* ---------------------------------------------------- */

  function setupEventListeners() {
    // Top Action buttons
    const openCreateBtn = document.querySelector('#openCreateTripDialogBtn');
    const emptyStateCreateBtn = document.querySelector('#emptyStateCreateTripBtn');
    const backBtn = document.querySelector('#backToTripsListBtn');
    const openAddExpenseBtn = document.querySelector('#openAddTripExpenseBtn');
    const openManageMembersBtn = document.querySelector('#openManageMembersBtn');
    const openRecordSettlementBtn = document.querySelector('#openRecordSettlementBtn');
    const openEditTripBtn = document.querySelector('#openEditTripBtn');
    const toggleStatusBtn = document.querySelector('#toggleTripStatusBtn');
    const openDeleteTripBtn = document.querySelector('#openDeleteTripBtn');
    const deleteTripFromModalBtn = document.querySelector('#deleteTripFromModalBtn');

    if (openCreateBtn) openCreateBtn.addEventListener('click', () => showModalSafe(document.querySelector('#createTripDialog')));
    if (emptyStateCreateBtn) emptyStateCreateBtn.addEventListener('click', () => showModalSafe(document.querySelector('#createTripDialog')));
    if (backBtn) backBtn.addEventListener('click', backToTripsList);
    if (openAddExpenseBtn) openAddExpenseBtn.addEventListener('click', () => openTripExpenseModal('create'));
    if (openManageMembersBtn) openManageMembersBtn.addEventListener('click', openManageMembersModal);
    if (openRecordSettlementBtn) openRecordSettlementBtn.addEventListener('click', () => openRecordSettlementModal());
    if (openEditTripBtn) openEditTripBtn.addEventListener('click', openEditTripModal);
    if (toggleStatusBtn) toggleStatusBtn.addEventListener('click', handleToggleTripStatus);
    if (openDeleteTripBtn) {
      openDeleteTripBtn.addEventListener('click', () => {
        if (!state.activeTrip) return;
        handleDeleteTrip(state.activeTripId, state.activeTrip.name, true);
      });
    }
    if (deleteTripFromModalBtn) {
      deleteTripFromModalBtn.addEventListener('click', () => {
        if (!state.activeTrip) return;
        closeModalSafe(document.querySelector('#editTripDialog'));
        handleDeleteTrip(state.activeTripId, state.activeTrip.name, true);
      });
    }

    // Trips List Click (Delegation for Open Workspace & Delete Trip)
    const tripsGrid = document.querySelector('#tripsGrid');
    if (tripsGrid) {
      tripsGrid.addEventListener('click', event => {
        const addExpenseBtn = event.target.closest('[data-action="add-trip-expense"]');
        if (addExpenseBtn) {
          event.preventDefault();
          event.stopPropagation();
          openTripExpenseFromCard(addExpenseBtn.dataset.tripId);
          return;
        }

      const deleteBtn = event.target.closest('[data-action="delete-trip"]');
        if (deleteBtn) {
          event.stopPropagation();
          const tripId = Number(deleteBtn.dataset.tripId);
          const tripName = deleteBtn.dataset.tripName || 'this trip';
          handleDeleteTrip(tripId, tripName);
          return;
        }

        const openBtn = event.target.closest('[data-action="open-trip"]');
        const card = event.target.closest('.trip-card');
        const target = openBtn || card;
        if (!target) return;
        const tripId = target.dataset.tripId;
        if (tripId) openTrip(Number(tripId));
      });
    }

    // Trips Filter Tabs
    const filterTabs = document.querySelector('.trips-filter-tabs');
    if (filterTabs) {
      filterTabs.addEventListener('click', event => {
        const btn = event.target.closest('.trips-filter-btn');
        if (!btn) return;
        document.querySelectorAll('.trips-filter-btn').forEach(b => b.classList.remove('active'));
        btn.classList.add('active');
        state.tripFilter = btn.dataset.filter || 'all';
        renderTripsGrid();
      });
    }

    // Workspace Tabs
    const tabSummaryBtn = document.querySelector('#tabTripSummaryBtn');
    const tabExpensesBtn = document.querySelector('#tabTripExpensesBtn');
    const tabSettlementsBtn = document.querySelector('#tabTripSettlementsBtn');

    if (tabSummaryBtn) tabSummaryBtn.addEventListener('click', () => switchTripTab('summary'));
    if (tabExpensesBtn) tabExpensesBtn.addEventListener('click', () => switchTripTab('expenses'));
    if (tabSettlementsBtn) tabSettlementsBtn.addEventListener('click', () => switchTripTab('settlements'));

    // Create Trip Form
    const createTripForm = document.querySelector('#createTripForm');
    const cancelCreateTrip = document.querySelector('#cancelCreateTripDialog');
    if (cancelCreateTrip) cancelCreateTrip.addEventListener('click', () => closeModalSafe(document.querySelector('#createTripDialog')));
    if (createTripForm) {
      createTripForm.addEventListener('submit', async event => {
        event.preventDefault();
        const msg = document.querySelector('#createTripMessage');
        if (msg) msg.textContent = '';
        const data = Object.fromEntries(new FormData(createTripForm));
        try {
          const res = await window.apiFetch('/api/trips', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(data)
          });
          if (!res.ok) throw new Error(await window.errorMessage(res, 'Could not create trip.'));
          const created = await res.json();
          closeModalSafe(document.querySelector('#createTripDialog'));
          window.showToast('Trip Created', `"${created.name}" is ready.`, 'success');
          await loadTrips();
          openTrip(created.id);
        } catch (err) {
          if (msg) msg.textContent = err.message;
          window.showToast('Failed to Create Trip', err.message, 'error');
        }
      });
    }

    // Edit Trip Form
    const editTripForm = document.querySelector('#editTripForm');
    const cancelEditTrip = document.querySelector('#cancelEditTripDialog');
    if (cancelEditTrip) cancelEditTrip.addEventListener('click', () => closeModalSafe(document.querySelector('#editTripDialog')));
    if (editTripForm) {
      editTripForm.addEventListener('submit', async event => {
        event.preventDefault();
        const msg = document.querySelector('#editTripMessage');
        if (msg) msg.textContent = '';
        const data = Object.fromEntries(new FormData(editTripForm));
        const tripId = state.activeTripId;
        try {
          const res = await window.apiFetch(`/api/trips/${tripId}`, {
            method: 'PUT',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(data)
          });
          if (!res.ok) throw new Error(await window.errorMessage(res, 'Could not update trip.'));
          closeModalSafe(document.querySelector('#editTripDialog'));
          window.showToast('Trip Updated', 'Changes saved successfully.', 'success');
          await refreshActiveTrip();
        } catch (err) {
          if (msg) msg.textContent = err.message;
          window.showToast('Update Failed', err.message, 'error');
        }
      });
    }

    // Interactive Splitting: Chips click, Select All, Clear Selection
    const participantsContainer = document.querySelector('#expenseParticipantsContainer');
    if (participantsContainer) {
      participantsContainer.addEventListener('click', event => {
        const chip = event.target.closest('.participant-chip');
        if (!chip) return;
        const memberId = Number(chip.dataset.memberId);
        if (state.selectedMemberIds.has(memberId)) {
          state.selectedMemberIds.delete(memberId);
        } else {
          state.selectedMemberIds.add(memberId);
        }
        renderParticipantChips();
        recalculateSplitPreview();
      });
    }

    const selectAllBtn = document.querySelector('#selectAllParticipantsBtn');
    if (selectAllBtn) {
      selectAllBtn.addEventListener('click', () => {
        state.activeMembers.forEach(m => state.selectedMemberIds.add(m.id));
        renderParticipantChips();
        recalculateSplitPreview();
      });
    }

    const clearAllBtn = document.querySelector('#clearAllParticipantsBtn');
    if (clearAllBtn) {
      clearAllBtn.addEventListener('click', () => {
        state.selectedMemberIds.clear();
        renderParticipantChips();
        recalculateSplitPreview();
      });
    }

    // Amount input change triggers real-time preview
    const expenseAmountInput = document.querySelector('#tripExpenseAmount');
    if (expenseAmountInput) {
      expenseAmountInput.addEventListener('input', recalculateSplitPreview);
    }

    // Split Type Radio Toggle
    const splitEqualRadio = document.querySelector('#splitTypeEqual');
    const splitCustomRadio = document.querySelector('#splitTypeCustom');
    if (splitEqualRadio) splitEqualRadio.addEventListener('change', () => setSplitType('EQUAL'));
    if (splitCustomRadio) splitCustomRadio.addEventListener('change', () => setSplitType('CUSTOM_AMOUNT'));

    // Custom Split Input change (Delegated)
    const splitAllocationsList = document.querySelector('#splitPreviewAllocationsList');
    if (splitAllocationsList) {
      splitAllocationsList.addEventListener('input', event => {
        const input = event.target.closest('.custom-split-input');
        if (!input) return;
        const memberId = Number(input.dataset.customMember);
        const val = Number(input.value) || 0;
        state.customSplitMap.set(memberId, val);
        recalculateSplitPreview();
      });
    }

    // Trip Expense Form Submit
    const tripExpenseForm = document.querySelector('#tripExpenseForm');
    const cancelTripExpenseDialog = document.querySelector('#cancelTripExpenseDialog');
    if (cancelTripExpenseDialog) cancelTripExpenseDialog.addEventListener('click', () => closeModalSafe(document.querySelector('#tripExpenseDialog')));
    if (tripExpenseForm) {
      tripExpenseForm.addEventListener('submit', async event => {
        event.preventDefault();
        const dialog = document.querySelector('#tripExpenseDialog');
        const msg = document.querySelector('#tripExpenseMessage');
        const paidBySelect = document.querySelector('#tripExpensePaidBy');
        if (msg) msg.textContent = '';

        try {
          if (!state.selectedMemberIds || state.selectedMemberIds.size === 0) {
            if (msg) msg.textContent = 'At least one participant must be selected.';
            return;
          }

          const formData = new FormData(tripExpenseForm);
          const paidByMemberId = (paidBySelect && paidBySelect.value)
            ? Number(paidBySelect.value)
            : Number(formData.get('paidByMemberId'));

          if (!paidByMemberId || isNaN(paidByMemberId)) {
            if (msg) msg.textContent = 'Payer member is required.';
            return;
          }

          const payload = {
            paidByMemberId,
            title: (formData.get('title') || '').trim() || null,
            amount: Number(formData.get('amount')),
            categoryId: Number(formData.get('categoryId')),
            note: (formData.get('note') || '').trim() || null,
            expenseDate: formData.get('expenseDate'),
            splitType: state.splitType || 'EQUAL',
            participantMemberIds: Array.from(state.selectedMemberIds)
          };

          if (state.splitType === 'CUSTOM_AMOUNT') {
            payload.customSplits = payload.participantMemberIds.map(mId => ({
              memberId: mId,
              shareAmount: Number(state.customSplitMap.get(mId)) || 0
            }));
          }

          const isEdit = state.expenseDialogMode === 'edit' && state.editingExpenseId;
          const url = isEdit
            ? `/api/trips/${state.activeTripId}/expenses/${state.editingExpenseId}`
            : `/api/trips/${state.activeTripId}/expenses`;
          const method = isEdit ? 'PUT' : 'POST';

          const res = await window.apiFetch(url, {
            method,
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(payload)
          });
          if (!res.ok) throw new Error(await window.errorMessage(res, 'Could not save expense.'));

          closeModalSafe(dialog);
          window.showToast(isEdit ? 'Expense Updated' : 'Expense Saved', 'Transaction and split allocations recorded.', 'success');
          await refreshActiveTrip();
          await loadTrips();
        } catch (err) {
          console.error('Failed to save trip expense:', err);
          if (msg) msg.textContent = err.message;
          window.showToast('Error', err.message, 'error');
        }
      });
    }

    // Expenses List Action delegation (Edit / Delete)
    const tripExpenseList = document.querySelector('#tripExpenseList');
    if (tripExpenseList) {
      tripExpenseList.addEventListener('click', async event => {
        const target = event.target.closest('[data-action]');
        if (!target) return;
        const { action, id } = target.dataset;
        if (action === 'edit-trip-expense') {
          openTripExpenseModal('edit', Number(id));
        } else if (action === 'delete-trip-expense') {
          if (!window.confirm('Delete this trip expense and its splits?')) return;
          try {
            const res = await window.apiFetch(`/api/trips/${state.activeTripId}/expenses/${id}`, { method: 'DELETE' });
            if (!res.ok) throw new Error(await window.errorMessage(res, 'Could not delete expense.'));
            window.showToast('Expense Deleted', 'Transaction removed.', 'success');
            await refreshActiveTrip();
          } catch (err) {
            window.showToast('Error', err.message, 'error');
          }
        }
      });
    }

    // Expenses Tab Filters
    ['#tripFilterCategory', '#tripFilterPayer', '#tripFilterFrom', '#tripFilterTo'].forEach(sel => {
      const el = document.querySelector(sel);
      if (el) el.addEventListener('change', renderTripExpenseList);
    });

    // Settlements Tab Action delegation (1-Click Quick Settle)
    const recList = document.querySelector('#tripRecommendedTransfersList');
    if (recList) {
      recList.addEventListener('click', event => {
        const btn = event.target.closest('[data-action="quick-settle"]');
        if (!btn) return;
        const payerId = btn.dataset.payerId;
        const receiverId = btn.dataset.receiverId;
        const amount = btn.dataset.amount;
        openRecordSettlementModal(payerId, receiverId, amount);
      });
    }

    // Record Settlement Payment Form
    const recordSettlementForm = document.querySelector('#recordSettlementForm');
    const cancelRecordSettlement = document.querySelector('#cancelRecordSettlementDialog');
    if (cancelRecordSettlement) cancelRecordSettlement.addEventListener('click', () => closeModalSafe(document.querySelector('#recordSettlementDialog')));
    if (recordSettlementForm) {
      recordSettlementForm.addEventListener('submit', async event => {
        event.preventDefault();
        const msg = document.querySelector('#recordSettlementMessage');
        if (msg) msg.textContent = '';
        const formData = new FormData(recordSettlementForm);
        const payload = {
          payerMemberId: Number(formData.get('payerMemberId')),
          receiverMemberId: Number(formData.get('receiverMemberId')),
          amount: Number(formData.get('amount')),
          paymentDate: formData.get('paymentDate'),
          note: (formData.get('note') || '').trim() || null
        };

        try {
          const res = await window.apiFetch(`/api/trips/${state.activeTripId}/settlements/payments`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(payload)
          });
          if (!res.ok) throw new Error(await window.errorMessage(res, 'Could not record settlement payment.'));
          closeModalSafe(document.querySelector('#recordSettlementDialog'));
          window.showToast('Payment Recorded', `Payment of ${window.money.format(payload.amount)} recorded.`, 'success');
          await refreshActiveTrip();
        } catch (err) {
          if (msg) msg.textContent = err.message;
          window.showToast('Error', err.message, 'error');
        }
      });
    }

    // Member Summary delegation (Edit budget)
    const memberSummaryCards = document.querySelector('#tripMemberSummaryCards');
    if (memberSummaryCards) {
      memberSummaryCards.addEventListener('click', event => {
        const btn = event.target.closest('[data-action="edit-budget"]');
        if (!btn) return;
        const memberId = btn.dataset.memberId;
        const currentBudget = btn.dataset.budget || '';
        openEditMemberBudgetModal(memberId, currentBudget);
      });
    }

    // Edit Member Budget Form
    const editMemberBudgetForm = document.querySelector('#editMemberBudgetForm');
    const cancelEditMemberBudget = document.querySelector('#cancelEditMemberBudgetDialog');
    if (cancelEditMemberBudget) cancelEditMemberBudget.addEventListener('click', () => closeModalSafe(document.querySelector('#editMemberBudgetDialog')));
    if (editMemberBudgetForm) {
      editMemberBudgetForm.addEventListener('submit', async event => {
        event.preventDefault();
        const msg = document.querySelector('#editMemberBudgetMessage');
        if (msg) msg.textContent = '';
        const memberId = document.querySelector('#editBudgetId').value;
        const budgetVal = document.querySelector('#editBudgetValue').value;
        const member = state.activeMembers.find(m => String(m.id) === String(memberId));
        if (!member) return;

        const payload = {
          displayName: member.displayName,
          targetBudget: budgetVal ? Number(budgetVal) : null,
          role: member.role
        };

        try {
          const res = await window.apiFetch(`/api/trips/${state.activeTripId}/members/${memberId}`, {
            method: 'PUT',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(payload)
          });
          if (!res.ok) throw new Error(await window.errorMessage(res, 'Could not update target budget.'));
          closeModalSafe(document.querySelector('#editMemberBudgetDialog'));
          window.showToast('Target Budget Updated', 'Budget saved successfully.', 'success');
          await refreshActiveTrip();
        } catch (err) {
          if (msg) msg.textContent = err.message;
          window.showToast('Error', err.message, 'error');
        }
      });
    }

    // Manage Members Modal: Sub-Tabs & Actions
    setupMemberModalEvents();

    // Custom Trip Category Form
    const openAddCatBtn = document.querySelector('#openAddTripCategoryBtn');
    if (openAddCatBtn) {
      openAddCatBtn.addEventListener('click', () => {
        showModalSafe(document.querySelector('#tripCategoryDialog'));
      });
    }
    const cancelTripCatBtn = document.querySelector('#cancelTripCategoryDialog');
    if (cancelTripCatBtn) cancelTripCatBtn.addEventListener('click', () => closeModalSafe(document.querySelector('#tripCategoryDialog')));

    const tripCatForm = document.querySelector('#tripCategoryForm');
    if (tripCatForm) {
      tripCatForm.addEventListener('submit', async event => {
        event.preventDefault();
        const msg = document.querySelector('#tripCategoryMessage');
        if (msg) msg.textContent = '';
        const nameInput = document.querySelector('#tripCategoryNameInput');
        const name = (nameInput ? nameInput.value : '').trim();
        try {
          const res = await window.apiFetch(`/api/trips/${state.activeTripId}/categories`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ name })
          });
          if (!res.ok) throw new Error(await window.errorMessage(res, 'Could not add category.'));
          const created = await res.json();
          closeModalSafe(document.querySelector('#tripCategoryDialog'));
          window.showToast('Category Added', `"${created.name}" was added to this trip.`, 'success');
          await refreshActiveTrip();
          const catSelect = document.querySelector('#tripExpenseCategory');
          if (catSelect) catSelect.value = created.id;
        } catch (err) {
          if (msg) msg.textContent = err.message;
          window.showToast('Error', err.message, 'error');
        }
      });
    }

    // Check invitation token in URL
    checkInvitationUrl();
  }

  /* ---------------------------------------------------- */
  /* Manage Members Modal Sub-Tabs & Logic                */
  /* ---------------------------------------------------- */

  function openManageMembersModal() {
    renderManageMembersList();
    loadPendingInvitations();
    showModalSafe(document.querySelector('#manageMembersDialog'));
  }

  function setupMemberModalEvents() {
    const tabListBtn = document.querySelector('#tabMemberListBtn');
    const tabAddBtn = document.querySelector('#tabAddMemberBtn');
    const tabInviteBtn = document.querySelector('#tabInviteLinkBtn');
    const panelList = document.querySelector('#panelMemberList');
    const panelAdd = document.querySelector('#panelAddMember');
    const panelInvite = document.querySelector('#panelInviteLink');
    const closeBtn = document.querySelector('#closeManageMembersDialog');

    if (closeBtn) closeBtn.addEventListener('click', () => closeModalSafe(document.querySelector('#manageMembersDialog')));

    function switchMemberTab(target) {
      if (tabListBtn) tabListBtn.classList.toggle('active', target === 'list');
      if (tabAddBtn) tabAddBtn.classList.toggle('active', target === 'add');
      if (tabInviteBtn) tabInviteBtn.classList.toggle('active', target === 'invite');

      if (panelList) panelList.style.display = target === 'list' ? 'block' : 'none';
      if (panelAdd) panelAdd.style.display = target === 'add' ? 'block' : 'none';
      if (panelInvite) panelInvite.style.display = target === 'invite' ? 'block' : 'none';
    }

    if (tabListBtn) tabListBtn.addEventListener('click', () => switchMemberTab('list'));
    if (tabAddBtn) tabAddBtn.addEventListener('click', () => switchMemberTab('add'));
    if (tabInviteBtn) tabInviteBtn.addEventListener('click', () => switchMemberTab('invite'));

    // Add Direct Member Form
    const addDirectForm = document.querySelector('#addDirectMemberForm');
    if (addDirectForm) {
      addDirectForm.addEventListener('submit', async event => {
        event.preventDefault();
        const msg = document.querySelector('#addDirectMemberMessage');
        if (msg) msg.textContent = '';
        const formData = new FormData(addDirectForm);
        const payload = {
          displayName: formData.get('displayName'),
          invitedEmail: (formData.get('invitedEmail') || '').trim() || null,
          targetBudget: formData.get('targetBudget') ? Number(formData.get('targetBudget')) : null,
          role: 'MEMBER'
        };

        try {
          const res = await window.apiFetch(`/api/trips/${state.activeTripId}/members`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(payload)
          });
          if (!res.ok) throw new Error(await window.errorMessage(res, 'Could not add member.'));
          addDirectForm.reset();
          window.showToast('Member Added', `"${payload.displayName}" added to the trip.`, 'success');
          await refreshActiveTrip();
          renderManageMembersList();
          switchMemberTab('list');
        } catch (err) {
          if (msg) msg.textContent = err.message;
          window.showToast('Error', err.message, 'error');
        }
      });
    }

    // Generate Invite Link Form
    const genInviteForm = document.querySelector('#generateInviteForm');
    if (genInviteForm) {
      genInviteForm.addEventListener('submit', async event => {
        event.preventDefault();
        const msg = document.querySelector('#generateInviteMessage');
        if (msg) msg.textContent = '';
        const emailInput = document.querySelector('#inviteEmailInput');
        const invitedEmail = (emailInput ? emailInput.value : '').trim() || null;

        try {
          const res = await window.apiFetch(`/api/trips/${state.activeTripId}/invitations`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ invitedEmail })
          });
          if (!res.ok) throw new Error(await window.errorMessage(res, 'Could not generate invitation link.'));
          const invitation = await res.json();
          genInviteForm.reset();

          const linkBox = document.querySelector('#latestInviteLinkContainer');
          const linkInput = document.querySelector('#latestInviteLinkInput');
          if (linkBox && linkInput) {
            const fullUrl = `${window.location.origin}/?inviteToken=${invitation.token}`;
            linkInput.value = fullUrl;
            linkBox.style.display = 'block';
          }

          window.showToast('Invite Created', 'Invitation link generated.', 'success');
          await loadPendingInvitations();
        } catch (err) {
          if (msg) msg.textContent = err.message;
          window.showToast('Error', err.message, 'error');
        }
      });
    }

    // Copy Invite Link Button
    const copyBtn = document.querySelector('#copyInviteLinkBtn');
    if (copyBtn) {
      copyBtn.addEventListener('click', () => {
        const linkInput = document.querySelector('#latestInviteLinkInput');
        if (linkInput && linkInput.value) {
          navigator.clipboard.writeText(linkInput.value).then(() => {
            window.showToast('Link Copied', 'Invitation URL copied to clipboard!', 'success');
          }).catch(() => {
            linkInput.select();
            document.execCommand('copy');
            window.showToast('Link Copied', 'Invitation URL copied!', 'success');
          });
        }
      });
    }

    // Manage Members delegation (Remove member & Cancel invite)
    const membersListContainer = document.querySelector('#manageMembersListContainer');
    if (membersListContainer) {
      membersListContainer.addEventListener('click', async event => {
        const btn = event.target.closest('[data-action="remove-member"]');
        if (!btn) return;
        const memberId = btn.dataset.memberId;
        const memberName = btn.dataset.memberName;
        if (!window.confirm(`Are you sure you want to remove ${memberName} from this trip?`)) return;

        try {
          const res = await window.apiFetch(`/api/trips/${state.activeTripId}/members/${memberId}`, { method: 'DELETE' });
          if (!res.ok) throw new Error(await window.errorMessage(res, 'Could not remove member.'));
          window.showToast('Member Removed', `${memberName} was removed.`, 'success');
          await refreshActiveTrip();
          renderManageMembersList();
        } catch (err) {
          window.showToast('Cannot Remove Member', err.message, 'error');
        }
      });
    }

    const pendingInvitesList = document.querySelector('#pendingInvitesList');
    if (pendingInvitesList) {
      pendingInvitesList.addEventListener('click', async event => {
        const btn = event.target.closest('[data-action="cancel-invite"]');
        if (!btn) return;
        const inviteId = btn.dataset.inviteId;
        try {
          const res = await window.apiFetch(`/api/trips/${state.activeTripId}/invitations/${inviteId}`, { method: 'DELETE' });
          if (!res.ok) throw new Error(await window.errorMessage(res, 'Could not cancel invitation.'));
          window.showToast('Invitation Cancelled', 'Invite link invalidated.', 'success');
          await loadPendingInvitations();
        } catch (err) {
          window.showToast('Error', err.message, 'error');
        }
      });
    }
  }

  function renderManageMembersList() {
    const container = document.querySelector('#manageMembersListContainer');
    if (!container) return;

    const isOwner = state.activeTrip && state.activeTrip.isOwner;
    const activeList = (state.activeMembers || []).filter(m => !m.status || m.status === 'ACTIVE');

    if (!activeList.length) {
      container.innerHTML = '<p class="empty" style="padding:10px;">No active members in this trip.</p>';
      return;
    }

    container.innerHTML = activeList.map(m => `
      <div class="manage-member-item">
        <div style="display:flex; align-items:center; gap:10px;">
          ${renderAvatarHtml(m.pictureUrl, m.displayName, 'avatar-mini')}
          <div>
            <strong style="font-size:0.92rem; display:block;">${window.escapeHtml(m.displayName)}</strong>
            <span style="font-size:0.75rem; color:var(--text-muted);">${m.invitedEmail ? window.escapeHtml(m.invitedEmail) : 'Offline Participant'}</span>
          </div>
        </div>

        <div style="display:flex; align-items:center; gap:8px;">
          <span class="status-pill ${m.role === 'OWNER' ? 'role-pill' : ''}">${m.role}</span>
          ${isOwner && m.role !== 'OWNER' ? `
            <button type="button" class="btn-small-action delete-action" data-action="remove-member" data-member-id="${m.id}" data-member-name="${window.escapeHtml(m.displayName)}" title="Remove member">
              Remove
            </button>
          ` : ''}
        </div>
      </div>
    `).join('');
  }

  async function loadPendingInvitations() {
    const list = document.querySelector('#pendingInvitesList');
    if (!list || !state.activeTripId) return;

    try {
      const res = await window.apiFetch(`/api/trips/${state.activeTripId}/invitations`);
      if (!res.ok) return;
      const invites = await res.json();
      if (!invites.length) {
        list.innerHTML = '<p class="empty" style="padding:10px;">No pending invitations.</p>';
        return;
      }

      list.innerHTML = invites.map(inv => `
        <div class="pending-invite-item">
          <div>
            <span>${inv.invitedEmail ? window.escapeHtml(inv.invitedEmail) : 'Shareable Link'}</span>
            <span style="font-size:0.72rem; color:var(--text-muted); display:block;">Expires: ${window.formatDate(inv.expiresAt.slice(0, 10))}</span>
          </div>
          <button type="button" class="btn-small-action delete-action" data-action="cancel-invite" data-invite-id="${inv.id}">Cancel</button>
        </div>
      `).join('');
    } catch (err) {
      console.warn('Failed loading pending invites:', err);
    }
  }

  function openEditTripModal() {
    const trip = state.activeTrip;
    if (!trip) return;

    const dialog = document.querySelector('#editTripDialog');
    const idInput = document.querySelector('#editTripId');
    const nameInput = document.querySelector('#editTripNameInput');
    const destInput = document.querySelector('#editTripDestinationInput');
    const startInput = document.querySelector('#editTripStartDateInput');
    const endInput = document.querySelector('#editTripEndDateInput');
    const currInput = document.querySelector('#editTripCurrencyInput');
    const descInput = document.querySelector('#editTripDescriptionInput');
    const deleteModalBtn = document.querySelector('#deleteTripFromModalBtn');

    if (idInput) idInput.value = trip.id;
    if (nameInput) nameInput.value = trip.name;
    if (destInput) destInput.value = trip.destination || '';
    if (startInput) startInput.value = trip.startDate || '';
    if (endInput) endInput.value = trip.endDate || '';
    if (currInput) currInput.value = trip.currencyCode || 'BDT';
    if (descInput) descInput.value = trip.description || '';
    if (deleteModalBtn) {
      deleteModalBtn.style.display = trip.isOwner ? 'inline-flex' : 'none';
    }

    showModalSafe(dialog);
  }

  async function handleDeleteTrip(tripId, tripName, fromWorkspace = false) {
    const confirmed = window.confirm(`Are you sure you want to permanently delete "${tripName}"?\n\nThis will remove all expenses, member allocations, and recorded settlement payments in this trip. This action cannot be undone.`);
    if (!confirmed) return;

    try {
      const res = await window.apiFetch(`/api/trips/${tripId}`, { method: 'DELETE' });
      if (!res.ok) throw new Error(await window.errorMessage(res, 'Could not delete trip.'));
      window.showToast('Trip Deleted', `"${tripName}" was permanently deleted.`, 'success');

      if (fromWorkspace || state.activeTripId === tripId) {
        backToTripsList();
      }
      await loadTrips();
    } catch (err) {
      window.showToast('Delete Failed', err.message, 'error');
    }
  }

  async function handleToggleTripStatus() {
    const trip = state.activeTrip;
    if (!trip) return;

    const isCompleted = trip.status === 'COMPLETED';
    const actionName = isCompleted ? 'reopen' : 'complete';
    const confirmMsg = isCompleted
      ? 'Reopen this trip for new expenses and financial edits?'
      : 'Mark this trip completed? Financial records will become read-only.';

    if (!window.confirm(confirmMsg)) return;

    try {
      const res = await window.apiFetch(`/api/trips/${trip.id}/${actionName}`, { method: 'POST' });
      if (!res.ok) throw new Error(await window.errorMessage(res, `Could not ${actionName} trip.`));
      const updated = await res.json();
      state.activeTrip = updated;
      window.showToast('Status Updated', isCompleted ? 'Trip reopened.' : 'Trip marked completed.', 'success');
      await refreshActiveTrip();
      if (typeof loadTrips === 'function') {
        loadTrips();
      }
    } catch (err) {
      window.showToast('Error', err.message, 'error');
    }
  }

  function openEditMemberBudgetModal(memberId, currentBudget) {
    const dialog = document.querySelector('#editMemberBudgetDialog');
    const idInput = document.querySelector('#editBudgetId');
    const valInput = document.querySelector('#editBudgetValue');
    const subtitle = document.querySelector('#editMemberBudgetSubtitle');

    const member = state.activeMembers.find(m => String(m.id) === String(memberId));
    if (idInput) idInput.value = memberId;
    if (valInput) valInput.value = currentBudget || '';
    if (subtitle && member) subtitle.textContent = `Set target spending limit for ${member.displayName}`;

    showModalSafe(dialog);
    if (valInput) valInput.focus();
  }

  function openRecordSettlementModal(prePayerId = null, preReceiverId = null, preAmount = null) {
    const dialog = document.querySelector('#recordSettlementDialog');
    const payerSelect = document.querySelector('#settlementPayerSelect');
    const receiverSelect = document.querySelector('#settlementReceiverSelect');
    const amountInput = document.querySelector('#settlementAmountInput');
    const dateInput = document.querySelector('#settlementDateInput');
    const noteInput = document.querySelector('#settlementNoteInput');

    if (!dialog) return;

    // Populate members in payer and receiver dropdowns
    if (payerSelect && receiverSelect) {
      const options = state.activeMembers.map(m =>
        `<option value="${m.id}">${window.escapeHtml(m.displayName)}</option>`
      ).join('');
      payerSelect.innerHTML = options;
      receiverSelect.innerHTML = options;

      if (prePayerId) payerSelect.value = prePayerId;
      if (preReceiverId) receiverSelect.value = preReceiverId;

      // Ensure payer != receiver
      if (payerSelect.value === receiverSelect.value && state.activeMembers.length > 1) {
        receiverSelect.selectedIndex = (payerSelect.selectedIndex + 1) % state.activeMembers.length;
      }
    }

    if (amountInput) amountInput.value = preAmount || '';
    if (dateInput) dateInput.value = (typeof formatLocalDate === 'function') ? formatLocalDate(new Date()) : new Date().toISOString().slice(0, 10);
    if (noteInput) noteInput.value = '';

    showModalSafe(dialog);
    if (amountInput) amountInput.focus();
  }

  /* ---------------------------------------------------- */
  /* Public / Invite Claim URL handling                   */
  /* ---------------------------------------------------- */

  async function checkInvitationUrl() {
    const urlParams = new URLSearchParams(window.location.search);
    const token = urlParams.get('inviteToken');
    if (!token) return;

    try {
      const res = await window.apiFetch(`/api/trips/invitations/${token}`);
      if (!res.ok) return;
      const preview = await res.json();

      const dialog = document.querySelector('#invitationClaimDialog');
      const tripName = document.querySelector('#inviteTripName');
      const tripDetails = document.querySelector('#inviteTripDetails');
      const inviterName = document.querySelector('#inviteInviterName');
      const acceptBtn = document.querySelector('#acceptInviteBtn');
      const declineBtn = document.querySelector('#declineInviteBtn');

      if (tripName) tripName.textContent = preview.tripName;
      if (tripDetails) {
        tripDetails.textContent = `${preview.destination || 'Group Trip'} ${preview.startDate ? `• ${window.formatDate(preview.startDate)}` : ''}`;
      }
      if (inviterName) inviterName.textContent = `Invited by ${preview.inviterName}`;

      if (acceptBtn) {
        acceptBtn.onclick = async () => {
          const msg = document.querySelector('#claimInviteMessage');
          try {
            const claimRes = await window.apiFetch(`/api/trips/invitations/${token}/accept`, { method: 'POST' });
            if (!claimRes.ok) throw new Error(await window.errorMessage(claimRes, 'Could not accept invitation.'));
            const claimData = await claimRes.json();
            closeModalSafe(dialog);
            window.showToast('Joined Trip!', claimData.message, 'success');

            // Switch to Trip Manager tab and open trip
            window.switchMainTab('trips');
            openTrip(claimData.tripId);
          } catch (err) {
            if (msg) msg.textContent = err.message;
            window.showToast('Error', err.message, 'error');
          }
        };
      }

      if (declineBtn) {
        declineBtn.onclick = async () => {
          await window.apiFetch(`/api/trips/invitations/${token}/decline`, { method: 'POST' }).catch(() => {});
          closeModalSafe(dialog);
        };
      }

      showModalSafe(dialog);
    } catch (e) {
      console.warn('Invitation check error:', e);
    }
  }

  // Export module interface
  window.tripManager = {
    onViewActivated() {
      if (state.activeTripId) {
        refreshActiveTrip();
      } else {
        loadTrips();
      }
    },
    openTrip,
    backToTripsList,
    refreshActiveTrip
  };

  // Setup DOM listeners once document is ready
  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', setupEventListeners);
  } else {
    setupEventListeners();
  }
})();
