import { useEffect, useState } from "react";
import { useLocation } from "react-router-dom";
import { request } from "../api/http";
import { Conversation } from "../types";
export default function MessagesPage() {
  const loc = useLocation(),
    [items, setItems] = useState<Conversation[]>([]),
    [active, setActive] = useState(""),
    [messages, setMessages] = useState<any[]>([]),
    [body, setBody] = useState(""),
    [error, setError] = useState("");
  useEffect(() => {
    request<Conversation[]>("/api/v1/conversations")
      .then(setItems)
      .catch((e) => setError(e.message));
  }, []);
  useEffect(() => {
    const id = (loc.state as any)?.recipientId;
    if (id)
      request<{ conversationId: string }>("/api/v1/conversations", {
        body: { recipientId: id },
      })
        .then((x) => setActive(x.conversationId))
        .catch((e) => setError(e.message));
  }, [loc.state]);
  useEffect(() => {
    if (active)
      request<any[]>("/api/v1/conversations/" + active + "/messages")
        .then(setMessages)
        .catch((e) => setError(e.message));
  }, [active]);
  async function send(e: React.FormEvent) {
    e.preventDefault();
    if (!body.trim()) return;
    const m = await request<any>(
      "/api/v1/conversations/" + active + "/messages",
      { body: { body } },
    );
    setMessages((x) => [...x, m]);
    setBody("");
  }
  return (
    <section className="subpage">
      <span className="eyebrow">CAMPUS INBOX</span>
      <h1>Messages</h1>
      {error && <p className="error">{error}</p>}
      <div className="messages-layout">
        <div className="conversation-list">
          <h3>Your conversations</h3>
          {items.map((c) => (
            <button
              className={"conversation " + (active === c.id ? "selected" : "")}
              key={c.id}
              onClick={() => setActive(c.id)}
            >
              <span className="avatar">{c.other_user?.slice(0, 1) || "S"}</span>
              <span>
                <b>{c.other_user}</b>
                <small>{c.last_message || "Start a conversation"}</small>
              </span>
            </button>
          ))}
        </div>
        <div className="chat-panel">
          {active ? (
            <>
              <div className="chat-title">
                <b>Conversation</b>
              </div>
              <div className="chat-messages">
                {messages.map((m) => (
                  <div className="message" key={m.id}>
                    <p>{m.body}</p>
                    <small>{m.sender_name}</small>
                  </div>
                ))}
              </div>
              <form className="chat-compose" onSubmit={send}>
                <input
                  value={body}
                  onChange={(e) => setBody(e.target.value)}
                  placeholder="Write a message…"
                />
                <button className="btn primary">Send</button>
              </form>
            </>
          ) : (
            <div className="chat-empty">
              Select a conversation to start chatting.
            </div>
          )}
        </div>
      </div>
    </section>
  );
}
