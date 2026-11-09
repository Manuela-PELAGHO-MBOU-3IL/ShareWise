import type { Metadata } from "next";
import type { ReactNode } from "react";
import Link from "next/link";
import { Bricolage_Grotesque, Figtree } from "next/font/google";
import "./groups.css";

const display = Bricolage_Grotesque({ subsets: ["latin"], variable: "--font-display", weight: ["600", "700", "800"] });
const body = Figtree({ subsets: ["latin"], variable: "--font-body" });

export const metadata: Metadata = {
  title: "Groups | ShareWise",
  description: "Share expenses with your flatmates, friends and travel companions.",
};

export default function GroupsLayout({ children }: { children: ReactNode }) {
  return (
    <div className={`sw-app ${display.variable} ${body.variable}`}>
      <header className="sticky top-0 z-10 border-b border-(--sw-line) bg-(--sw-canvas)/90 backdrop-blur">
        <div className="mx-auto flex max-w-5xl items-center justify-between px-6 py-4">
          <Link href="/groups" className="flex items-center gap-2.5 rounded focus-visible:outline-2 focus-visible:outline-(--sw-forest)">
            <CoinMark />
            <span className="sw-display text-xl font-bold text-(--sw-forest)">ShareWise</span>
          </Link>
          <nav aria-label="Main">
            <Link
              href="/groups"
              className="rounded-full px-4 py-1.5 text-sm font-semibold text-(--sw-forest) hover:bg-(--sw-mint) focus-visible:outline-2 focus-visible:outline-(--sw-forest)"
            >
              Groups
            </Link>
          </nav>
        </div>
      </header>
      {children}
    </div>
  );
}

// Two overlapping coins: the same visual idea as the member avatar stacks.
function CoinMark() {
  return (
    <svg width="30" height="22" viewBox="0 0 30 22" aria-hidden="true">
      <circle cx="11" cy="11" r="10" fill="var(--sw-forest)" />
      <circle cx="19" cy="11" r="10" fill="var(--sw-sun)" stroke="var(--sw-canvas)" strokeWidth="2" />
    </svg>
  );
}
