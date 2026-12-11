import { useState } from "react";

/** cart = { [menuItemId]: quantity }. `version` bumps on change so the idempotency key can be refreshed. */
export function useCart() {
  const [cart, setCart] = useState({});
  const [version, setVersion] = useState(0);

  const change = (id, delta) => {
    setVersion((v) => v + 1);
    setCart((c) => {
      const q = Math.max(0, Math.min(50, (c[id] || 0) + delta)); // backend max is 50
      const next = { ...c, [id]: q };
      if (!q) delete next[id];
      return next;
    });
  };
  return { cart, change, version };
}
