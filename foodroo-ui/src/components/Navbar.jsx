import { useCallback, useEffect, useState } from "react";
import { NavLink, Link, useLocation } from "react-router-dom";
import { useAuth } from "../context/AuthContext.jsx";
import { notificationService } from "../services/notificationService.js";

const tab = ({ isActive }) => `tab ${isActive ? "on" : ""}`;

export default function Navbar() {
  const { isAdmin, logout } = useAuth();
  const [unread, setUnread] = useState(0);
  const { pathname } = useLocation();

  const refresh = useCallback(() => {
    notificationService.unreadCount().then((d) => setUnread(d.unreadCount)).catch(() => {});
  }, []);
  useEffect(() => { refresh(); }, [pathname, refresh]);
  useEffect(() => {
    const t = setInterval(refresh, 10000); // events arrive a moment after the action, so poll
    return () => clearInterval(t);
  }, [refresh]);
  useEffect(() => {
    window.addEventListener("notifications:changed", refresh);
    return () => window.removeEventListener("notifications:changed", refresh);
  }, [refresh]);

  return (
    <header className="top">
      <div className="top-in">
        <Link to="/" className="logo" style={{ color: "inherit", textDecoration: "none" }}>foodroo</Link>
        <NavLink to="/" end className={tab}>Browse</NavLink>
        <NavLink to="/orders" className={tab}>Orders</NavLink>
        <NavLink to="/payments" className={tab}>Payments</NavLink>
        <NavLink to="/notifications" className={tab}>
          Alerts{unread > 0 && <span className="dot">{unread}</span>}
        </NavLink>
        {isAdmin && <NavLink to="/admin" className={tab}>Admin</NavLink>}
        <NavLink to="/account" className={tab}>Account</NavLink>
        <button className="tab" onClick={logout}>Log out</button>
      </div>
    </header>
  );
}
