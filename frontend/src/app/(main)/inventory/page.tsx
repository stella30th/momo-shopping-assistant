"use client";

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import Link from "next/link";
import clsx from "clsx";
import { Button, Card, ErrorText } from "@/components/ui";
import { inventoryApi, type InventoryItem } from "@/features/inventory/api";
import { ItemBadges } from "@/features/inventory/item-badges";
import { SkeletonList } from "@/components/skeleton";
import { formatDate, formatDaysLeft, formatVnd } from "@/lib/format";

export default function InventoryPage() {
  const items = useQuery({ queryKey: ["inventory"], queryFn: inventoryApi.list });

  const groups = new Map<string, InventoryItem[]>();
  for (const it of items.data ?? []) {
    groups.set(it.categoryName, [...(groups.get(it.categoryName) ?? []), it]);
  }

  return (
    <div className="space-y-4">
      <div className="flex items-center justify-between">
        <h1 className="text-2xl font-semibold">Tủ đồ</h1>
        <Link href="/add" className="text-sm text-brand underline">
          + Thêm đồ mới mua
        </Link>
      </div>
      <ErrorText error={items.error} />
      {items.isLoading && <SkeletonList count={3} lines={3} />}
      {items.data?.length === 0 && <Card className="text-sm text-zinc-500">Tủ đồ trống. Hãy nhập một lần mua đồ dùng.</Card>}
      {[...groups.entries()].map(([category, list]) => (
        <section key={category}>
          <h2 className="mb-2 text-sm font-semibold text-zinc-500">{category}</h2>
          <div className="grid gap-3 md:grid-cols-2 xl:grid-cols-3">
            {list.map((it) => (
              <ItemCard key={it.id} item={it} />
            ))}
          </div>
        </section>
      ))}
    </div>
  );
}

function ItemCard({ item }: { item: InventoryItem }) {
  const qc = useQueryClient();
  const refresh = () => qc.invalidateQueries({ predicate: (q) => ["inventory", "product"].includes(q.queryKey[0] as string) });
  const finish = useMutation({ mutationFn: () => inventoryApi.finish(item.id), meta: { successMessage: "Đã đánh dấu dùng hết" }, onSuccess: refresh });
  const discard = useMutation({ mutationFn: () => inventoryApi.discard(item.id), meta: { successMessage: "Đã bỏ món khỏi tủ đồ" }, onSuccess: refresh });
  const warn = item.flags.length > 0;

  return (
    <Card className={clsx("space-y-3", warn && "border-amber-300")}>
      <div className="flex items-start justify-between gap-2">
        <Link href={`/inventory/${item.productId}`} className="font-medium hover:underline">
          {item.productName}
          {item.quantity > 1 && <span className="text-zinc-500"> ×{item.quantity}</span>}
        </Link>
        <span className="text-sm text-zinc-500">{formatVnd(item.unitPrice)}</span>
      </div>
      <div>
        <div className="mb-1 flex justify-between text-xs text-zinc-500">
          <span>{formatDaysLeft(item.daysLeft)}</span>
          <span>Dự kiến hết {formatDate(item.predictedRunoutOn)}</span>
        </div>
        <div className="h-2 rounded-full bg-zinc-100">
          <div
            className={clsx("h-2 rounded-full", item.percentLeft <= 15 ? "bg-red-500" : item.percentLeft <= 35 ? "bg-amber-500" : "bg-emerald-500")}
            style={{ width: `${item.percentLeft}%` }}
          />
        </div>
        {item.expiryDate && <p className="mt-1 text-xs text-zinc-500">HSD {formatDate(item.expiryDate)}</p>}
      </div>
      <div className="flex flex-wrap gap-1">
        <ItemBadges item={item} />
      </div>
      <div className="flex gap-2">
        <Button variant="secondary" className="flex-1" disabled={finish.isPending} onClick={() => finish.mutate()}>
          Đã dùng hết
        </Button>
        <Button variant="ghost" disabled={discard.isPending} onClick={() => discard.mutate()}>
          Bỏ đi
        </Button>
      </div>
    </Card>
  );
}
