import { useEffect, useState } from "react";
import { request } from "../api/http";
export default function AdminPage() {
  const [users, setUsers] = useState<any[]>([]),
    [error, setError] = useState("");
  useEffect(() => {
    request<any[]>("/api/v1/admin/users")
      .then(setUsers)
      .catch((e) => setError(e.message));
  }, []);
  async function toggle(u: any) {
    const action = u.account_status === "ACTIVE" ? "SUSPEND" : "REACTIVATE";
    try {
      await request("/api/v1/admin/users/" + u.id + "/suspend", {
        method: "POST",
        body: { action, reason: "Admin moderation action" },
      });
      setUsers((old) =>
        old.map((x) =>
          x.id === u.id
            ? {
                ...x,
                account_status: action === "SUSPEND" ? "SUSPENDED" : "ACTIVE",
              }
            : x,
        ),
      );
    } catch (e) {
      setError(e instanceof Error ? e.message : "Action failed");
    }
  }
  return (
    <section className="subpage">
      <span className="eyebrow">CAMPUS CONTROL ROOM</span>
      <h1>Admin console</h1>
      <p className="muted">Manage student accounts and community safety.</p>
      {error && <p className="error">{error}</p>}
      <div className="settings-card">
        <h3>Student accounts</h3>
        {users.map((u) => (
          <div className="admin-user" key={u.id}>
            <span className="avatar">{u.full_name?.slice(0, 1)}</span>
            <span>
              <b>{u.full_name}</b>
              <small>
                {u.email} · {u.role} · {u.account_status}
              </small>
            </span>
            <button
              className="btn outline small"
              onClick={() => void toggle(u)}
            >
              {u.account_status === "ACTIVE" ? "Suspend" : "Reactivate"}
            </button>
          </div>
        ))}
      </div>
    </section>
  );
}
