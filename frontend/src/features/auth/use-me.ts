import { useQuery } from "@tanstack/react-query";
import { authApi } from "./api";

/** Current user plus the app's "today" (may be simulated by time travel). */
export function useMe() {
  return useQuery({ queryKey: ["me"], queryFn: authApi.me });
}
