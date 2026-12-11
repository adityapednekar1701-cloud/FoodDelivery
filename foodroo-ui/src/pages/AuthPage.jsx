import { useState } from "react";
import { Link, Navigate, useNavigate } from "react-router-dom";
import { useAuth } from "../context/AuthContext.jsx";
import ErrorMessage from "../components/ErrorMessage.jsx";

export default function AuthPage({ mode }) {
  const isRegister = mode === "register";
  const { isAuthed, login, register } = useAuth();
  const navigate = useNavigate();
  const [f, setF] = useState({ userName: "", userEmail: "", userPassword: "" });
  const [err, setErr] = useState("");
  const [busy, setBusy] = useState(false);
  const set = (k) => (e) => setF({ ...f, [k]: e.target.value });

  if (isAuthed) return <Navigate to="/" replace />;

  async function submit(e) {
    e.preventDefault();
    setErr(""); setBusy(true);
    try {
      if (isRegister) await register(f);
      else await login(f.userEmail, f.userPassword);
      navigate("/");
    } catch (ex) { setErr(ex.message); }
    setBusy(false);
  }

  return (
    <div className="auth">
      <h1 style={{ color: "var(--teal-dark)" }}>foodroo</h1>
      <h2>{isRegister ? "Create your account" : "Log in"}</h2>
      <form onSubmit={submit}>
        {isRegister && <input className="input" placeholder="Name (3+ characters)" value={f.userName} onChange={set("userName")} required minLength={3} maxLength={50} />}
        <input className="input" type="email" placeholder="Email" value={f.userEmail} onChange={set("userEmail")} required />
        <input className="input" type="password" placeholder="Password (8+ characters)" value={f.userPassword} onChange={set("userPassword")} required minLength={8} maxLength={72} />
        <ErrorMessage message={err} />
        <button className="btn" disabled={busy}>{isRegister ? "Sign up" : "Log in"}</button>
      </form>
      <p className="muted">
        {isRegister ? "Already have an account? " : "New here? "}
        <Link className="link" to={isRegister ? "/login" : "/register"}>{isRegister ? "Log in" : "Create an account"}</Link>
      </p>
    </div>
  );
}
