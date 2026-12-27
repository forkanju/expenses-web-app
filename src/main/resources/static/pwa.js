(() => {
  'use strict';

  const DISMISS_KEY = 'financeHubPwaInstallDismissed';
  let deferredInstallPrompt = null;
  let bannerEl = null;

  function isStandaloneMode() {
    return window.matchMedia('(display-mode: standalone)').matches || window.navigator.standalone === true;
  }

  function injectStyles() {
    if (document.getElementById('pwa-install-styles')) {
      return;
    }
    const style = document.createElement('style');
    style.id = 'pwa-install-styles';
    style.textContent = `
      .pwa-install-banner {
        position: fixed;
        right: 16px;
        bottom: 16px;
        z-index: 9999;
        display: flex;
        align-items: center;
        gap: 12px;
        max-width: calc(100vw - 32px);
        padding: 12px 14px;
        border-radius: 16px;
        background: #ffffff;
        color: #152238;
        border: 1px solid #dce4ed;
        box-shadow: 0 16px 36px -10px rgba(15, 23, 42, 0.22);
        font-family: 'Plus Jakarta Sans', system-ui, -apple-system, sans-serif;
        animation: pwaSlideUp 0.25s ease-out;
      }
      @keyframes pwaSlideUp {
        from { opacity: 0; transform: translateY(12px); }
        to { opacity: 1; transform: translateY(0); }
      }
      .pwa-install-icon {
        width: 40px;
        height: 40px;
        border-radius: 10px;
        flex-shrink: 0;
      }
      .pwa-install-text {
        display: flex;
        flex-direction: column;
        gap: 2px;
        min-width: 0;
      }
      .pwa-install-title {
        font-size: 0.88rem;
        font-weight: 700;
        color: #0f172a;
      }
      .pwa-install-subtitle {
        font-size: 0.76rem;
        color: #64748b;
      }
      .pwa-install-actions {
        display: flex;
        align-items: center;
        gap: 6px;
        margin-left: 4px;
      }
      .pwa-install-btn {
        border: none;
        border-radius: 10px;
        padding: 8px 14px;
        background: linear-gradient(135deg, #087F78 0%, #10A596 100%);
        color: #ffffff;
        font-family: inherit;
        font-size: 0.82rem;
        font-weight: 600;
        cursor: pointer;
        white-space: nowrap;
      }
      .pwa-install-btn:hover {
        filter: brightness(0.95);
      }
      .pwa-install-close {
        border: none;
        background: transparent;
        color: #64748b;
        width: 28px;
        height: 28px;
        border-radius: 8px;
        font-size: 1.1rem;
        line-height: 1;
        cursor: pointer;
        display: inline-flex;
        align-items: center;
        justify-content: center;
      }
      .pwa-install-close:hover {
        background: #f1f5f9;
        color: #0f172a;
      }
      @media (max-width: 520px) {
        .pwa-install-banner {
          left: 16px;
          right: 16px;
          bottom: 14px;
        }
        .pwa-install-text {
          flex: 1;
        }
      }
    `;
    document.head.appendChild(style);
  }

  function hideInstallBanner() {
    if (bannerEl && bannerEl.parentNode) {
      bannerEl.parentNode.removeChild(bannerEl);
    }
    bannerEl = null;
  }

  function showInstallBanner() {
    if (bannerEl || !deferredInstallPrompt || isStandaloneMode()) {
      return;
    }
    try {
      if (sessionStorage.getItem(DISMISS_KEY) === '1') {
        return;
      }
    } catch (_) {}

    injectStyles();

    const banner = document.createElement('div');
    banner.className = 'pwa-install-banner';
    banner.setAttribute('role', 'region');
    banner.setAttribute('aria-label', 'Install Finance Hub App');
    banner.innerHTML = `
      <img class="pwa-install-icon" src="/icons/icon-192.png" alt="Finance Hub" width="40" height="40">
      <div class="pwa-install-text">
        <span class="pwa-install-title">Install Finance Hub</span>
        <span class="pwa-install-subtitle">Add to your home screen for quick access</span>
      </div>
      <div class="pwa-install-actions">
        <button type="button" class="pwa-install-btn" id="pwaInstallActionBtn">Install</button>
        <button type="button" class="pwa-install-close" id="pwaInstallDismissBtn" aria-label="Dismiss">&times;</button>
      </div>
    `;

    document.body.appendChild(banner);
    bannerEl = banner;

    const installBtn = banner.querySelector('#pwaInstallActionBtn');
    const dismissBtn = banner.querySelector('#pwaInstallDismissBtn');

    installBtn.addEventListener('click', async () => {
      if (!deferredInstallPrompt) {
        hideInstallBanner();
        return;
      }
      installBtn.disabled = true;
      deferredInstallPrompt.prompt();
      try {
        await deferredInstallPrompt.userChoice;
      } finally {
        deferredInstallPrompt = null;
        hideInstallBanner();
      }
    });

    dismissBtn.addEventListener('click', () => {
      try {
        sessionStorage.setItem(DISMISS_KEY, '1');
      } catch (_) {}
      hideInstallBanner();
    });
  }

  // Register Service Worker
  if ('serviceWorker' in navigator) {
    window.addEventListener('load', () => {
      navigator.serviceWorker.register('/sw.js', { scope: '/' }).catch((err) => {
        console.warn('Service worker registration failed:', err);
      });
    });
  }

  // Capture browser install prompt
  window.addEventListener('beforeinstallprompt', (event) => {
    event.preventDefault();
    deferredInstallPrompt = event;
    showInstallBanner();
  });

  window.addEventListener('appinstalled', () => {
    deferredInstallPrompt = null;
    hideInstallBanner();
  });
})();
