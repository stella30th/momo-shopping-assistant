import { Badge } from "@/components/ui";
import type { InventoryItem } from "./api";

const FLAG = {
  RUN_OUT: { color: "red", label: "Đã quá ngày dự kiến hết" },
  RUNOUT_SOON: { color: "amber", label: "Sắp hết" },
  EXPIRED: { color: "red", label: "Hết hạn" },
  EXPIRY_SOON: { color: "amber", label: "Sắp hết hạn" },
} as const;

export function ItemBadges({ item }: { item: InventoryItem }) {
  return (
    <>
      {item.flags.map((f) => (
        <Badge key={f} color={FLAG[f].color}>
          {FLAG[f].label}
        </Badge>
      ))}
      <Badge color={item.cycleSource === "LEARNED" ? "green" : "gray"}>
        {item.cycleSource === "LEARNED" ? "Chu kỳ đã học" : "Chu kỳ ước lượng"}
      </Badge>
    </>
  );
}
