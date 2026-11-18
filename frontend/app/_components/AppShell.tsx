
"use client";

import Link from "next/link";
import { Suspense, useSyncExternalStore } from "react";
import { usePathname } from "next/navigation";
import type { ReactNode } from "react";
import UserMenu from "./UserMenu";

type Item = {
  label: string;
  href: string;
  icon: string;
};

const items: Item[] = [
  { label: "Dashboard", href: "/", icon: "dashboard" },
  { label: "Groups", href: "/groups", icon: "groups" },
  { label: "Expenses", href: "/expenses", icon: "expenses" },
  { label: "Balances", href: "/#balances", icon: "balance" },
  { label: "Transfers", href: "/#transfers", icon: "transfer" },
  { label: "Settlements", href: "/#settlements", icon: "receipt" },
];

// Balances, Transfers and Settlements are sections of the dashboard ("/#balances"...).
// The URL hash tells which one was chosen; usePathname() does not include it.
const HASH_CHANGED = "sharewise:hash-changed";

function subscribeToHash(onChange: () => void) {
  window.addEventListener("hashchange", onChange);
  window.addEventListener("popstate", onChange);
  window.addEventListener(HASH_CHANGED, onChange);
  return () => {
    window.removeEventListener("hashchange", onChange);
    window.removeEventListener("popstate", onChange);
    window.removeEventListener(HASH_CHANGED, onChange);
  };
}

// Next.js updates the URL after the click handler, so the check runs right after.
function announceNavigation() {
  setTimeout(() => window.dispatchEvent(new Event(HASH_CHANGED)), 0);
}

// Pages shown without the sidebar: login, sign-up and invitation links.
const STANDALONE_PAGES = ["/login", "/register", "/invite"];

export default function AppShell({ children }: { children: ReactNode }) {
  return (
    <Suspense
      fallback={
        <div className="sw-shell">
          <div className="sw-main">
            <main className="sw-content">Loading ShareWise...</main>
          </div>
        </div>
      }
    >
      <AppShellContent>{children}</AppShellContent>
    </Suspense>
  );
}

function AppShellContent({ children }: { children: ReactNode }) {
  const pathname = usePathname();
  const hash = useSyncExternalStore(subscribeToHash, () => window.location.hash, () => "");

  if (STANDALONE_PAGES.some((page) => pathname.startsWith(page))) {
    return <>{children}</>;
  }

  return (
    <div className="sw-shell">
      <aside className="sw-sidebar">
        <Link href="/" onClick={announceNavigation} className="sw-brand" aria-label="ShareWise home">
          <span className="sw-brand-mark" aria-hidden="true">
            ◈
          </span>
          <span>
            <strong>ShareWise</strong>
            <small>
              Shared expenses,
              <br />
              simplified.
            </small>
          </span>
        </Link>

        <nav className="sw-nav" aria-label="Main navigation">
          {items.map((item) => {
            const isExpensesPage =
              pathname.startsWith("/expenses") ||
              /^\/groups\/[^/]+\/expenses/.test(pathname);
            const sectionHash = item.href.includes("#") ? item.href.slice(item.href.indexOf("#")) : null;
            const onDashboardSection = pathname === "/" && items.some((i) => i.href === `/${hash}`);

            const active = sectionHash
              ? pathname === "/" && hash === sectionHash
              : item.href === "/"
                ? pathname === "/" && !onDashboardSection
                : item.icon === "groups"
                  ? pathname.startsWith("/groups") && !isExpensesPage
                  : item.icon === "expenses"
                    ? isExpensesPage
                    : false;

            return (
              <Link
                key={item.label}
                href={item.href}
                onClick={announceNavigation}
                className={`sw-nav-link${active ? " is-active" : ""}`}
                aria-current={active ? "page" : undefined}
              >
                <NavIcon name={item.icon} />
                <span>{item.label}</span>
              </Link>
            );
          })}
        </nav>

        <div className="sw-sidebar-bottom">
          <span className="sw-sidebar-note">
            ShareWise · Student Project
          </span>
        </div>
      </aside>

      <div className="sw-main">
        <header className="sw-topbar">
          <div>
            <span className="sw-eyebrow">SHARED SPACE</span>
            <strong>Manage your shared expenses</strong>
          </div>

          <UserMenu />
        </header>

        <main className="sw-content">{children}</main>
      </div>
    </div>
  );
}

function NavIcon({ name }: { name: string }) {
  const common = {
    width: 21,
    height: 21,
    viewBox: "0 0 24 24",
    fill: "none",
    stroke: "currentColor",
    strokeWidth: 1.8,
    strokeLinecap: "round" as const,
    strokeLinejoin: "round" as const,
    "aria-hidden": true as const,
  };

  switch (name) {
    case "dashboard":
      return (
        <svg {...common}>
          <rect x="3" y="3" width="8" height="8" rx="2" />
          <rect x="13" y="3" width="8" height="5" rx="2" />
          <rect x="13" y="10" width="8" height="11" rx="2" />
          <rect x="3" y="13" width="8" height="8" rx="2" />
        </svg>
      );

    case "groups":
      return (
        <svg {...common}>
          <path d="M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2" />
          <circle cx="9" cy="7" r="4" />
          <path d="M22 21v-2a4 4 0 0 0-3-3.87M16 3.13a4 4 0 0 1 0 7.75" />
        </svg>
      );

    case "expenses":
      return (
        <svg {...common}>
          <rect x="4" y="3" width="16" height="18" rx="2" />
          <path d="M8 8h8M8 12h8M8 16h5" />
        </svg>
      );

    case "balance":
      return (
        <svg {...common}>
          <path d="M12 3v18M5 6h14M7 6l-4 8h8L7 6Zm10 0-4 8h8l-4-8ZM8 21h8" />
        </svg>
      );

    case "transfer":
      return (
        <svg {...common}>
          <path d="M4 7h15l-4-4M20 17H5l4 4" />
        </svg>
      );

    default:
      return (
        <svg {...common}>
          <path d="M7 3h10l3 3v15H4V3h3ZM8 12l2.5 2.5L16 9" />
          <path d="M8 7h5" />
        </svg>
      );
  }
}
