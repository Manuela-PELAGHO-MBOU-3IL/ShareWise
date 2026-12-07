// Types and browser-side API calls for the notification module (backend: /groups/{id}/activity).
import { apiGet } from "./api";

export type ActivityItem = {
  timestamp: string;
  event: string; // "expense.recorded", "settlement.confirmed", "member.joined"...
  details: Record<string, unknown>;
};

export function fetchActivity(groupId: string): Promise<ActivityItem[]> {
  return apiGet<ActivityItem[]>(`/groups/${encodeURIComponent(groupId)}/activity`, { limit: 30 });
}
