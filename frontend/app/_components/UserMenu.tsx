"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { Account, fetchMe, logout } from "@/lib/auth";

// Logged-in user in the top bar: name, link to the account page and logout.
export default function UserMenu() {
  const [account, setAccount] = useState<Account | null>(null);

  useEffect(() => {
    fetchMe()
      .then(setAccount)
      .catch(() => setAccount(null)); // a 401 already redirects to the login page
  }, []);

  async function handleLogout() {
    await logout();
    window.location.assign("/login");
  }

  if (!account) {
    return <span className="h-9 w-40 rounded-full bg-(--sw-mint) motion-safe:animate-pulse" aria-hidden="true" />;
  }

  return (
    <div className="flex items-center gap-2">
      <Link
        href="/account"
        className="flex items-center gap-2.5 rounded-full py-1 pl-1 pr-3 hover:bg-(--sw-mint) focus-visible:outline-2 focus-visible:outline-(--sw-forest)"
      >
        <span className="inline-flex h-8 w-8 items-center justify-center rounded-full bg-(--sw-forest) text-xs font-bold text-white">
          {account.displayName.slice(0, 2).toUpperCase()}
        </span>
        <span className="hidden text-left leading-tight sm:block">
          <span className="block text-sm font-semibold text-(--sw-ink)">{account.displayName}</span>
          <span className="block text-xs text-(--sw-muted)">{account.email}</span>
        </span>
      </Link>
      <button
        type="button"
        onClick={handleLogout}
        className="rounded-lg px-3 py-1.5 text-sm font-semibold text-(--sw-forest) hover:bg-(--sw-mint) focus-visible:outline-2 focus-visible:outline-(--sw-forest)"
      >
        Log out
      </button>
    </div>
  );
}
