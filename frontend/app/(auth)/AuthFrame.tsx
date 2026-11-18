import type { ReactNode } from "react";

// Two-column frame of the login and sign-up pages: brand panel on the left, form on the right.
export default function AuthFrame({ children }: { children: ReactNode }) {
  return (
    <div className="sw-shell">
      <div className="grid min-h-screen w-full lg:grid-cols-[1fr_1.1fr]">
        <aside className="relative hidden overflow-hidden bg-(--sw-forest) p-12 text-white lg:flex lg:flex-col">
          <div className="flex items-center gap-3">
            <CoinMark />
            <span className="text-2xl font-extrabold tracking-tight">ShareWise</span>
          </div>
          <div className="my-auto max-w-md">
            <p className="text-4xl font-extrabold leading-tight tracking-tight">
              Shared expenses, without the awkward maths.
            </p>
            <ul className="mt-8 space-y-4 text-white/85">
              <li className="flex gap-3">
                <Dot /> Create a group for your flat, a trip or a dinner.
              </li>
              <li className="flex gap-3">
                <Dot /> Record who paid, split equally, by amounts, percentages or weights.
              </li>
              <li className="flex gap-3">
                <Dot /> See who owes whom, and settle up in the fewest transfers.
              </li>
            </ul>
          </div>
          <p className="text-sm text-white/60">ShareWise · Student project</p>
          <span
            aria-hidden="true"
            className="pointer-events-none absolute -bottom-24 -right-24 h-80 w-80 rounded-full border-[40px] border-(--sw-sun)/25"
          />
        </aside>
        <main className="flex items-center justify-center px-6 py-12">
          <div className="w-full max-w-sm">{children}</div>
        </main>
      </div>
    </div>
  );
}

function Dot() {
  return <span aria-hidden="true" className="mt-2 h-2 w-2 shrink-0 rounded-full bg-(--sw-sun)" />;
}

function CoinMark() {
  return (
    <svg width="34" height="24" viewBox="0 0 30 22" aria-hidden="true">
      <circle cx="11" cy="11" r="10" fill="#ffffff" />
      <circle cx="19" cy="11" r="10" fill="var(--sw-sun)" stroke="var(--sw-forest)" strokeWidth="2" />
    </svg>
  );
}
