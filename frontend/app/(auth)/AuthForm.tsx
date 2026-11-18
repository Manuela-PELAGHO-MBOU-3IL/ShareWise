"use client";

import Link from "next/link";
import { useRouter, useSearchParams } from "next/navigation";
import { FormEvent, useState } from "react";
import { login, register, safeNextPath } from "@/lib/auth";

const inputClass =
  "mt-1.5 w-full rounded-lg border border-(--sw-line) bg-white px-3 py-2.5 focus:border-(--sw-forest) focus:outline-2 focus:outline-(--sw-forest)";

// One form for both pages: "login" asks e-mail and password, "register" also asks a name.
export default function AuthForm({ mode }: { mode: "login" | "register" }) {
  const router = useRouter();
  const next = useSearchParams().get("next");
  const isRegister = mode === "register";

  const [displayName, setDisplayName] = useState("");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setSubmitting(true);
    setError(null);
    try {
      if (isRegister) {
        await register(email, displayName, password);
      } else {
        await login(email, password);
      }
      router.replace(safeNextPath(next));
      router.refresh();
    } catch (e) {
      setError((e as Error).message);
      setSubmitting(false);
    }
  }

  const otherPage = isRegister ? "/login" : "/register";
  const otherHref = next ? `${otherPage}?next=${encodeURIComponent(next)}` : otherPage;

  return (
    <>
      <h1 className="sw-display text-3xl font-extrabold">{isRegister ? "Create your account" : "Welcome back"}</h1>
      <p className="mt-2 text-(--sw-muted)">
        {isRegister ? "It takes less than a minute." : "Log in to see your groups and balances."}
      </p>

      <form onSubmit={handleSubmit} className="mt-8 space-y-4">
        {isRegister && (
          <div>
            <label htmlFor="display-name" className="block text-sm font-medium">
              Your name
            </label>
            <input
              id="display-name"
              className={inputClass}
              placeholder="Sarah"
              autoComplete="name"
              value={displayName}
              onChange={(e) => setDisplayName(e.target.value)}
              maxLength={50}
              required
            />
            <p className="mt-1 text-xs text-(--sw-muted)">This is how the members of your groups will see you.</p>
          </div>
        )}
        <div>
          <label htmlFor="email" className="block text-sm font-medium">
            E-mail
          </label>
          <input
            id="email"
            type="email"
            className={inputClass}
            placeholder="sarah@example.com"
            autoComplete="email"
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            required
          />
        </div>
        <div>
          <label htmlFor="password" className="block text-sm font-medium">
            Password
          </label>
          <input
            id="password"
            type="password"
            className={inputClass}
            autoComplete={isRegister ? "new-password" : "current-password"}
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            minLength={isRegister ? 8 : undefined}
            required
          />
          {isRegister && <p className="mt-1 text-xs text-(--sw-muted)">At least 8 characters.</p>}
        </div>

        {error && (
          <p role="alert" className="rounded-lg bg-(--sw-danger-soft) px-3 py-2 text-sm text-(--sw-danger)">
            {error}
          </p>
        )}

        <button
          type="submit"
          disabled={submitting}
          className="w-full rounded-lg bg-(--sw-forest) py-2.5 font-bold text-white hover:bg-(--sw-forest-strong) focus-visible:outline-3 focus-visible:outline-(--sw-sun) disabled:opacity-60"
        >
          {submitting ? "Please wait..." : isRegister ? "Create account" : "Log in"}
        </button>
      </form>

      <p className="mt-6 text-center text-sm text-(--sw-muted)">
        {isRegister ? "Already have an account? " : "New to ShareWise? "}
        <Link href={otherHref} className="font-semibold text-(--sw-forest) hover:underline">
          {isRegister ? "Log in" : "Create an account"}
        </Link>
      </p>
    </>
  );
}
