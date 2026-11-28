import { Navigate, Outlet, useLocation } from "react-router-dom";
import { useAuth } from "../auth/AuthContext";
export default function ProtectedRoute({ admin = false }: { admin?: boolean }) {
  const { user, loading } = useAuth(),
    location = useLocation();
  if (loading) return <div className="empty-state">Loading your campus…</div>;
  if (!user) return <Navigate to="/login" replace state={{ from: location }} />;
  if (admin && user.role !== "ADMIN") return <Navigate to="/home" replace />;
  return <Outlet />;
}
