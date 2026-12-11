import { userService } from "../services/userService.js";
import { useAsync } from "../hooks/useAsync.js";
import ErrorMessage from "../components/ErrorMessage.jsx";
import Loading from "../components/Loading.jsx";
import Pill from "../components/Pill.jsx";

export default function AccountPage() {
  const { data: me, error, loading } = useAsync(() => userService.me(), []);
  return (
    <>
      <h1>Account</h1>
      <ErrorMessage message={error} />
      {loading && <Loading />}
      {me && (
        <div className="card">
          <div className="row"><div className="grow muted">Name</div><div>{me.userName}</div></div>
          <div className="row"><div className="grow muted">Email</div><div>{me.userEmail}</div></div>
          <div className="row"><div className="grow muted">Role</div><Pill>{me.role}</Pill></div>
        </div>
      )}
    </>
  );
}
