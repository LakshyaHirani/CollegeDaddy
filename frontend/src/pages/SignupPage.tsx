import { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { useAuth } from "../auth/AuthContext";
import { AuthFrame } from "./LoginPage";
export default function SignupPage() {
  const { signup } = useAuth(),
    nav = useNavigate();
  const [f, setF] = useState({
      fullName: "",
      email: "",
      password: "",
      universitySlug: "demo-university",
    }),
    [error, setError] = useState("");
  async function submit(e: React.FormEvent) {
    e.preventDefault();
    try {
      await signup(f.fullName, f.email, f.password, f.universitySlug);
      nav("/home", { replace: true });
    } catch (e) {
      setError(e instanceof Error ? e.message : "Signup failed");
    }
  }
  return (
    <AuthFrame
      title="Find your campus people."
      subtitle="Create your student account to get started."
    >
      <form onSubmit={submit}>
        <label>
          Full name
          <input
            required
            value={f.fullName}
            onChange={(e) => setF({ ...f, fullName: e.target.value })}
          />
        </label>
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
          />
        </label>
        <label>
          Password
          <input
            type="password"
            minLength={10}
            maxLength={72}
            required
            value={f.password}
            onChange={(e) => setF({ ...f, password: e.target.value })}
          />
        </label>
        {error && <p className="error">{error}</p>}
        <button className="btn primary full">Create student account</button>
      </form>
      <p className="muted">
        Already a member? <Link to="/login">Sign in</Link>
      </p>
    </AuthFrame>
  );
}
