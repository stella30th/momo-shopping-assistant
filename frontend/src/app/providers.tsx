"use client";

import { MutationCache, QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { useEffect, useRef, useState } from "react";
import { ToastProvider, useToast } from "@/components/toast";

declare module "@tanstack/react-query" {
  interface Register {
    /** `successMessage`: shown as a toast when the mutation succeeds. */
    mutationMeta: { successMessage?: string };
  }
}

function QueryProvider({ children }: { children: React.ReactNode }) {
  const toast = useToast();
  // The client is created once, so it reads the latest toast function through a ref.
  const toastRef = useRef(toast);
  useEffect(() => {
    toastRef.current = toast;
  }, [toast]);

  const [client] = useState(
    () =>
      new QueryClient({
        defaultOptions: { queries: { staleTime: 30_000, retry: 1 } },
        mutationCache: new MutationCache({
          onSuccess: (_data, _vars, _ctx, mutation) => {
            const message = mutation.meta?.successMessage;
            if (message) toastRef.current(message);
          },
        }),
      }),
  );
  return <QueryClientProvider client={client}>{children}</QueryClientProvider>;
}

export function Providers({ children }: { children: React.ReactNode }) {
  return (
    <ToastProvider>
      <QueryProvider>{children}</QueryProvider>
    </ToastProvider>
  );
}
