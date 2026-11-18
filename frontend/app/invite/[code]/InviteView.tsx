"use client";

import Link from "next/link";
import { useParams, useRouter } from "next/navigation";
import { useEffect, useState } from "react";
import { Account, fetchMe } from "@/lib/auth";
import { ApiError, InvitationPreview, acceptInvitation, fetchInvitationPreview } from "@/lib/groups";

const STATUS_TEXT: Record<string, string> = {
  EXPIRED: "This invitation has expired. Ask a member of the group for a new link.",
  ACCEPTED: "This invitation has already been used.",
  REVOKED: "This invitation was cancelled. Ask a member of the group for a new link.",
};

// What the person who received an invitation link sees: the group, then
// "log in / create an account" or "join the group".
export default function InviteView() {
  const { code } = useParams<{ code: string }>();
  const router = useRouter();

  const [preview, setPreview] = useState<InvitationPreview | null>(null);
  const [account, setAccount] = useState<Account | null>(null);
  const [checked, setChecked] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [joining, setJoining] = useState(false);

  useEffect(() => {
    Promise.all([fetchInvitationPreview(code), fetchMe().catch(() => null)])
      .then(([loadedPreview, me]) => {
        setPreview(loadedPreview);
        setAccount(me);
      })
      .catch((e: Error) =>
        setError(e instanceof ApiError && e.status === 404 ? "This invitation link does not exist." : e.message),
      )
      .finally(() => setChecked(true));
  }, [code]);

  async function handleJoin() {
    if (!preview) return;
    setJoining(true);
    setError(null);
    try {
      const group = await acceptInvitation(code);
      router.push(`/groups/${group.id}`);
    } catch (e) {
      setError((e as Error).message);
      setJoining(false);
    }
  }

  const back = `/invite/${code}`;

  return (
    <div className="w-full max-w-md rounded-3xl border border-(--sw-line) bg-white p-8 text-center shadow-[0_10px_40px_rgba(31,78,61,0.08)]">
      <p className="text-sm font-bold uppercase tracking-widest text-(--sw-muted)">ShareWise invitation</p>

      {!checked && <p className="mt-6 text-(--sw-muted)">Loading invitation...</p>}

      {checked && !preview && (
        <>
          <p className="sw-display mt-6 text-2xl font-bold">Invitation not available</p>
          <p className="mt-2 text-(--sw-muted)">{error}</p>
          <Link href="/groups" className="mt-6 inline-block font-semibold text-(--sw-forest) hover:underline">
            Go to ShareWise
          </Link>
        </>
      )}

      {preview && (
        <>
          <h1 className="sw-display mt-4 text-3xl font-extrabold">{preview.groupName}</h1>
          <p className="mt-2 text-(--sw-muted)">
            {preview.invitedByName ? `${preview.invitedByName} invited you` : "You are invited"} to share expenses in
            this group ({preview.memberCount} {preview.memberCount === 1 ? "member" : "members"}, {preview.currency}).
          </p>
          {preview.guestName && preview.status === "PENDING" && (
            <p className="mt-4 rounded-xl bg-(--sw-sun-soft) px-4 py-3 text-sm">
              You will join as <strong>{preview.guestName}</strong> and keep everything already recorded for this name.
            </p>
          )}

          {preview.status !== "PENDING" ? (
            <p className="mt-6 rounded-xl bg-(--sw-danger-soft) px-4 py-3 text-sm text-(--sw-danger)">
              {STATUS_TEXT[preview.status]}
            </p>
          ) : account ? (
            <>
              <button
                type="button"
                onClick={handleJoin}
                disabled={joining}
                className="mt-6 w-full rounded-lg bg-(--sw-forest) py-3 font-bold text-white hover:bg-(--sw-forest-strong) focus-visible:outline-3 focus-visible:outline-(--sw-sun) disabled:opacity-60"
              >
                {joining ? "Joining..." : "Join the group"}
              </button>
              <p className="mt-3 text-xs text-(--sw-muted)">
                Logged in as {account.displayName} ({account.email})
              </p>
            </>
          ) : (
            <div className="mt-6 grid gap-2">
              <Link
                href={`/register?next=${encodeURIComponent(back)}`}
                className="rounded-lg bg-(--sw-forest) py-3 font-bold text-white hover:bg-(--sw-forest-strong) focus-visible:outline-3 focus-visible:outline-(--sw-sun)"
              >
                Create an account to join
              </Link>
              <Link
                href={`/login?next=${encodeURIComponent(back)}`}
                className="rounded-lg py-3 font-semibold text-(--sw-forest) hover:bg-(--sw-mint) focus-visible:outline-2 focus-visible:outline-(--sw-forest)"
              >
                I already have an account
              </Link>
            </div>
          )}

          {error && (
            <p role="alert" className="mt-4 text-sm text-(--sw-danger)">
              {error}{" "}
              {error.includes("already a member") && (
                <Link href={`/groups/${preview.groupId}`} className="font-semibold underline">
                  Open the group
                </Link>
              )}
            </p>
          )}
        </>
      )}
    </div>
  );
}
