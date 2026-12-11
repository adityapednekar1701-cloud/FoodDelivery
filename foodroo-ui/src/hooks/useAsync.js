import { useCallback, useEffect, useRef, useState } from "react";

/** Runs an async loader on mount / when deps change. Returns { data, error, loading, reload, refresh }.
 *  reload()  = visible reload (shows Loading, reports errors)
 *  refresh() = silent background reload (keeps the current data, ignores failures)
 *  Only the latest call may update state, so a slow earlier response can't overwrite a newer one. */
export function useAsync(loader, deps = []) {
  const [state, setState] = useState({ data: null, error: "", loading: true });
  const latest = useRef(0);

  const run = useCallback(async (silent = false) => {
    const id = ++latest.current;
    if (!silent) setState((s) => ({ ...s, loading: true, error: "" }));
    try {
      const data = await loader();
      if (id === latest.current) setState({ data, error: "", loading: false });
    } catch (e) {
      if (id !== latest.current || silent) return; // a failed background refresh isn't worth an error
      setState({ data: null, error: e.message, loading: false });
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, deps);

  useEffect(() => { run(); return () => { latest.current++; }; }, [run]);

  const reload = useCallback(() => run(false), [run]);
  const refresh = useCallback(() => run(true), [run]);
  return { ...state, reload, refresh };
}