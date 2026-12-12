import { useEffect, useRef } from 'react';
import { App as CapacitorApp } from '@capacitor/app';
import { Capacitor } from '@capacitor/core';
import type { InputMode } from '../types/media';

interface DpadOptions {
  inputMode: InputMode;
  onBack?: () => void;
  onMediaPlayPause?: () => void;
  onMediaNext?: () => void;
  onMediaPrev?: () => void;
  activeScopeKey?: string;
}

function getActiveScopeRoot(): HTMLElement {
  const modals = Array.from(document.querySelectorAll<HTMLElement>('[data-tv-modal="true"]'));
  for (let i = modals.length - 1; i >= 0; i--) {
    const m = modals[i];
    const r = m.getBoundingClientRect();
    if (r.width > 0 && r.height > 0) return m;
  }
  return document.body;
}

function getVisibleFocusables(root: HTMLElement): HTMLElement[] {
  return Array.from(root.querySelectorAll<HTMLElement>('.tv-focusable:not([disabled])')).filter(
    (el) => {
      const rect = el.getBoundingClientRect();
      return rect.width > 0 && rect.height > 0 && el.offsetParent !== null;
    }
  );
}

function pickBestSpatialCandidate(
  current: HTMLElement,
  candidates: HTMLElement[],
  key: 'ArrowUp' | 'ArrowDown' | 'ArrowLeft' | 'ArrowRight'
): HTMLElement | null {
  const curRect = current.getBoundingClientRect();
  const curX = curRect.left + curRect.width / 2;
  const curY = curRect.top + curRect.height / 2;

  let best: HTMLElement | null = null;
  let bestScore = Number.POSITIVE_INFINITY;

  for (const candidate of candidates) {
    if (candidate === current) continue;
    const r = candidate.getBoundingClientRect();
    const cx = r.left + r.width / 2;
    const cy = r.top + r.height / 2;
    const dx = cx - curX;
    const dy = cy - curY;

    let valid = false;
    let primary = 0;
    let secondary = 0;
    let overlapBonus = 0;

    if (key === 'ArrowRight' && dx > 8) {
      valid = true;
      primary = dx;
      secondary = Math.abs(dy) * 3.0;
      const yOverlap = Math.max(0, Math.min(curRect.bottom, r.bottom) - Math.max(curRect.top, r.top));
      if (yOverlap > 4) overlapBonus = -50;
    } else if (key === 'ArrowLeft' && dx < -8) {
      valid = true;
      primary = -dx;
      secondary = Math.abs(dy) * 3.0;
      const yOverlap = Math.max(0, Math.min(curRect.bottom, r.bottom) - Math.max(curRect.top, r.top));
      if (yOverlap > 4) overlapBonus = -50;
    } else if (key === 'ArrowDown' && dy > 8) {
      valid = true;
      // Band-first vertical priority prevents skipping the very next row (e.g. Hero CTA)
      primary = dy * 2.8;
      secondary = Math.abs(dx) * 0.65;
      const xOverlap = Math.max(0, Math.min(curRect.right, r.right) - Math.max(curRect.left, r.left));
      if (xOverlap > 4) overlapBonus = -40;
    } else if (key === 'ArrowUp' && dy < -8) {
      valid = true;
      primary = -dy * 2.8;
      secondary = Math.abs(dx) * 0.65;
      const xOverlap = Math.max(0, Math.min(curRect.right, r.right) - Math.max(curRect.left, r.left));
      if (xOverlap > 4) overlapBonus = -40;
    }

    if (!valid) continue;

    const score = primary + secondary + overlapBonus;
    if (score < bestScore) {
      bestScore = score;
      best = candidate;
    }
  }

  return best;
}

export function useTvDpadNavigation({
  inputMode,
  onBack,
  onMediaPlayPause,
  onMediaNext,
  onMediaPrev,
  activeScopeKey,
}: DpadOptions) {
  const wasModalOpenRef = useRef(false);
  const savedPageFocusRef = useRef<HTMLElement | null>(null);

  useEffect(() => {
    if (!Capacitor.isNativePlatform()) return;

    let active = true;
    let backListener: { remove: () => Promise<void> } | undefined;

    void CapacitorApp.addListener('backButton', () => {
      onBack?.();
    }).then((listener) => {
      if (active) {
        backListener = listener;
      } else {
        void listener.remove();
      }
    }).catch(() => {
      // The browser key handler remains available if the native listener is unavailable.
    });

    return () => {
      active = false;
      void backListener?.remove();
    };
  }, [onBack]);

  // Save page focus when a modal opens; focus modal autofocus target; restore page focus only when modal closes
  useEffect(() => {
    const root = getActiveScopeRoot();
    const isModal = root !== document.body;

    if (isModal && !wasModalOpenRef.current) {
      const activeEl = document.activeElement as HTMLElement | null;
      if (activeEl && !activeEl.closest('[data-tv-modal="true"]')) {
        savedPageFocusRef.current = activeEl;
      }
    }

    const timer = window.setTimeout(() => {
      const currentRoot = getActiveScopeRoot();
      if (currentRoot !== document.body) {
        const preferred = currentRoot.querySelector<HTMLElement>(
          '[data-tv-autofocus="true"]:not([disabled])'
        );
        const target = preferred || getVisibleFocusables(currentRoot)[0];
        target?.focus({ preventScroll: true });
      } else if (wasModalOpenRef.current) {
        const saved = savedPageFocusRef.current;
        savedPageFocusRef.current = null;
        if (saved && document.body.contains(saved)) {
          saved.focus({ preventScroll: true });
        } else if (inputMode === 'tv') {
          const activeNav = document.querySelector<HTMLElement>('[data-tv-active="true"]');
          (activeNav || getVisibleFocusables(document.body)[0])?.focus({ preventScroll: true });
        }
      } else if (
        inputMode === 'tv' &&
        (!document.activeElement || document.activeElement === document.body)
      ) {
        const activeNav = document.querySelector<HTMLElement>('[data-tv-active="true"]');
        (activeNav || getVisibleFocusables(document.body)[0])?.focus({ preventScroll: true });
      }

      wasModalOpenRef.current = currentRoot !== document.body;
    }, 65);

    return () => window.clearTimeout(timer);
  }, [activeScopeKey, inputMode]);

  useEffect(() => {
    const handleKeyDown = (e: KeyboardEvent) => {
      const target = e.target as HTMLElement | null;
      const isTextTyping = Boolean(
        target &&
          ((target.tagName === 'INPUT' &&
            !['range', 'button', 'submit', 'checkbox', 'radio'].includes(
              (target as HTMLInputElement).type
            )) ||
            target.tagName === 'TEXTAREA' ||
            target.isContentEditable)
      );

      // Android TV / Fire TV / Tizen / Browser Back keys
      const isBackKey =
        e.key === 'Escape' ||
        e.key === 'BrowserBack' ||
        e.key === 'GoBack' ||
        e.key === 'Back' ||
        e.key === 'XF86Back' ||
        (e.key === 'Backspace' && !isTextTyping) ||
        e.keyCode === 4 ||
        e.keyCode === 10009;

      if (isBackKey) {
        if (onBack) {
          e.preventDefault();
          onBack();
        }
        return;
      }

      // Quick Menu Jump (Home / Menu / ContextMenu) -> focuses active top navigation tab
      if (e.key === 'Home' || e.key === 'ContextMenu' || e.key === 'Menu') {
        const scopeRoot = getActiveScopeRoot();
        if (scopeRoot === document.body) {
          const activeTabBtn = document.querySelector<HTMLElement>(
            '[data-tv-group="topnav"] [data-tv-active="true"], [data-tv-group="topnav"] .tv-focusable'
          );
          if (activeTabBtn) {
            e.preventDefault();
            activeTabBtn.focus({ preventScroll: true });
            activeTabBtn.scrollIntoView({ behavior: 'smooth', block: 'nearest', inline: 'center' });
            return;
          }
        }
      }

      // Media hardware remote keys
      if (e.key === 'MediaPlayPause' && onMediaPlayPause) {
        e.preventDefault();
        onMediaPlayPause();
        return;
      }
      if (e.key === 'MediaTrackNext' && onMediaNext) {
        e.preventDefault();
        onMediaNext();
        return;
      }
      if (e.key === 'MediaTrackPrevious' && onMediaPrev) {
        e.preventDefault();
        onMediaPrev();
        return;
      }

      if (isTextTyping && target) {
        // Allow Up/Down (and Right at end of input) so D-Pad never gets trapped inside search boxes
        if (e.key === 'ArrowDown' || e.key === 'ArrowUp') {
          const scopeRoot = getActiveScopeRoot();
          const focusables = getVisibleFocusables(scopeRoot);
          const candidate = pickBestSpatialCandidate(target, focusables, e.key);
          if (candidate) {
            e.preventDefault();
            candidate.focus({ preventScroll: true });
            candidate.scrollIntoView({ behavior: 'smooth', block: 'nearest', inline: 'center' });
          }
        } else if (e.key === 'ArrowRight' && target.tagName === 'INPUT') {
          const inp = target as HTMLInputElement;
          const atEnd =
            inp.selectionStart === null || inp.selectionStart >= (inp.value?.length || 0);
          if (atEnd) {
            const scopeRoot = getActiveScopeRoot();
            const focusables = getVisibleFocusables(scopeRoot);
            const rightCandidate = pickBestSpatialCandidate(target, focusables, 'ArrowRight');
            if (rightCandidate) {
              e.preventDefault();
              rightCandidate.focus({ preventScroll: true });
            }
          }
        }
        return;
      }

      // Android TV OK / DPAD_CENTER (23) / Enter (66, 13) / Select / Space
      const isOkKey =
        e.key === 'Enter' ||
        e.key === 'NumpadEnter' ||
        e.key === 'Select' ||
        e.key === ' ' ||
        e.keyCode === 23 ||
        e.keyCode === 66;

      if (isOkKey) {
        if (
          target &&
          target.classList.contains('tv-focusable') &&
          target.tagName !== 'SELECT' &&
          target.tagName !== 'INPUT'
        ) {
          if (target.tagName === 'A' && (e.key === 'Select' || e.keyCode === 23)) {
            e.preventDefault();
            target.click();
            return;
          }
          if (target.tagName !== 'A') {
            e.preventDefault();
            target.click();
            return;
          }
        }
      }

      if (
        e.key !== 'ArrowUp' &&
        e.key !== 'ArrowDown' &&
        e.key !== 'ArrowLeft' &&
        e.key !== 'ArrowRight'
      ) {
        return;
      }

      const scopeRoot = getActiveScopeRoot();
      const focusables = getVisibleFocusables(scopeRoot);
      if (focusables.length === 0) return;

      const active = document.activeElement as HTMLElement | null;
      const current = active && focusables.includes(active) ? active : null;

      if (!current) {
        e.preventDefault();
        const preferred =
          scopeRoot.querySelector<HTMLElement>('[data-tv-active="true"]') || focusables[0];
        preferred.focus({ preventScroll: false });
        return;
      }

      let best: HTMLElement | null = null;

      // Keep horizontal Left/Right navigation locked inside dedicated horizontal rows/menus first
      const rowParent = current.closest<HTMLElement>('[data-tv-row="true"]');
      if (rowParent && (e.key === 'ArrowLeft' || e.key === 'ArrowRight')) {
        const rowCandidates = getVisibleFocusables(rowParent);
        best = pickBestSpatialCandidate(current, rowCandidates, e.key);
        if (!best) {
          const groupParent = current.closest<HTMLElement>('[data-tv-group]');
          if (groupParent) {
            const groupCandidates = getVisibleFocusables(groupParent);
            best = pickBestSpatialCandidate(current, groupCandidates, e.key);
          }
        }
      }

      // When pressing ArrowDown from inside topnav, force target to main content outside topnav
      if (!best && e.key === 'ArrowDown') {
        const topNav = current.closest<HTMLElement>('[data-tv-group="topnav"]');
        if (topNav) {
          const contentCandidates = focusables.filter((el) => !topNav.contains(el));
          best = pickBestSpatialCandidate(current, contentCandidates, 'ArrowDown');
        }
      }

      // Generic spatial navigation within active modal/page scope
      if (!best) {
        best = pickBestSpatialCandidate(current, focusables, e.key);
      }

      // Snap back to active topnav tab if pressing ArrowUp near the top of main page
      if (!best && e.key === 'ArrowUp' && scopeRoot === document.body) {
        const topNav = document.querySelector<HTMLElement>('[data-tv-group="topnav"]');
        if (topNav && !topNav.contains(current)) {
          best =
            topNav.querySelector<HTMLElement>('[data-tv-active="true"]:not([disabled])') ||
            getVisibleFocusables(topNav)[0] ||
            null;
        }
      }

      if (best) {
        e.preventDefault();
        best.focus({ preventScroll: true });
        best.scrollIntoView({
          behavior: 'smooth',
          block: 'nearest',
          inline: 'center',
        });
      }
    };

    window.addEventListener('keydown', handleKeyDown);
    return () => window.removeEventListener('keydown', handleKeyDown);
  }, [inputMode, onBack, onMediaPlayPause, onMediaNext, onMediaPrev]);
}
