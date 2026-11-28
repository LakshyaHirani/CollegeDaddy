import {
  createContext,
  useContext,
  useEffect,
  useState,
  ReactNode,
} from "react";
import { request } from "../api/http";
import { User } from "../types";
type AuthValue = {
  user: User | null;
  loading: boolean;
  login: (
    email: string,
    password: string,
    universitySlug: string,
  ) => Promise<void>;
  signup: (
    fullName: string,
    email: string,
    password: string,
    universitySlug: string,
  ) => Promise<void>;
  logout: () => void;
  refresh: () => Promise<void>;
};
const AuthContext = createContext<AuthValue | null>(null);
export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<User | null>(null),
    [loading, setLoading] = useState(true);
  const refresh = async () => {
    if (!localStorage.getItem("cd_token")) {
      setUser(null);
      setLoading(false);
      return;
    }
    try {
      setUser(await request<User>("/api/v1/me"));
    } catch {
      localStorage.removeItem("cd_token");
      setUser(null);
    } finally {
      setLoading(false);
    }
  };
  useEffect(() => {
    void refresh();
  }, []);
  const accept = (r: any) => {
    localStorage.setItem("cd_token", r.token);
    return refresh();
  };
  const login = async (
    email: string,
    password: string,
    universitySlug: string,
  ) =>
    accept(
      await request("/api/v1/auth/login", {
        body: { email, password, universitySlug },
      }),
    );
  const signup = async (
    fullName: string,
    email: string,
    password: string,
    universitySlug: string,
  ) =>
    accept(
      await request("/api/v1/auth/register", {
        body: { fullName, email, password, universitySlug },
      }),
    );
  const logout = () => {
    localStorage.removeItem("cd_token");
    setUser(null);
  };
  return (
    <AuthContext.Provider
      value={{ user, loading, login, signup, logout, refresh }}
    >
      {children}
    </AuthContext.Provider>
  );
}
export function useAuth() {
  const value = useContext(AuthContext);
  if (!value) throw new Error("useAuth must be inside AuthProvider");
  return value;
}
