import { useState } from "react";
import ErrorMessage from "../../components/ErrorMessage.jsx";
import RestaurantAdmin from "./RestaurantAdmin.jsx";
import MenuAdmin from "./MenuAdmin.jsx";
import OrderStatusAdmin from "./OrderStatusAdmin.jsx";

export default function AdminPage() {
  const [selected, setSelected] = useState(null);
  const [msg, setMsg] = useState("");
  const [err, setErr] = useState("");

  // Shared runner: clears messages, runs the call, shows success or error
  const run = async (fn, ok) => {
    setErr(""); setMsg("");
    try { await fn(); if (ok) setMsg(ok); return true; }
    catch (e) { setErr(e.message); return false; }
  };

  return (
    <>
      <h1>Admin</h1>
      <ErrorMessage message={err} />
      {msg && <p style={{ color: "var(--teal-dark)", fontWeight: 700 }}>{msg}</p>}
      <RestaurantAdmin run={run} onSelect={setSelected} selectedId={selected?.id} />
      {selected && <MenuAdmin key={selected.id} restaurant={selected} run={run} />}
      <OrderStatusAdmin run={run} />
    </>
  );
}
