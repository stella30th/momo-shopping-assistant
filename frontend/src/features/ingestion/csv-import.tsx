"use client";

import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import clsx from "clsx";
import { Badge, Button, Card, ErrorText, Field, Select } from "@/components/ui";
import { useCategories } from "@/features/categories/api";
import { formatDate, formatVnd } from "@/lib/format";
import { ingestionApi, type ColumnMapping, type CsvPreview, type ImportResult, type NormalizedRow } from "./api";
import { SPENDING_QUERIES } from "./manual-purchase-form";

type Step = "upload" | "mapping" | "review" | "done";

export function CsvImport() {
  const [step, setStep] = useState<Step>("upload");
  const [preview, setPreview] = useState<CsvPreview | null>(null);
  const [headerRow, setHeaderRow] = useState(0);
  const [mapping, setMapping] = useState<ColumnMapping | null>(null);
  const [normalized, setNormalized] = useState<NormalizedRow[]>([]);
  const [aiCategorized, setAiCategorized] = useState(false);
  const [result, setResult] = useState<ImportResult | null>(null);

  const reset = () => {
    setStep("upload");
    setPreview(null);
    setResult(null);
  };

  return (
    <div className="space-y-4">
      {step === "upload" && (
        <UploadStep
          onDone={(p) => {
            setPreview(p);
            setHeaderRow(p.headerRow);
            setMapping(p.suggested);
            setStep("mapping");
          }}
        />
      )}
      {step === "mapping" && preview && mapping && (
        <MappingStep
          preview={preview}
          headerRow={headerRow}
          setHeaderRow={setHeaderRow}
          mapping={mapping}
          setMapping={setMapping}
          onBack={reset}
          onDone={(rows, ai) => {
            setNormalized(rows);
            setAiCategorized(ai);
            setStep("review");
          }}
        />
      )}
      {step === "review" && (
        <ReviewStep
          rows={normalized}
          setRows={setNormalized}
          aiCategorized={aiCategorized}
          onBack={() => setStep("mapping")}
          onDone={(r) => {
            setResult(r);
            setStep("done");
          }}
        />
      )}
      {step === "done" && result && (
        <Card className="space-y-2 border-emerald-200 bg-emerald-50/50">
          <h3 className="font-semibold">Đã nhập {result.imported} giao dịch</h3>
          <p className="text-sm">
            Thu {formatVnd(result.totalIncome)} · Chi {formatVnd(result.totalExpense)}
            {result.skippedDuplicates > 0 && ` · bỏ qua ${result.skippedDuplicates} dòng trùng`}
          </p>
          <Button variant="secondary" onClick={reset}>
            Nhập file khác
          </Button>
        </Card>
      )}
    </div>
  );
}

function UploadStep({ onDone }: { onDone: (p: CsvPreview) => void }) {
  const [file, setFile] = useState<File | null>(null);
  const preview = useMutation({ mutationFn: ingestionApi.csvPreview, onSuccess: onDone });
  return (
    <Card className="space-y-3">
      <p className="text-sm text-zinc-600">Tải file CSV sao kê từ ngân hàng hoặc ví điện tử (tối đa 2MB). Bạn sẽ chọn cột và xem lại trước khi lưu.</p>
      <input
        type="file"
        // Android gallery/file apps label CSV files with several types; listing only text/csv greys them out.
        accept=".csv,text/csv,text/comma-separated-values,application/csv,application/vnd.ms-excel,text/plain"
        onChange={(e) => setFile(e.target.files?.[0] ?? null)}
        className="block w-full text-sm file:mr-3 file:rounded-lg file:border-0 file:bg-brand file:px-3 file:py-2 file:text-white"
      />
      <Button disabled={!file || preview.isPending} onClick={() => file && preview.mutate(file)}>
        Đọc file
      </Button>
      <ErrorText error={preview.error} />
    </Card>
  );
}

const COLUMN_FIELDS: { key: keyof ColumnMapping; label: string }[] = [
  { key: "dateColumn", label: "Cột ngày *" },
  { key: "descriptionColumn", label: "Cột nội dung" },
  { key: "amountColumn", label: "Cột số tiền (một cột)" },
  { key: "debitColumn", label: "Cột tiền ra / ghi nợ" },
  { key: "creditColumn", label: "Cột tiền vào / ghi có" },
];

function MappingStep({
  preview,
  headerRow,
  setHeaderRow,
  mapping,
  setMapping,
  onBack,
  onDone,
}: {
  preview: CsvPreview;
  headerRow: number;
  setHeaderRow: (n: number) => void;
  mapping: ColumnMapping;
  setMapping: (m: ColumnMapping) => void;
  onBack: () => void;
  onDone: (rows: NormalizedRow[], ai: boolean) => void;
}) {
  const header = preview.rows[headerRow] ?? [];
  const width = Math.max(...preview.rows.slice(0, 30).map((r) => r.length));
  const dataRows = preview.rows.slice(headerRow + 1);
  const colName = (i: number) => header[i] || `Cột ${i + 1}`;
  const normalize = useMutation({
    mutationFn: () => ingestionApi.csvNormalize(dataRows.slice(0, 1000), mapping),
    onSuccess: (r) => onDone(r.rows, r.aiCategorized),
  });
  const set = (key: keyof ColumnMapping, value: string) =>
    setMapping({ ...mapping, [key]: value === "" ? null : Number(value) });
  const usesSingle = mapping.amountColumn !== null;

  return (
    <Card className="space-y-4">
      <div className="flex items-center justify-between">
        <h2 className="font-semibold">Chọn cột</h2>
        <Button variant="ghost" onClick={onBack}>
          Chọn file khác
        </Button>
      </div>
      <div className="grid gap-3 sm:grid-cols-3">
        <Field label="Dòng tiêu đề">
          <Select value={headerRow} onChange={(e) => setHeaderRow(Number(e.target.value))}>
            {preview.rows.slice(0, 25).map((r, i) => (
              <option key={i} value={i}>
                Dòng {i + 1}: {r.filter(Boolean).slice(0, 3).join(" | ").slice(0, 50)}
              </option>
            ))}
          </Select>
        </Field>
        {COLUMN_FIELDS.map((f) => (
          <Field key={f.key} label={f.label}>
            <Select value={mapping[f.key] ?? ""} onChange={(e) => set(f.key, e.target.value)}>
              <option value="">—</option>
              {Array.from({ length: width }, (_, i) => (
                <option key={i} value={i}>
                  {colName(i)}
                </option>
              ))}
            </Select>
          </Field>
        ))}
        {usesSingle && (
          <Field label="Cột số tiền nghĩa là">
            <Select
              value={mapping.amountSign ?? "NEGATIVE_IS_EXPENSE"}
              onChange={(e) => setMapping({ ...mapping, amountSign: e.target.value as ColumnMapping["amountSign"] })}
            >
              <option value="NEGATIVE_IS_EXPENSE">Số âm là chi, số dương là thu</option>
              <option value="ALL_EXPENSE">Tất cả là khoản chi</option>
            </Select>
          </Field>
        )}
      </div>

      <div className="overflow-x-auto rounded-lg border">
        <table className="min-w-full text-xs">
          <thead className="bg-zinc-50">
            <tr>
              {Array.from({ length: width }, (_, i) => (
                <th key={i} className="whitespace-nowrap px-2 py-1 text-left font-medium">
                  {colName(i)}
                </th>
              ))}
            </tr>
          </thead>
          <tbody>
            {dataRows.slice(0, 6).map((r, ri) => (
              <tr key={ri} className="border-t">
                {Array.from({ length: width }, (_, i) => (
                  <td key={i} className="max-w-48 truncate whitespace-nowrap px-2 py-1">
                    {r[i]}
                  </td>
                ))}
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      <p className="text-xs text-zinc-500">{dataRows.length} dòng dữ liệu</p>

      <ErrorText error={normalize.error} />
      <Button
        disabled={mapping.dateColumn === null || (mapping.amountColumn === null && mapping.debitColumn === null && mapping.creditColumn === null) || normalize.isPending}
        onClick={() => normalize.mutate()}
      >
        {normalize.isPending ? "Đang phân loại…" : "Tiếp tục"}
      </Button>
    </Card>
  );
}

function ReviewStep({
  rows,
  setRows,
  aiCategorized,
  onBack,
  onDone,
}: {
  rows: NormalizedRow[];
  setRows: (r: NormalizedRow[]) => void;
  aiCategorized: boolean;
  onBack: () => void;
  onDone: (r: ImportResult) => void;
}) {
  const qc = useQueryClient();
  const categories = useCategories();
  // Rows already recorded (same row, or the same payment saved from a scanned receipt) start unticked.
  const [excluded, setExcluded] = useState<Set<number>>(
    () => new Set(rows.filter((r) => r.duplicate || r.error || r.receiptMatch).map((r) => r.index)),
  );
  const importable = rows.filter((r) => !r.error && !excluded.has(r.index));
  const receiptMatches = rows.filter((r) => r.receiptMatch).length;

  const confirm = useMutation({
    meta: { successMessage: "Đã nhập giao dịch từ CSV" },
    mutationFn: () =>
      ingestionApi.csvConfirm(
        importable.map((r) => ({
          occurredOn: r.occurredOn!,
          type: r.type!,
          amount: r.amount!,
          description: r.description,
          categoryCode: r.categoryCode ?? "OTHER",
        })),
      ),
    onSuccess: (res) => {
      qc.invalidateQueries({ predicate: (q) => SPENDING_QUERIES.includes(q.queryKey[0] as string) });
      onDone(res);
    },
  });

  const toggle = (i: number) => {
    const next = new Set(excluded);
    if (next.has(i)) next.delete(i);
    else next.add(i);
    setExcluded(next);
  };

  return (
    <Card className="space-y-3">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <h2 className="font-semibold">Xem lại {rows.length} dòng</h2>
        <div className="flex items-center gap-2">
          <Badge color={aiCategorized ? "brand" : "gray"}>{aiCategorized ? "Danh mục do AI gợi ý" : "Danh mục theo từ khóa"}</Badge>
          <Button variant="ghost" onClick={onBack}>
            Quay lại
          </Button>
        </div>
      </div>
      {receiptMatches > 0 && (
        <p className="rounded-lg bg-amber-50 px-3 py-2 text-sm text-amber-800">
          {receiptMatches} khoản chi trùng số tiền và ngày với hóa đơn bạn đã quét, nên đã bỏ chọn để không bị tính 2 lần. Nếu đó là
          lần thanh toán khác, hãy tick lại.
        </p>
      )}
      <div className="max-h-[480px] overflow-auto rounded-lg border">
        <table className="min-w-full text-sm">
          <thead className="sticky top-0 bg-zinc-50 text-xs">
            <tr>
              <th className="px-2 py-1" />
              <th className="px-2 py-1 text-left">Ngày</th>
              <th className="px-2 py-1 text-left">Nội dung</th>
              <th className="px-2 py-1 text-right">Số tiền</th>
              <th className="px-2 py-1 text-left">Danh mục</th>
            </tr>
          </thead>
          <tbody>
            {rows.map((r) => (
              <tr key={r.index} className={clsx("border-t", (r.error || excluded.has(r.index)) && "opacity-50")}>
                <td className="px-2 py-1">
                  <input type="checkbox" disabled={!!r.error} checked={!r.error && !excluded.has(r.index)} onChange={() => toggle(r.index)} />
                </td>
                <td className="whitespace-nowrap px-2 py-1">{r.occurredOn ? formatDate(r.occurredOn) : "—"}</td>
                <td className="max-w-72 px-2 py-1">
                  <span className="line-clamp-2">{r.description}</span>
                  {r.error && <Badge color="red">{r.error}</Badge>}
                  {r.duplicate && <Badge color="amber">Đã có</Badge>}
                  {r.receiptMatch && (
                    <span title={`Đã ghi ${formatVnd(r.receiptMatch.amount)} từ hóa đơn ngày ${formatDate(r.receiptMatch.purchasedOn)}`}>
                      <Badge color="amber">Đã ghi từ hóa đơn {r.receiptMatch.merchant ?? ""}</Badge>
                    </span>
                  )}
                </td>
                <td className={clsx("whitespace-nowrap px-2 py-1 text-right", r.type === "INCOME" && "text-emerald-600")}>
                  {r.amount !== null && (r.type === "INCOME" ? "+" : "−") + formatVnd(r.amount)}
                </td>
                <td className="px-2 py-1">
                  {r.type === "EXPENSE" && (
                    <Select
                      className="py-1"
                      value={r.categoryCode ?? "OTHER"}
                      onChange={(e) => setRows(rows.map((x) => (x.index === r.index ? { ...x, categoryCode: e.target.value } : x)))}
                    >
                      {(categories.data ?? [])
                        .filter((c) => c.code !== "INCOME")
                        .map((c) => (
                          <option key={c.code} value={c.code}>
                            {c.name}
                          </option>
                        ))}
                    </Select>
                  )}
                  {r.type === "INCOME" && <span className="text-xs text-zinc-500">Thu nhập</span>}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      <ErrorText error={confirm.error} />
      <Button disabled={importable.length === 0 || confirm.isPending} onClick={() => confirm.mutate()}>
        Nhập {importable.length} giao dịch
      </Button>
    </Card>
  );
}
