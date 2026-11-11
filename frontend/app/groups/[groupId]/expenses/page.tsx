import { Suspense } from "react";
import ExpensesView from "./ExpensesView";

// ExpensesView reads the group id from the URL (useParams), which is only known at request time,
// so it is rendered inside a Suspense boundary (cacheComponents is enabled).
export default function GroupExpensesPage() {
  return (
    <Suspense fallback={<p className="mx-auto max-w-5xl px-6 py-10 text-(--sw-muted)">Loading expenses...</p>}>
      <ExpensesView />
    </Suspense>
  );
}
