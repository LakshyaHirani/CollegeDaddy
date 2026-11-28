import { useEffect, useState } from "react";
import { request } from "../api/http";
import { useAuth } from "../auth/AuthContext";
import { User } from "../types";
export default function ProfilePage() {
  const { user, refresh } = useAuth();
  const [p, setP] = useState<User | null>(null),
    [edit, setEdit] = useState(false),
    [form, setForm] = useState({
      fullName: "",
      headline: "",
      bio: "",
      avatarUrl: "",
    }),
    [message, setMessage] = useState("");
  useEffect(() => {
    request<User>("/api/v1/me").then((x) => {
      setP(x);
      setForm({
        fullName: x.full_name || x.fullName || "",
        headline: x.headline || "",
        bio: x.bio || "",
        avatarUrl: x.avatar_url || x.avatarUrl || "",
      });
    });
  }, []);
  async function save(e: React.FormEvent) {
    e.preventDefault();
    try {
      const x = await request<User>("/api/v1/me", {
        method: "PATCH",
        body: form,
      });
      setP(x);
      setEdit(false);
      await refresh();
      setMessage("Profile saved");
    } catch (e) {
      setMessage(e instanceof Error ? e.message : "Could not save profile");
    }
  }
  if (!p) return <div className="empty-state">Loading profile…</div>;
  return (
    <section className="subpage">
      <div className="profile-cover">
        <div className="cover-pattern">✳</div>
      </div>
      <div className="profile-main">
        <div className="avatar xl">
          {(p.full_name || p.fullName || "S").slice(0, 1)}
        </div>
        <div className="profile-buttons">
          <button className="btn outline" onClick={() => setEdit(!edit)}>
            {edit ? "Cancel" : "Edit profile"}
          </button>
        </div>
        <h1>{p.full_name || p.fullName}</h1>
        <p className="muted">{p.headline || "Add a headline about yourself"}</p>
        <p className="profile-bio">
          {p.bio || "Your bio is waiting to be written."}
        </p>
        <div className="profile-meta">
          <span>{p.university_name || p.universityName}</span>
          <span>{p.email}</span>
        </div>
        {message && <p>{message}</p>}
        {edit && (
          <form className="edit-form" onSubmit={save}>
            <h3>Edit profile</h3>
            <label>
              Full name
              <input
                required
                value={form.fullName}
                onChange={(e) => setForm({ ...form, fullName: e.target.value })}
              />
            </label>
            <label>
              Headline
              <input
                maxLength={140}
                value={form.headline}
                onChange={(e) => setForm({ ...form, headline: e.target.value })}
              />
            </label>
            <label>
              Bio
              <textarea
                rows={4}
                maxLength={500}
                value={form.bio}
                onChange={(e) => setForm({ ...form, bio: e.target.value })}
              />
            </label>
            <label>
              Avatar URL
              <input
                value={form.avatarUrl}
                onChange={(e) =>
                  setForm({ ...form, avatarUrl: e.target.value })
                }
              />
            </label>
            <button className="btn primary">Save changes</button>
          </form>
        )}
      </div>
    </section>
  );
}
