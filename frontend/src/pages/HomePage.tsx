import { useCallback, useEffect, useRef, useState } from "react";
import { Plus, Search, RefreshCw, SlidersHorizontal } from "lucide-react";
import { request } from "../api/http";
import { Post } from "../types";
import { useAuth } from "../auth/AuthContext";
import { useNavigate } from "react-router-dom";
import PostCard from "../components/PostCard";
export default function HomePage() {
  const { user } = useAuth(),
    nav = useNavigate();
  const [posts, setPosts] = useState<Post[]>([]),
    [draft, setDraft] = useState(""),
    [query, setQuery] = useState(""),
    [cursor, setCursor] = useState(""),
    [more, setMore] = useState(true),
    [busy, setBusy] = useState(false),
    [error, setError] = useState("");
  const load = useCallback(
    async (reset = false) => {
      const data = await request<Post[]>(
        "/api/v1/feed?size=20" +
          (!reset && cursor ? "&before=" + encodeURIComponent(cursor) : ""),
      );
      setPosts((old) => (reset ? data : [...old, ...data]));
      setMore(data.length === 20);
      if (data.length) setCursor(data[data.length - 1].created_at);
    },
    [cursor],
  );
  useEffect(() => {
    void load(true).catch((e) => setError(e.message));
  }, []);
  useEffect(() => {
    const node = sentinel.current;
    if (!node || !more) return;
    const observer = new IntersectionObserver(
      (entries) => {
        if (entries[0].isIntersecting && !busy) {
          setBusy(true);
          void load()
            .catch((e) => setError(e.message))
            .finally(() => setBusy(false));
        }
      },
      { rootMargin: "250px" },
    );
    observer.observe(node);
    return () => observer.disconnect();
  }, [load, more, busy]);
  async function publish(e: React.FormEvent) {
    e.preventDefault();
    if (!draft.trim()) return;
    const p = await request<Post>("/api/v1/posts", {
      body: { content: draft },
    });
    setPosts((x) => [
      {
        ...p,
        author_id: user!.id,
        author_name: user!.full_name || user!.fullName || "",
        like_count: 0,
        comment_count: 0,
        liked: false,
      },
      ...x,
    ]);
    setDraft("");
  }
  const filtered = posts.filter((p) =>
    (p.content + p.author_name).toLowerCase().includes(query.toLowerCase()),
  );
  return (
    <>
      <section className="welcome">
        <div>
          <span className="eyebrow">THE CAMPUS EXCHANGE</span>
          <h1>
            Your campus, <em>in the loop.</em>
          </h1>
          <p>Discover what your people are thinking, making and sharing.</p>
        </div>
      </section>
      <div className="feed-layout">
        <section className="feed-column">
          <div
            className="top-search"
            style={{ width: "100%", marginBottom: 16 }}
          >
            <Search />
            <input
              value={query}
              onChange={(e) => setQuery(e.target.value)}
              placeholder="Search your campus feed…"
            />
          </div>
          <form className="composer" onSubmit={publish}>
            <div className="composer-top">
              <div className="avatar">
                {(user?.full_name || user?.fullName || "S").slice(0, 1)}
              </div>
              <textarea
                rows={2}
                value={draft}
                onChange={(e) => setDraft(e.target.value)}
                placeholder="What's happening on campus?"
              />
            </div>
            <div className="composer-bottom">
              <span>Share with your campus community</span>
              <button className="btn primary" disabled={!draft.trim()}>
                <Plus size={16} />
                Share post
              </button>
            </div>
          </form>
          <div className="feed-heading">
            <div>
              <h2>Your feed</h2>
              <p>Updates from people you follow</p>
            </div>
            <span className="filter-btn">
              <SlidersHorizontal size={15} />
              Latest
            </span>
          </div>
          {filtered.map((p) => (
            <PostCard
              key={p.id}
              post={p}
              onChange={(next) =>
                setPosts((old) => old.map((x) => (x.id === next.id ? next : x)))
              }
              onMessage={(id) =>
                nav("/messages", { state: { recipientId: id } })
              }
            />
          ))}
          {error && <p className="error">{error}</p>}
          {more && (
            <div ref={sentinel} className="feed-sentinel">
              {busy
                ? "Loading more posts…"
                : more
                  ? "Scroll for more posts"
                  : "You are all caught up."}
            </div>
          )}
        </section>
        <aside className="feed-aside">
          <div className="aside-card campus-card">
            <span className="eyebrow">YOUR CAMPUS</span>
            <h3>{user?.university_name || user?.universityName}</h3>
            <p>A shared space for your university community.</p>
          </div>
          <div className="aside-card">
            <h3>Make it yours</h3>
            <p>Complete your profile so classmates know who you are.</p>
            <button className="text-link" onClick={() => nav("/profile")}>
              Edit your profile ↗
            </button>
          </div>
        </aside>
      </div>
    </>
  );
}
