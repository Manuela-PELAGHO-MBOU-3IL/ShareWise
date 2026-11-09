import { Suspense } from "react";
import GroupDetail from "./GroupDetail";

// GroupDetail reads the group id from the URL (useParams), which is only known at request time.
// With cacheComponents enabled, such components must be rendered inside a Suspense boundary.
export default function GroupDetailPage() {
  return (
    <Suspense fallback={<p className="mx-auto max-w-5xl px-6 py-10 text-(--sw-muted)">Loading group...</p>}>
      <GroupDetail />
    </Suspense>
  );
}
