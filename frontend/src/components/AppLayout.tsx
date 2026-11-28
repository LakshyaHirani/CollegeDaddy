import { NavLink, Outlet, useNavigate } from "react-router-dom";
import {
  GraduationCap,
  Home,
  MessageCircle,
  Settings,
  UserCircle,
  Shield,
  LogOut,
  Menu,
  Search,
} from "lucide-react";
import { useAuth } from "../auth/AuthContext";
import { useState } from "react";
export default function AppLayout() {
  const { user, logout } = useAuth(),
    navigate = useNavigate(),
    [menu, setMenu] = useState(false);
  return (
    <div className="app-shell">
      <aside className={"side " + (menu ? "show" : "")}>
        <div className="brand">
          <span className="brand-icon">
            <GraduationCap />
          </span>
          <span>
            college<span className="purple">daddy</span>
            <small>CAMPUS, CONNECTED</small>
          </span>
        </div>
        <div className="campus-switch">
          <span className="campus-mark">
            <GraduationCap />
          </span>
          <span>
            <b>
              {user?.university_name ||
                user?.universityName ||
                "Your university"}
            </b>
            <small>Campus community</small>
          </span>
        </div>
        <div className="side-label">YOUR SPACE</div>
        <NavLink
          className={({ isActive }) => "nav-item " + (isActive ? "active" : "")}
          to="/home"
        >
          <Home size={19} />
          Home
        </NavLink>
        <NavLink
          className={({ isActive }) => "nav-item " + (isActive ? "active" : "")}
          to="/messages"
        >
          <MessageCircle size={19} />
          Messages
        </NavLink>
        <NavLink
          className={({ isActive }) => "nav-item " + (isActive ? "active" : "")}
          to="/profile"
        >
          <UserCircle size={19} />
          My profile
        </NavLink>
        <NavLink
          className={({ isActive }) => "nav-item " + (isActive ? "active" : "")}
          to="/settings"
        >
          <Settings size={19} />
          Settings
        </NavLink>
        {user?.role === "ADMIN" && (
          <NavLink
            className={({ isActive }) =>
              "nav-item " + (isActive ? "active" : "")
            }
            to="/admin"
          >
            <Shield size={19} />
            Admin
          </NavLink>
        )}
        <div className="side-bottom">
          <div className="verified">
            <Shield size={18} />
            <b>Campus community</b>
            <p>A shared space for your university.</p>
          </div>
          <button
            className="account"
            onClick={() => {
              logout();
              navigate("/login");
            }}
          >
            <LogOut size={16} />
            Sign out
          </button>
          <div className="mini-user">
            <span className="avatar">
              {(user?.full_name || user?.fullName || "S").slice(0, 1)}
            </span>
            <span>
              <b>{user?.full_name || user?.fullName}</b>
              <small>{user?.role}</small>
            </span>
          </div>
        </div>
      </aside>
      <main className="main">
        <header className="topbar">
          <button className="hamburger" onClick={() => setMenu(!menu)}>
            <Menu />
          </button>
          <div className="crumb">
            CollegeDaddy <span>/</span>
            <b>Campus</b>
          </div>
          <div className="top-actions">
            <button className="icon-btn" onClick={() => navigate("/messages")}>
              <MessageCircle />
            </button>
            <button className="top-avatar" onClick={() => navigate("/profile")}>
              <span className="avatar">
                {(user?.full_name || user?.fullName || "S").slice(0, 1)}
              </span>
            </button>
          </div>
        </header>
        <div className="page-wrap">
          <Outlet />
        </div>
      </main>
    </div>
  );
}
