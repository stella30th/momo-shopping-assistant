import clsx from "clsx";
import { Card } from "./ui";

/** Grey pulsing placeholder shaped like the content that is loading. */
export function Skeleton({ className }: { className?: string }) {
  return <div aria-hidden className={clsx("animate-pulse rounded-md bg-zinc-200/70", className)} />;
}

/** Wraps skeletons so screen readers hear "Đang tải" once instead of nothing. */
export function Loading({ children, label = "Đang tải…" }: { children: React.ReactNode; label?: string }) {
  return (
    <div role="status" aria-busy="true">
      <span className="sr-only">{label}</span>
      {children}
    </div>
  );
}

/** A card with a title line and a few text lines. */
export function SkeletonCard({ lines = 2 }: { lines?: number }) {
  return (
    <Card className="space-y-3">
      <Skeleton className="h-5 w-2/5" />
      {Array.from({ length: lines }, (_, i) => (
        <Skeleton key={i} className={clsx("h-4", i === lines - 1 ? "w-3/5" : "w-full")} />
      ))}
    </Card>
  );
}

/** `count` stacked cards, for lists. */
export function SkeletonList({ count = 3, lines = 2 }: { count?: number; lines?: number }) {
  return (
    <Loading>
      <div className="space-y-3">
        {Array.from({ length: count }, (_, i) => (
          <SkeletonCard key={i} lines={lines} />
        ))}
      </div>
    </Loading>
  );
}

/** Three stat tiles in a row (balance, income, expense). */
export function SkeletonStats({ count = 3 }: { count?: number }) {
  return (
    <div className="grid grid-cols-1 gap-3 sm:grid-cols-3">
      {Array.from({ length: count }, (_, i) => (
        <Card key={i} className="space-y-2">
          <Skeleton className="h-3 w-1/3" />
          <Skeleton className="h-6 w-2/3" />
        </Card>
      ))}
    </div>
  );
}
