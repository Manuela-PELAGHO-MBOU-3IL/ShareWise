import type { Metadata } from "next";
import { Suspense } from "react";
import InviteView from "./InviteView";

export const metadata: Metadata = { title: "Invitation | ShareWise" };

export default function InvitePage() {
  return (
    <div className="sw-shell">
      <main className="flex flex-1 items-center justify-center px-6 py-12">
        <Suspense fallback={<p className="text-(--sw-muted)">Loading invitation...</p>}>
          <InviteView />
        </Suspense>
      </main>
    </div>
  );
}
