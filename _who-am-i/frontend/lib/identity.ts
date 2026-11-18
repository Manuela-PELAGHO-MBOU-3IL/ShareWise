// Simplified identity ("Who am I?"): for each group, the browser remembers which member you are.
// There is no login yet; the chosen member id is sent to the backend in the X-Member-Id header.
import { useSyncExternalStore } from "react";

const CHANGE_EVENT = "sharewise:identity-change";

const storageKey = (groupId: string) => `sharewise.me.${groupId}`;

function readMyMemberId(groupId: string): string | null {
  try {
    return window.localStorage.getItem(storageKey(groupId));
  } catch {
    return null;
  }
}

export function rememberMe(groupId: string, memberId: string) {
  try {
    window.localStorage.setItem(storageKey(groupId), memberId);
  } catch {
    // Storage can be blocked (private mode); the choice then only lasts until reload.
  }
  window.dispatchEvent(new Event(CHANGE_EVENT));
}

export function forgetMe(groupId: string) {
  try {
    window.localStorage.removeItem(storageKey(groupId));
  } catch {
    // Nothing to forget if storage is blocked.
  }
  window.dispatchEvent(new Event(CHANGE_EVENT));
}

function subscribe(onChange: () => void) {
  window.addEventListener(CHANGE_EVENT, onChange);
  window.addEventListener("storage", onChange); // changes made in another tab
  return () => {
    window.removeEventListener(CHANGE_EVENT, onChange);
    window.removeEventListener("storage", onChange);
  };
}

// React hook: the member id chosen for this group, or null if none yet.
export function useMyMemberId(groupId: string): string | null {
  return useSyncExternalStore(
    subscribe,
    () => readMyMemberId(groupId),
    () => null,
  );
}
