import { useEffect, useState } from "react";
import { request } from "../api/http";
export default function SettingsPage() {
  const [s, setS] = useState({
      profile_visibility: "CAMPUS",
      message_privacy: "CAMPUS",
      email_notifications: true,
      push_notifications: true,
    }),
    [notice, setNotice] = useState("");
  useEffect(() => {
    request<any>("/api/v1/settings").then(setS);
  }, []);
  async function save() {
    try {
      await request("/api/v1/settings", {
        method: "PATCH",
        body: {
          profileVisibility: s.profile_visibility,
          messagePrivacy: s.message_privacy,
          emailNotifications: s.email_notifications,
          pushNotifications: s.push_notifications,
        },
      });
      setNotice("Settings saved successfully.");
    } catch (e) {
      setNotice(e instanceof Error ? e.message : "Save failed");
    }
  }
  return (
    <section className="subpage narrow">
      <span className="eyebrow">YOUR ACCOUNT</span>
      <h1>Settings</h1>
      <p className="muted">Manage privacy and notifications.</p>
      <div className="settings-card">
        <h3>Privacy</h3>
        <label>
          Profile visibility
          <select
            value={s.profile_visibility}
            onChange={(e) => setS({ ...s, profile_visibility: e.target.value })}
          >
            <option value="CAMPUS">Campus members</option>
            <option value="PRIVATE">Private</option>
          </select>
        </label>
        <label>
          Who can message you
          <select
            value={s.message_privacy}
            onChange={(e) => setS({ ...s, message_privacy: e.target.value })}
          >
            <option value="CAMPUS">All campus members</option>
            <option value="FOLLOWING">People you follow</option>
            <option value="NOBODY">Nobody</option>
          </select>
        </label>
      </div>
      <div className="settings-card">
        <h3>Notifications</h3>
        {(["email_notifications", "push_notifications"] as const).map((k) => (
          <label className="toggle-row" key={k}>
            <span>
              <b>
                {k === "email_notifications"
                  ? "Email notifications"
                  : "Push notifications"}
              </b>
            </span>
            <input
              type="checkbox"
              checked={s[k]}
              onChange={(e) => setS({ ...s, [k]: e.target.checked })}
            />
          </label>
        ))}
      </div>
      <button className="btn primary" onClick={() => void save()}>
        Save settings
      </button>
      {notice && <p className="muted">{notice}</p>}
    </section>
  );
}
