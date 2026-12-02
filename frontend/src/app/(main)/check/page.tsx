"use client";

import { useMutation, useQueryClient } from "@tanstack/react-query";
import clsx from "clsx";
import Link from "next/link";
import { useState } from "react";
import { Badge, Button, Card, ErrorText, Field, Input, MoneyInput, Select } from "@/components/ui";
import { advisorApi, VERDICT_TEXT, type PurchaseCheck } from "@/features/advisor/api";
import { useMe } from "@/features/auth/use-me";
import { useCategories } from "@/features/categories/api";
import { ingestionApi } from "@/features/ingestion/api";
import { SPENDING_QUERIES } from "@/features/ingestion/manual-purchase-form";
import { formatDate, formatVnd } from "@/lib/format";

export default function PurchaseCheckPage() {
  const me = useMe();
  const qc = useQueryClient();
  const categories = useCategories();
  const [name, setName] = useState("");
  const [price, setPrice] = useState(0);
  const [categoryCode, setCategoryCode] = useState("");
  const [bought, setBought] = useState(false);

  const check = useMutation({
    mutationFn: () => advisorApi.check({ name: name.trim(), price, categoryCode: categoryCode || undefined }),
    onMutate: () => setBought(false),
  });

  const buy = useMutation({
    meta: { successMessage: "Đã ghi giao dịch" },
    mutationFn: (c: PurchaseCheck) =>
      ingestionApi.savePurchase({
        purchasedOn: me.data!.today,
        // Buy what was checked, not what the fields say now (they may have been edited since).
        items: [{ name: c.facts.name, categoryCode: c.categoryCode, quantity: 1, unitPrice: c.facts.price }],
      }),
    onSuccess: () => {
      setBought(true);
      qc.invalidateQueries({ predicate: (q) => [...SPENDING_QUERIES, "dashboard", "savings-goals"].includes(q.queryKey[0] as string) });
    },
  });

  const reset = () => {
    setName("");
    setPrice(0);
    setCategoryCode("");
    setBought(false);
    check.reset();
    buy.reset();
  };

  const result = check.data;
  const canCheck = name.trim().length > 0 && price > 0 && !check.isPending;
  // The fields were edited after the last check: the result on screen no longer matches them.
  const stale = !!result && (result.facts.name !== name.trim() || result.facts.price !== price);

  return (
    <div className="space-y-4">
      <div>
        <h1 className="text-2xl font-semibold">Kiểm tra trước khi mua</h1>
        <p className="mt-1 text-sm text-zinc-500">Nhập món định mua và giá. Chưa ghi giao dịch nào cho tới khi bạn bấm “Vẫn mua”.</p>
      </div>

      <Card>
        <form
          className="space-y-3"
          onSubmit={(e) => {
            e.preventDefault();
            if (canCheck) check.mutate();
          }}
        >
        <div className="grid gap-3 sm:grid-cols-[1fr_180px_200px]">
          <Field label="Tên món">
            <Input value={name} onChange={(e) => setName(e.target.value)} placeholder="Kem chống nắng La Roche-Posay" maxLength={200} />
          </Field>
          <Field label="Giá (đ)">
            <MoneyInput value={price} onChange={setPrice} placeholder="450.000" />
          </Field>
          <Field label="Danh mục">
            <Select value={categoryCode} onChange={(e) => setCategoryCode(e.target.value)}>
              <option value="">Tự nhận diện</option>
              {categories.data
                ?.filter((c) => c.code !== "INCOME")
                .map((c) => (
                  <option key={c.code} value={c.code}>
                    {c.name}
                  </option>
                ))}
            </Select>
          </Field>
        </div>
        <div className="flex items-center gap-3">
          <Button type="submit" disabled={!canCheck}>
            {check.isPending ? "Đang kiểm tra…" : result && stale ? "Kiểm tra lại" : "Kiểm tra"}
          </Button>
          {result && !bought && (
            <Button type="button" variant="ghost" onClick={reset}>
              Làm lại
            </Button>
          )}
        </div>
        <ErrorText error={check.error} />
        </form>
      </Card>

      {/* aria-live: screen readers announce the result when it appears */}
      <div aria-live="polite" className="space-y-4">
        {result && stale && !bought && (
          <p className="rounded-lg bg-amber-50 px-3 py-2 text-sm text-amber-900">
            Bạn đã sửa thông tin sau lần kiểm tra. Bấm “Kiểm tra lại” để cập nhật kết quả.
          </p>
        )}
        {result && <Result result={result} />}
      </div>

      {result && (
        <Card className="space-y-3">
          {bought ? (
            <div className="space-y-2">
              <p className="text-sm text-emerald-700">
                Đã ghi giao dịch {formatVnd(result.facts.price)} cho “{result.facts.name}”. Xem ở{" "}
                <Link href="/money" className="underline">
                  Thu chi
                </Link>{" "}
                hoặc{" "}
                <Link href="/inventory" className="underline">
                  Tủ đồ
                </Link>
                .
              </p>
              <Button variant="secondary" onClick={reset}>
                Kiểm tra món khác
              </Button>
            </div>
          ) : (
            <div className="flex flex-wrap items-center gap-2">
              <Button
                type="button"
                variant={result.facts.verdict === "OK" ? "primary" : "secondary"}
                disabled={buy.isPending || stale}
                onClick={() => buy.mutate(result)}
              >
                {buy.isPending ? "Đang ghi…" : "Vẫn mua"}
              </Button>
              <Button type="button" variant="ghost" onClick={reset}>
                Để sau
              </Button>
              <span className="text-xs text-zinc-500">“Vẫn mua” ghi một giao dịch chi vào ngày hôm nay của ứng dụng.</span>
            </div>
          )}
          <ErrorText error={buy.error} />
        </Card>
      )}
    </div>
  );
}

function Result({ result }: { result: PurchaseCheck }) {
  const { facts } = result;
  const verdict = VERDICT_TEXT[facts.verdict];
  const d = facts.duplicate;
  const b = facts.budget;
  const l = facts.liquidity;
  const g = facts.goal;

  return (
    <div className="space-y-3">
      <Card
        className={clsx(
          "space-y-2",
          facts.verdict === "OK" && "border-emerald-300",
          facts.verdict === "CAUTION" && "border-amber-300",
          facts.verdict === "AVOID" && "border-red-300",
        )}
      >
        <div className="flex flex-wrap items-center gap-2">
          <Badge color={verdict.color}>{verdict.label}</Badge>
          <span className="text-sm text-zinc-500">
            {facts.name} · {formatVnd(facts.price)} · {result.categoryName}
          </span>
        </div>
        <p className="text-sm text-zinc-800">{result.advice}</p>
        <p className="text-xs text-zinc-400">{result.aiGenerated ? "Lời khuyên do AI viết từ các con số bên dưới." : "Lời khuyên mẫu (AI chưa dùng được)."}</p>
      </Card>

      <div className="grid gap-3 md:grid-cols-2">
        <CheckCard title="Trùng đồ" warn={d.warn} ok={!d.found}>
          {!d.found ? (
            <p>Không có món nào tương tự trong tủ đồ.</p>
          ) : (
            <p>
              Bạn đang có “{d.productName}”: còn khoảng {d.percentLeft}% vòng đời ({d.daysLeft >= 0 ? `khoảng ${d.daysLeft} ngày` : `quá ${-d.daysLeft} ngày`}), dự kiến hết{" "}
              {d.runoutOn && formatDate(d.runoutOn)}.
              {!d.warn && " Sắp hết nên mua lại là hợp lý."}
            </p>
          )}
        </CheckCard>

        <CheckCard title="Ngân sách danh mục" warn={b.warn} ok={!b.hasBudget}>
          {!b.hasBudget ? (
            <p>Danh mục này chưa có ngân sách tháng này.</p>
          ) : (
            <p>
              Đã chi {formatVnd(b.spent)} / {formatVnd(b.limit)}. Sau khi mua là {formatVnd(b.spentAfter)}
              {b.warn ? `, vượt ${formatVnd(b.overBy)}.` : ", vẫn trong ngân sách."}
            </p>
          )}
        </CheckCard>

        <CheckCard title={`Khoản sắp trả (${l.windowDays} ngày tới)`} warn={l.warn} ok={l.billsDue === 0}>
          {l.billsDue === 0 ? (
            <p>Không có khoản cố định nào đến hạn trong {l.windowDays} ngày tới.</p>
          ) : (
            <p>
              Số dư {formatVnd(l.balance)} → còn {formatVnd(l.balanceAfter)} sau khi mua, trong khi sắp phải trả {formatVnd(l.billsDue)}
              {l.warn ? ". Có nguy cơ thiếu tiền." : "."}
            </p>
          )}
        </CheckCard>

        <CheckCard title="Tác động mục tiêu" warn={g.warn} ok={!g.hasGoal}>
          {!g.hasGoal ? (
            <p>Chưa có mục tiêu tiết kiệm đang chạy cho tháng này.</p>
          ) : !g.warn ? (
            <p>
              Nằm trong phần dư của tháng ({formatVnd(g.slack)}) nên không làm trễ mục tiêu “{g.goalName}”.
            </p>
          ) : (
            <p>
              Vượt phần dư của tháng {formatVnd(g.overflow)}
              {g.delayDays != null ? `, mục tiêu “${g.goalName}” có thể trễ khoảng ${g.delayDays} ngày.` : `. Tháng này kế hoạch chưa để dành khoản nào nên chưa tính được độ trễ.`}
            </p>
          )}
        </CheckCard>
      </div>
    </div>
  );
}

function CheckCard({ title, warn, ok, children }: { title: string; warn: boolean; ok: boolean; children: React.ReactNode }) {
  return (
    <Card className={clsx("space-y-1", warn && "border-amber-300 bg-amber-50/40")}>
      <div className="flex items-center justify-between gap-2">
        <h3 className="font-medium">{title}</h3>
        <Badge color={warn ? "amber" : "green"}>{warn ? "Lưu ý" : ok ? "Không áp dụng" : "Ổn"}</Badge>
      </div>
      <div className="text-sm text-zinc-700">{children}</div>
    </Card>
  );
}
