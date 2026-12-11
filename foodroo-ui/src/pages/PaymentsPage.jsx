import { paymentService } from "../services/paymentService.js";
import { useAsync } from "../hooks/useAsync.js";
import { usePolling } from "../hooks/usePolling.js";
import { dateTime, label, money } from "../utils/format.js";
import ErrorMessage from "../components/ErrorMessage.jsx";
import Loading from "../components/Loading.jsx";
import Pill from "../components/Pill.jsx";

const tone = (s) => (s === "FAILED" ? "bad" : s === "SUCCESS" ? "" : "closed");

export default function PaymentsPage() {
  const { data, error, loading, refresh } = useAsync(() => paymentService.list(), []);
  usePolling(refresh, 10000);

  return (
    <>
      <h1>Payments</h1>
      <ErrorMessage message={error} />
      {loading && <Loading />}
      {data?.length === 0 && <p className="muted">No payments yet. Pay for an order to see it here.</p>}
      <div className="card">
        {(data || []).map((p) => (
          <div className="row" key={p.id}>
            <div className="grow">
              <strong>Order #{p.orderId}</strong> · {money(p.amount)}
              <div className="muted">{label(p.method)} · {dateTime(p.createdAt)}{p.failureReason ? ` · ${p.failureReason}` : ""}</div>
            </div>
            <Pill tone={tone(p.status)}>{p.status}</Pill>
          </div>
        ))}
      </div>
    </>
  );
}