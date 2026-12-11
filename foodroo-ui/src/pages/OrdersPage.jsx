import { useEffect, useRef, useState } from "react";
import { orderService } from "../services/orderService.js";
import { openRazorpayCheckout } from "../services/razorpayCheckout.js";
import { useAsync } from "../hooks/useAsync.js";
import { usePolling } from "../hooks/usePolling.js";
import { dateTime, money, newKey } from "../utils/format.js";
import ErrorMessage from "../components/ErrorMessage.jsx";
import Loading from "../components/Loading.jsx";
import Pill from "../components/Pill.jsx";

const tone = (s) => (s === "CANCELLED" ? "bad" : s === "PLACED" ? "closed" : "");

const CONFIRMING =
  "Your payment went through. We're confirming it now, and this page will update in a few seconds. Please don't pay again.";

export default function OrdersPage() {
  const { data, error, loading, refresh } = useAsync(() => orderService.list(), []);
  const [actionErr, setActionErr] = useState("");
  const [notice, setNotice] = useState(null); // { orderId, text }: informational, not an error
  const [busyId, setBusyId] = useState(null);
  const payKeys = useRef({}); // one stable key per order, so a retry reuses the same Razorpay order

  // The backend's Razorpay webhook can mark an order PAID without this page doing anything,
  // and admins move orders along, so keep the list fresh.
  usePolling(refresh, 5000);

  // Drop the "confirming" notice once that order has moved on from PLACED
  useEffect(() => {
    if (!notice || !data) return;
    const o = data.find((x) => x.id === notice.orderId);
    if (o && o.status !== "PLACED") setNotice(null);
  }, [data, notice]);

  async function act(id, fn) {
    setActionErr(""); setNotice(null); setBusyId(id);
    try { await fn(); } catch (e) { setActionErr(e.message); }
    setBusyId(null);
    refresh();
  }

  const pay = (o) => act(o.id, async () => {
    payKeys.current[o.id] ||= newKey();

    // 1. backend creates (or reuses) the Razorpay order
    const init = await orderService.initiateRazorpay(o.id, payKeys.current[o.id]);

    // 2. Razorpay popup: user picks UPI / card / netbanking and pays
    const r = await openRazorpayCheckout({ ...init, description: `Order #${o.id}` });

    // 3. backend verifies the signature and marks the order PAID
    try {
      await orderService.confirmRazorpay(o.id, {
        razorpayOrderId: r.razorpay_order_id,
        razorpayPaymentId: r.razorpay_payment_id,
        razorpaySignature: r.razorpay_signature,
      });
    } catch (e) {
      if (e.status === 0 || e.status >= 500) {
        // The money is taken and Razorpay's webhook will finish the job, so wait instead of alarming the user
        setNotice({ orderId: o.id, text: CONFIRMING });
        return;
      }
      throw e;
    }
    delete payKeys.current[o.id];
  });
  const cancel = (o) => act(o.id, () => orderService.cancel(o.id));

  return (
    <>
      <h1>Your orders</h1>
      <ErrorMessage message={error || actionErr} />
      {notice && <p style={{ color: "var(--teal-dark)", fontWeight: 700 }}>{notice.text}</p>}
      {loading && <Loading />}
      {data?.length === 0 && <p className="muted">No orders yet. Pick a restaurant to get started.</p>}
      <div style={{ display: "grid", gap: 16 }}>
        {(data || []).map((o) => (
          <div className="card" key={o.id}>
            <div className="row">
              <div className="grow"><strong>Order #{o.id}</strong><div className="muted">{dateTime(o.createdAt)}</div></div>
              <Pill tone={tone(o.status)}>{o.status}</Pill>
            </div>
            {o.items.map((i, idx) => (
              <div className="row" key={`${i.menuItemId}-${idx}`}>
                <div className="grow">{i.quantity} × {i.itemName}</div><div>{money(i.lineTotal)}</div>
              </div>
            ))}
            <div className="row" style={{ flexWrap: "wrap" }}>
              <div className="grow"><strong>Total {money(o.totalAmount)}</strong><div className="muted">{o.deliveryAddress}</div></div>
              {o.status === "PLACED" && (
                <button className="btn sm" disabled={busyId === o.id} onClick={() => pay(o)}>Pay with Razorpay</button>
              )}
              {(o.status === "PLACED" || o.status === "PAID") && (
                <button className="btn ghost sm" disabled={busyId === o.id} onClick={() => cancel(o)}>Cancel</button>
              )}
            </div>
          </div>
        ))}
      </div>
    </>
  );
}