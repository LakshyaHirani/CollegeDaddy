import { useState } from "react";
import { Heart, MessageSquare, Send, MoreHorizontal } from "lucide-react";
import { request } from "../api/http";
import { Post, Comment } from "../types";
export default function PostCard({
  post,
  onChange,
  onMessage,
}: {
  post: Post;
  onChange: (p: Post) => void;
  onMessage: (id: string) => void;
}) {
  const [open, setOpen] = useState(false),
    [comments, setComments] = useState<Comment[]>([]),
    [body, setBody] = useState("");
  async function toggle() {
    await request("/api/v1/posts/" + post.id + "/like", {
      method: post.liked ? "DELETE" : "POST",
    });
    onChange({
      ...post,
      liked: !post.liked,
      like_count: Math.max(0, post.like_count + (post.liked ? -1 : 1)),
    });
  }
  async function load() {
    if (!open && !comments.length)
      setComments(
        await request<Comment[]>("/api/v1/posts/" + post.id + "/comments"),
      );
    setOpen(!open);
  }
  async function submit(e: React.FormEvent) {
    e.preventDefault();
    if (!body.trim()) return;
    const c = await request<Comment>("/api/v1/posts/" + post.id + "/comments", {
      body: { body },
    });
    setComments((x) => [...x, c]);
    setBody("");
    onChange({ ...post, comment_count: post.comment_count + 1 });
  }
  return (
    <article className="post-card">
      <div className="post-head">
        <div className="avatar">{post.author_name?.slice(0, 1) || "S"}</div>
        <div className="post-author">
          <b>{post.author_name}</b>
          <small>
            {post.headline || "Campus member"} ·{" "}
            {new Date(post.created_at).toLocaleString()}
          </small>
        </div>
        <MoreHorizontal />
      </div>
      <p className="post-content">{post.content}</p>
      <div className="post-metrics">
        <span>{post.like_count} likes</span>
        <span>{post.comment_count} comments</span>
      </div>
      <div className="post-actions">
        <button
          className={post.liked ? "liked" : ""}
          onClick={() => void toggle()}
        >
          <Heart size={18} />
          Like
        </button>
        <button onClick={() => void load()}>
          <MessageSquare size={18} />
          Comment
        </button>
        <button onClick={() => onMessage(post.author_id)}>
          <Send size={17} />
          Message
        </button>
      </div>
      {open && (
        <div className="comments">
          {comments.map((c) => (
            <p key={c.id}>
              <b>{c.full_name}</b> {c.body}
            </p>
          ))}
          <form onSubmit={submit}>
            <input
              value={body}
              onChange={(e) => setBody(e.target.value)}
              placeholder="Write a comment…"
            />
            <button>Send</button>
          </form>
        </div>
      )}
    </article>
  );
}
