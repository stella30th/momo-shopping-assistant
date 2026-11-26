export function PagePlaceholder({ title, spec }: { title: string; spec: string }) {
  return (
    <section>
      <h1 className="text-2xl font-semibold">{title}</h1>
      <p className="mt-2 text-sm text-zinc-500">Chưa triển khai — xem docs/MVP_SPEC.md mục {spec}.</p>
    </section>
  );
}
