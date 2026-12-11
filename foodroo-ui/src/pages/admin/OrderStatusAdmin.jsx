import { useState } from "react";
import { orderService } from "../../services/orderService.js";
import { label } from "../../utils/format.js";

const STEPS = ["PREPARING", "OUT_FOR_DELIVERY", "DELIVERED"];

// Backend has no "list all orders" endpoint, so admins update by order id.
export default function OrderStatusAdmin({ run }) {
  const [id, setId] = useState("");
  const [status, setStatus] = useState(STEPS[0]);

  const submit = (e) => {
    e.preventDefault();
    run(() => orderService.updateStatus(id, status), `Order #${id} is now ${label(status)}`);
  };

  return (
    <section>
      <h2>Update order status</h2>
      <form className="filters" onSubmit={submit}>
        <input className="input" type="number" min="1" placeholder="Order ID" value={id} onChange={(e) => setId(e.target.value)} required />
        <select className="input" value={status} onChange={(e) => setStatus(e.target.value)}>
          {STEPS.map((s) => <option key={s} value={s}>{label(s)}</option>)}
        </select>
        <button className="btn">Update</button>
      </form>
      <p className="muted">Orders move paid → preparing → out for delivery → delivered.</p>
    </section>
  );
}
