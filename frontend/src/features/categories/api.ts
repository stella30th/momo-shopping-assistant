import { useQuery } from "@tanstack/react-query";
import { api } from "@/lib/api";

export type Category = {
  id: number;
  code: string;
  name: string;
  consumable: boolean;
  elasticity: "ESSENTIAL" | "FLEXIBLE" | "DISCRETIONARY";
  defaultDaysPerUnit: number | null;
  referenceSize: number | null;
  sizeUnit: string | null;
};

export function useCategories() {
  return useQuery({
    queryKey: ["categories"],
    queryFn: () => api<Category[]>("/categories"),
    staleTime: Infinity,
  });
}
