import { useState } from "react";
import { notificationService } from "../services/notificationService.js";
import { useAsync } from "../hooks/useAsync.js";
import { usePolling } from "../hooks/usePolling.js";
import { dateTime } from "../utils/format.js";
import ErrorMessage from "../components/ErrorMessage.jsx";
import Loading from "../components/Loading.jsx";

export default function NotificationsPage() {
  const [unreadOnly, setUnreadOnly] = useState(false);
  const { data, error, loading, refresh } = useAsync(() => notificationService.list(unreadOnly), [unreadOnly]);
  const [actionErr, setActionErr] = useState("");
  usePolling(refresh, 10000);

  async function read(n) {
    setActionErr("");
    try {
      await notificationService.markRead(n.id);
      window.dispatchEvent(new Event("notifications:changed"));
      refresh();
    } catch (e) { setActionErr(e.message); }
  }

  return (
    <>
      <h1>Alerts</h1>
      <label className="muted" style={{ display: "flex", gap: 8, marginBottom: 16 }}>
        <input type="checkbox" checked={unreadOnly} onChange={(e) => setUnreadOnly(e.target.checked)} /> Unread only
      </label>
      <ErrorMessage message={error || actionErr} />
      {loading && <Loading />}
      {data?.length === 0 && <p className="muted">Nothing yet. Order updates show up here.</p>}
      <div className="card">
        {(data || []).map((n) => (
          <div className={`row ${n.read ? "" : "unread"}`} key={n.id}>
            <div className="grow"><div>{n.message}</div><div className="muted">{dateTime(n.createdAt)}</div></div>
            {!n.read && <button className="btn ghost sm" onClick={() => read(n)}>Mark as read</button>}
          </div>
        ))}
      </div>
    </>
  );
}