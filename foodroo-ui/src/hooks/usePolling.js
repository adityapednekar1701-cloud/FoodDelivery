import { useEffect, useRef } from "react";

/** Calls fn every `ms` milliseconds while the browser tab is visible. */
export function usePolling(fn, ms = 5000) {
  const saved = useRef(fn);
  useEffect(() => { saved.current = fn; });
  useEffect(() => {
    const t = setInterval(() => { if (!document.hidden) saved.current(); }, ms);
    return () => clearInterval(t);
  }, [ms]);
}