"use client";

import { SkeletonList } from "@/components/skeleton";
import { useState } from "react";
import { Tabs } from "@/components/ui";
import { useMe } from "@/features/auth/use-me";
import { CsvImport } from "@/features/ingestion/csv-import";
import { ManualPurchaseForm } from "@/features/ingestion/manual-purchase-form";
import { ReceiptImport } from "@/features/ingestion/receipt-import";

type Tab = "receipt" | "csv" | "manual";

export default function AddTransactionPage() {
  const me = useMe();
  const [tab, setTab] = useState<Tab>("receipt");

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
      {tab === "receipt" && <ReceiptImport />}
      {tab === "csv" && <CsvImport />}
      {tab === "manual" && (me.data ? <ManualPurchaseForm today={me.data.today} /> : <SkeletonList count={1} lines={4} />)}
    </div>
  );
}
