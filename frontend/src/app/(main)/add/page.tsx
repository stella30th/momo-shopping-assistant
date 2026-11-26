"use client";

import { useState } from "react";
import { Card, Tabs } from "@/components/ui";
import { useMe } from "@/features/auth/use-me";
import { ManualPurchaseForm } from "@/features/ingestion/manual-purchase-form";

type Tab = "receipt" | "csv" | "manual";

export default function AddTransactionPage() {
  const me = useMe();
  const [tab, setTab] = useState<Tab>("manual");

  return (
    <div className="space-y-4">
      <h1 className="text-2xl font-semibold">Thêm giao dịch</h1>
      <Tabs<Tab>
        value={tab}
        onChange={setTab}
        tabs={[
          { value: "receipt", label: "Ảnh hóa đơn" },
          { value: "csv", label: "CSV" },
          { value: "manual", label: "Nhập tay" },
        ]}
      />
      {tab === "manual" && (me.data ? <ManualPurchaseForm today={me.data.today} /> : <p className="text-sm text-zinc-500">Đang tải…</p>)}
      {tab === "receipt" && <Card className="text-sm text-zinc-500">Đọc hóa đơn bằng AI — sẽ có trong bản 29/11.</Card>}
      {tab === "csv" && <Card className="text-sm text-zinc-500">Nhập CSV — sẽ có trong bản 29/11.</Card>}
    </div>
  );
}
