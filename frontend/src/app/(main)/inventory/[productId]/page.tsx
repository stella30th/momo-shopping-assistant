"use client";

import { SkeletonList } from "@/components/skeleton";
import { useQuery } from "@tanstack/react-query";
import Link from "next/link";
import { useParams } from "next/navigation";
import { Badge, Card } from "@/components/ui";
import { inventoryApi } from "@/features/inventory/api";
import { formatDate, formatVnd } from "@/lib/format";

const STATUS = { ACTIVE: "Đang dùng", USED_UP: "Đã dùng hết", EXPIRED: "Hết hạn", DISCARDED: "Đã bỏ" } as const;

export default function ProductDetailPage() {
  const { productId } = useParams<{ productId: string }>();
  const product = useQuery({ queryKey: ["product", productId], queryFn: () => inventoryApi.product(Number(productId)) });
  const p = product.data;

  if (product.isLoading) return <SkeletonList count={3} lines={3} />;
  if (!p) return <p className="text-sm text-red-600">Không tìm thấy món.</p>;

  return (
    <div className="space-y-4">
      <Link href="/inventory" className="text-sm text-brand underline">
        ← Tủ đồ
      </Link>
      <div>
        <h1 className="text-2xl font-semibold">{p.name}</h1>
        <p className="text-sm text-zinc-500">
          {p.categoryName}
          {p.sizeValue ? ` · ${p.sizeValue} ${p.sizeUnit}` : ""}
        </p>
      </div>

      <div className="grid gap-3 sm:grid-cols-3">
        <Card>
          <p className="text-xs text-zinc-500">Chu kỳ dùng</p>
          <p className="mt-1 text-xl font-semibold">{p.cycleDays} ngày</p>
          <p className="mt-1 text-xs text-zinc-500">
            {p.cycleSource === "LEARNED"
              ? `Đã học từ ${p.observationCount} lần quan sát · mặc định danh mục ${p.defaultCycleDays} ngày`
              : `Ước lượng theo danh mục (${p.defaultCycleDays} ngày) · sẽ cá nhân hóa từ lần mua thứ 2`}
          </p>
        </Card>
        <Card>
          <p className="text-xs text-zinc-500">Giá</p>
          <p className="mt-1 text-xl font-semibold">{p.lastUnitPrice ? formatVnd(p.lastUnitPrice) : "—"}</p>
          <p className="mt-1 text-xs text-zinc-500">Trung bình {formatVnd(p.averageUnitPrice)}</p>
        </Card>
        <Card>
          <p className="text-xs text-zinc-500">Dự kiến mua lại</p>
          <p className="mt-1 text-xl font-semibold">{p.nextPurchaseOn ? formatDate(p.nextPurchaseOn) : "—"}</p>
        </Card>
      </div>

      <Card>
        <h2 className="mb-3 font-semibold">Lịch sử mua ({p.history.length} lần)</h2>
        <ol className="relative space-y-4 border-l border-zinc-200 pl-4">
          {p.history.map((h) => (
            <li key={h.id}>
              <span className="absolute -left-1.5 mt-1.5 h-3 w-3 rounded-full bg-brand" />
              <p className="text-sm font-medium">
                {formatDate(h.purchasedOn)} · {formatVnd(h.unitPrice)}
                {h.quantity > 1 && ` ×${h.quantity}`}
              </p>
              <p className="flex flex-wrap items-center gap-2 text-xs text-zinc-500">
                <Badge color={h.status === "ACTIVE" ? "brand" : "gray"}>{STATUS[h.status]}</Badge>
                {h.finishedOn ? `kết thúc ${formatDate(h.finishedOn)}` : `dự kiến hết ${formatDate(h.predictedRunoutOn)}`}
                {h.expiryDate && ` · HSD ${formatDate(h.expiryDate)}`}
              </p>
            </li>
          ))}
        </ol>
      </Card>
    </div>
  );
}
