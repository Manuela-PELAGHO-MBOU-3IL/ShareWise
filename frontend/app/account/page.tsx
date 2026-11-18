"use client";

import { FormEvent, useEffect, useState } from "react";
import { Account, changePassword, fetchMe, logout, renameMe } from "@/lib/auth";

const inputClass =
  "mt-1.5 w-full rounded-lg border border-(--sw-line) px-3 py-2.5 focus:border-(--sw-forest) focus:outline-2 focus:outline-(--sw-forest)";

// The logged-in user's account: name, password and logout.
export default function AccountPage() {
  const [account, setAccount] = useState<Account | null>(null);
  const [displayName, setDisplayName] = useState("");
  const [nameMessage, setNameMessage] = useState<{ ok: boolean; text: string } | null>(null);

  const [currentPassword, setCurrentPassword] = useState("");
  const [newPassword, setNewPassword] = useState("");
  const [passwordMessage, setPasswordMessage] = useState<{ ok: boolean; text: string } | null>(null);

  useEffect(() => {
    fetchMe()
      .then((me) => {
        setAccount(me);
        setDisplayName(me.displayName);
      })
      .catch(() => undefined);
  }, []);

  async function handleRename(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    try {
      const updated = await renameMe(displayName);
      setAccount(updated);
      setNameMessage({ ok: true, text: "Name saved. It is used for the groups you create or join from now on." });
    } catch (e) {
      setNameMessage({ ok: false, text: (e as Error).message });
    }
  }

  async function handlePassword(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    try {
      await changePassword(currentPassword, newPassword);
      setCurrentPassword("");
      setNewPassword("");
      setPasswordMessage({ ok: true, text: "Password changed." });
    } catch (e) {
      setPasswordMessage({ ok: false, text: (e as Error).message });
    }
  }

  async function handleLogout() {
    await logout();
    window.location.assign("/login");
  }

  return (
    <main className="mx-auto max-w-3xl px-6 py-10">
      <h1 className="sw-display text-4xl font-extrabold">Your account</h1>
      <p className="mt-2 text-(--sw-muted)">{account ? account.email : "Loading..."}</p>

      <div className="mt-8 grid gap-6 md:grid-cols-2">
        <form onSubmit={handleRename} className="rounded-2xl border border-(--sw-line) bg-white p-6">
          <h2 className="sw-display text-xl font-bold">Name</h2>
          <label htmlFor="account-name" className="mt-4 block text-sm font-medium">
            Display name
          </label>
          <input
            id="account-name"
            className={inputClass}
            value={displayName}
            onChange={(e) => setDisplayName(e.target.value)}
            maxLength={50}
            required
          />
          <Message message={nameMessage} />
          <button
            type="submit"
            className="mt-4 w-full rounded-lg bg-(--sw-forest) py-2.5 font-bold text-white hover:bg-(--sw-forest-strong) focus-visible:outline-3 focus-visible:outline-(--sw-sun)"
          >
            Save name
          </button>
        </form>

        <form onSubmit={handlePassword} className="rounded-2xl border border-(--sw-line) bg-white p-6">
          <h2 className="sw-display text-xl font-bold">Password</h2>
          <label htmlFor="current-password" className="mt-4 block text-sm font-medium">
            Current password
          </label>
          <input
            id="current-password"
            type="password"
            autoComplete="current-password"
            className={inputClass}
            value={currentPassword}
            onChange={(e) => setCurrentPassword(e.target.value)}
            required
          />
          <label htmlFor="new-password" className="mt-3 block text-sm font-medium">
            New password
          </label>
          <input
            id="new-password"
            type="password"
            autoComplete="new-password"
            className={inputClass}
            value={newPassword}
            onChange={(e) => setNewPassword(e.target.value)}
            minLength={8}
            required
          />
          <Message message={passwordMessage} />
          <button
            type="submit"
            className="mt-4 w-full rounded-lg bg-(--sw-forest) py-2.5 font-bold text-white hover:bg-(--sw-forest-strong) focus-visible:outline-3 focus-visible:outline-(--sw-sun)"
          >
            Change password
          </button>
        </form>
      </div>

      <button
        type="button"
        onClick={handleLogout}
        className="mt-8 rounded-lg border border-(--sw-line) bg-white px-5 py-2.5 font-semibold text-(--sw-danger) hover:bg-(--sw-danger-soft) focus-visible:outline-2 focus-visible:outline-(--sw-danger)"
      >
        Log out
      </button>
    </main>
  );
}

function Message({ message }: { message: { ok: boolean; text: string } | null }) {
  if (!message) return null;
  return (
    <p
      role={message.ok ? "status" : "alert"}
      className={`mt-3 rounded-lg px-3 py-2 text-sm ${message.ok ? "bg-(--sw-mint) text-(--sw-forest)" : "bg-(--sw-danger-soft) text-(--sw-danger)"}`}
    >
      {message.text}
    </p>
  );
}
