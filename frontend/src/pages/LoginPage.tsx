import { useState } from "react";
import { Link, useLocation, useNavigate } from "react-router-dom";
import { GraduationCap, Mail, Lock } from "lucide-react";
import { useAuth } from "../auth/AuthContext";
export default function LoginPage() {
  const { login } = useAuth(),
    nav = useNavigate(),
    loc = useLocation();
  const [f, setF] = useState({
      email: "",
      password: "",
      universitySlug: "demo-university",
    }),
    [error, setError] = useState("");
  async function submit(e: React.FormEvent) {
    e.preventDefault();
    try {
      await login(f.email, f.password, f.universitySlug);
      nav((loc.state as any)?.from?.pathname || "/home", { replace: true });
    } catch (e) {
      setError(e instanceof Error ? e.message : "Login failed");
    }
  }
  return (
    <AuthFrame
      title="Good to see you again."
      subtitle="Sign in to catch up with your campus."
    >
      <form onSubmit={submit}>
        <label>
          University
          <select
            value={f.universitySlug}
            onChange={(e) => setF({ ...f, universitySlug: e.target.value })}
          >
            <option value="demo-university">Demo University</option>
            <option value="iit-delhi">IIT Delhi</option>
            <option value="bits-pilani">BITS Pilani</option>
          </select>
        </label>
        <label>
          University email
          <input
            type="email"
            required
            value={f.email}
            onChange={(e) => setF({ ...f, email: e.target.value })}
            placeholder="you@university.edu"
          />
        </label>
        <label>
          Password
          <input
            type="password"
            required
            value={f.password}
            onChange={(e) => setF({ ...f, password: e.target.value })}
          />
        </label>
        {error && <p className="error">{error}</p>}
        <button className="btn primary full">Sign in</button>
      </form>
      <p className="muted">
        New here? <Link to="/signup">Create an account</Link>
      </p>
    </AuthFrame>
  );
}
export function AuthFrame({
  title,
  subtitle,
  children,
}: {
  title: string;
  subtitle: string;
  children: any;
}) {
  return (
    <div className="auth-screen">
      <div className="auth-art">
        <div className="auth-brand">
          <GraduationCap /> collegedaddy
        </div>
        <div className="art-copy">
          <span className="eyebrow">YOUR CAMPUS. YOUR COMMUNITY.</span>
          <h1>
            College life,
            <br />
            <em>more connected.</em>
          </h1>
          <p>
            Find your people, share what matters and make the most of campus
            life.
          </p>
        </div>
      </div>
      <div className="auth-panel">
        <div className="auth-box">
          <span className="eyebrow">WELCOME TO COLLEGEDADDY</span>
          <h2>{title}</h2>
          <p>{subtitle}</p>
          {children}
        </div>
      </div>
    </div>
  );
}
