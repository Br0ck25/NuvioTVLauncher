package com.nuvio.tv.core.server

/** The add-on page's styles: the page, add-ons, Home layout, status, tabs. Part of [AddonWebPage], used exactly as written. */
internal const val ADDON_PAGE_STYLE = """  * {
    margin: 0;
    padding: 0;
    box-sizing: border-box;
    -webkit-tap-highlight-color: transparent;
  }
  *:focus, *:active { outline: none !important; }
  body {
    font-family: 'Inter', -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif;
    background: #000;
    color: #fff;
    min-height: 100vh;
    line-height: 1.5;
  }
  .page {
    max-width: 600px;
    margin: 0 auto;
    padding: 0 1.5rem 6rem;
  }
  .header {
    text-align: center;
    padding: 3rem 0 2.5rem;
    border-bottom: 1px solid rgba(255, 255, 255, 0.05);
    margin-bottom: 2.5rem;
  }
  .header-logo {
    height: 40px;
    width: auto;
    margin-bottom: 0.5rem;
    filter: brightness(0) invert(1);
    opacity: 0.9;
  }
  .header p {
    font-size: 0.875rem;
    font-weight: 300;
    color: rgba(255, 255, 255, 0.4);
    letter-spacing: 0.02em;
  }
  .add-section {
    margin-bottom: 2.5rem;
  }
  .add-section label {
    display: block;
    font-size: 0.75rem;
    font-weight: 500;
    color: rgba(255, 255, 255, 0.3);
    letter-spacing: 0.1em;
    text-transform: uppercase;
    margin-bottom: 0.75rem;
  }
  .add-row {
    display: flex;
    gap: 0.75rem;
  }
  .add-row input {
    flex: 1;
    background: transparent;
    border: 1px solid rgba(255, 255, 255, 0.12);
    border-radius: 100px;
    padding: 0.875rem 1.25rem;
    color: #fff;
    font-family: inherit;
    font-size: 0.9rem;
    font-weight: 400;
    transition: border-color 0.3s ease;
  }
  .add-row input:focus {
    border-color: rgba(255, 255, 255, 0.4);
  }
  .add-row input::placeholder {
    color: rgba(255, 255, 255, 0.2);
  }
  .tracking-consent {
    display: none;
    margin-top: 1rem;
    padding: 1.25rem;
    border: 1px solid rgba(255, 255, 255, 0.12);
    border-radius: 1rem;
  }
  .tracking-consent-title {
    font-size: 1rem;
    font-weight: 600;
    margin-bottom: 0.75rem;
  }
  .tracking-consent-body {
    font-size: 0.85rem;
    line-height: 1.5;
    color: rgba(255, 255, 255, 0.6);
    margin-bottom: 1rem;
  }
  .add-section .tracking-consent-check {
    display: flex;
    gap: 0.75rem;
    align-items: flex-start;
    font-size: 0.9rem;
    font-weight: 400;
    color: #fff;
    letter-spacing: normal;
    text-transform: none;
    margin-bottom: 1rem;
    cursor: pointer;
  }
  .tracking-consent-check input {
    width: 1.1rem;
    height: 1.1rem;
    margin-top: 0.15rem;
    flex-shrink: 0;
  }
  .tracking-consent-actions {
    display: flex;
    gap: 0.75rem;
    justify-content: flex-end;
  }
  .tracking-consent-actions .btn:disabled {
    opacity: 0.35;
    cursor: not-allowed;
    background: transparent;
    color: #fff;
    border-color: rgba(255, 255, 255, 0.2);
  }
  .add-error {
    color: rgba(207, 102, 121, 0.9);
    font-size: 0.8rem;
    margin-top: 0.75rem;
    display: none;
    padding-left: 1.25rem;
  }
  .btn {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    gap: 0.5rem;
    background: transparent;
    border: 1px solid rgba(255, 255, 255, 0.2);
    border-radius: 100px;
    padding: 0.875rem 1.5rem;
    color: #fff;
    font-family: inherit;
    font-size: 0.875rem;
    font-weight: 500;
    cursor: pointer;
    transition: all 0.3s ease;
    white-space: nowrap;
    -webkit-tap-highlight-color: transparent;
  }
  .btn:hover {
    background: #fff;
    color: #000;
    border-color: #fff;
  }
  .btn:active { transform: scale(0.97); }
  .btn-save {
    width: 100%;
    padding: 1rem;
    font-size: 0.95rem;
    font-weight: 600;
    margin-top: 2rem;
  }
  .btn-save:disabled {
    opacity: 0.2;
    cursor: not-allowed;
    pointer-events: none;
  }
  .btn-remove {
    border-color: rgba(207, 102, 121, 0.3);
    color: rgba(207, 102, 121, 0.8);
    padding: 0.5rem 1rem;
    font-size: 0.75rem;
  }
  .btn-remove:hover {
    background: rgba(207, 102, 121, 0.15);
    border-color: rgba(207, 102, 121, 0.5);
    color: #CF6679;
  }
  .btn-toggle {
    padding: 0.5rem 1rem;
    font-size: 0.75rem;
    border-color: rgba(255, 255, 255, 0.2);
    color: rgba(255, 255, 255, 0.85);
  }
  .btn-toggle:hover {
    background: rgba(255, 255, 255, 0.08);
    color: #fff;
    border-color: rgba(255, 255, 255, 0.35);
  }
  .btn-toggle.disabled {
    border-color: rgba(207, 102, 121, 0.35);
    color: rgba(207, 102, 121, 0.95);
  }
  .btn-toggle.disabled:hover {
    background: rgba(207, 102, 121, 0.15);
    border-color: rgba(207, 102, 121, 0.55);
    color: #CF6679;
  }
  .section-label {
    font-size: 0.75rem;
    font-weight: 500;
    color: rgba(255, 255, 255, 0.3);
    letter-spacing: 0.1em;
    text-transform: uppercase;
    margin-bottom: 1rem;
  }
  .addon-list {
    list-style: none;
  }
  .addon-item {
    border-top: 1px solid rgba(255, 255, 255, 0.06);
    padding: 1rem 0;
    display: flex;
    align-items: center;
    gap: 0.75rem;
  }
  .addon-item:last-child {
    border-bottom: 1px solid rgba(255, 255, 255, 0.06);
  }
  .addon-order {
    display: grid;
    grid-template-columns: 1fr 1fr;
    gap: 0.2rem;
    flex-shrink: 0;
  }
  .btn-order {
    display: flex;
    align-items: center;
    justify-content: center;
    width: 28px;
    height: 28px;
    background: transparent;
    border: 1px solid rgba(255, 255, 255, 0.1);
    border-radius: 6px;
    color: rgba(255, 255, 255, 0.4);
    font-size: 0.7rem;
    cursor: pointer;
    transition: all 0.2s ease;
    padding: 0;
    -webkit-tap-highlight-color: transparent;
  }
  .btn-order:hover {
    background: rgba(255, 255, 255, 0.08);
    border-color: rgba(255, 255, 255, 0.25);
    color: #fff;
  }
  .btn-order:active {
    transform: scale(0.9);
  }
  .btn-order:disabled {
    opacity: 0.15;
    cursor: not-allowed;
    pointer-events: none;
  }
  .addon-info {
    flex: 1;
    min-width: 0;
  }
  .addon-name {
    font-size: 0.95rem;
    font-weight: 600;
    letter-spacing: -0.01em;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }
  .addon-url {
    font-size: 0.75rem;
    color: rgba(255, 255, 255, 0.25);
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
    margin-top: 0.15rem;
  }
  .addon-desc {
    font-size: 0.8rem;
    color: rgba(255, 255, 255, 0.4);
    margin-top: 0.15rem;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }
  .addon-actions {
    flex-shrink: 0;
    display: flex;
    align-items: center;
    gap: 0.5rem;
  }
  .badge-new {
    display: inline-block;
    font-size: 0.6rem;
    font-weight: 700;
    letter-spacing: 0.05em;
    text-transform: uppercase;
    color: #000;
    background: #fff;
    padding: 0.15rem 0.4rem;
    border-radius: 100px;
    margin-left: 0.5rem;
    vertical-align: middle;
  }
  .empty-state {
    text-align: center;
    color: rgba(255, 255, 255, 0.2);
    padding: 3rem 0;
    font-size: 0.875rem;
    font-weight: 300;
    display: none;
  }
  .section-block {
    margin-top: 2rem;
  }
  .catalog-info {
    flex: 1;
    min-width: 0;
  }
  .catalog-name {
    font-size: 0.95rem;
    font-weight: 600;
    letter-spacing: -0.01em;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }
  .catalog-meta {
    font-size: 0.75rem;
    color: rgba(255, 255, 255, 0.35);
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
    margin-top: 0.15rem;
  }
  .badge-disabled {
    display: inline-block;
    font-size: 0.6rem;
    font-weight: 700;
    letter-spacing: 0.05em;
    text-transform: uppercase;
    color: rgba(207, 102, 121, 0.95);
    border: 1px solid rgba(207, 102, 121, 0.35);
    padding: 0.12rem 0.45rem;
    border-radius: 100px;
    margin-left: 0.5rem;
    vertical-align: middle;
  }
  .badge-collection {
    display: inline-block;
    font-size: 0.6rem;
    font-weight: 700;
    letter-spacing: 0.05em;
    text-transform: uppercase;
    color: rgba(130, 170, 255, 0.95);
    border: 1px solid rgba(130, 170, 255, 0.35);
    padding: 0.12rem 0.45rem;
    border-radius: 100px;
    margin-left: 0.5rem;
    vertical-align: middle;
  }
  .status-overlay {
    position: fixed;
    top: 0;
    left: 0;
    width: 100%;
    height: 100%;
    background: rgba(0, 0, 0, 0.92);
    backdrop-filter: blur(20px);
    -webkit-backdrop-filter: blur(20px);
    z-index: 500;
    display: flex;
    align-items: center;
    justify-content: center;
    opacity: 0;
    visibility: hidden;
    transition: all 0.3s ease;
  }
  .status-overlay.visible {
    opacity: 1;
    visibility: visible;
  }
  .status-content {
    text-align: center;
    max-width: 340px;
    padding: 2rem;
  }
  .status-icon {
    margin-bottom: 1.5rem;
  }
  .spinner {
    width: 40px;
    height: 40px;
    border: 2px solid rgba(255, 255, 255, 0.1);
    border-top-color: #fff;
    border-radius: 50%;
    animation: spin 0.8s linear infinite;
    margin: 0 auto;
  }
  @keyframes spin { to { transform: rotate(360deg); } }
  .status-title {
    font-size: 1.25rem;
    font-weight: 700;
    letter-spacing: -0.02em;
    margin-bottom: 0.5rem;
  }
  .status-message {
    font-size: 0.875rem;
    font-weight: 300;
    color: rgba(255, 255, 255, 0.4);
    line-height: 1.6;
  }
  .status-success .status-title { color: #fff; }
  .status-rejected .status-title { color: rgba(207, 102, 121, 0.9); }
  .status-error .status-title { color: rgba(207, 102, 121, 0.9); }
  .status-dismiss {
    margin-top: 1.5rem;
  }
  .status-svg {
    width: 40px;
    height: 40px;
    margin: 0 auto;
  }
  .status-svg svg {
    width: 40px;
    height: 40px;
  }
  .connection-bar {
    position: fixed;
    top: 0;
    left: 0;
    right: 0;
    background: rgba(207, 102, 121, 0.15);
    border-bottom: 1px solid rgba(207, 102, 121, 0.3);
    padding: 0.75rem 1.5rem;
    text-align: center;
    font-size: 0.8rem;
    font-weight: 500;
    color: rgba(207, 102, 121, 0.9);
    z-index: 600;
    display: none;
  }
  .connection-bar.visible {
    display: block;
  }
  .tabs {
    display: flex;
    gap: 0;
    margin-bottom: 2.5rem;
     position: sticky;
     top: 0;
     z-index: 40;
     background: rgba(6, 8, 14, 0.92);
     backdrop-filter: blur(18px);
    border-bottom: 1px solid rgba(255, 255, 255, 0.08);
  }
  .tab {
    flex: 1;
    background: transparent;
    border: none;
    border-bottom: 2px solid transparent;
    color: rgba(255, 255, 255, 0.35);
    font-family: inherit;
    font-size: 0.85rem;
    font-weight: 500;
    padding: 0.875rem 0.5rem;
    cursor: pointer;
    transition: all 0.2s ease;
    text-align: center;
    -webkit-tap-highlight-color: transparent;
  }
  .tab:hover { color: rgba(255, 255, 255, 0.6); }
  .tab.active {
    color: #fff;
    border-bottom-color: #fff;
  }
  .tab-content { display: none; }
  .tab-content.active { display: block; }"""
