"use client";

import { FormEvent, useState } from "react";
import { LoaderCircle, Lock, Send } from "lucide-react";
import type { InquiryDetail } from "@/lib/inquiries";
import { InquiryStatusBadge } from "./inquiry-status-badge";

export function InquiryThread({ inquiry, perspective, onSend, onClose }: {
  inquiry: InquiryDetail;
  perspective: "BUYER" | "SELLER";
  onSend: (message: string) => Promise<void>;
  onClose: () => Promise<void>;
}) {
  const [message, setMessage] = useState("");
  const [sending, setSending] = useState(false);
  const [closing, setClosing] = useState(false);
  const [error, setError] = useState<string | null>(null);

  async function submit(event: FormEvent) {
    event.preventDefault();
    if (!message.trim()) return;
    setSending(true);
    setError(null);
    try {
      await onSend(message.trim());
      setMessage("");
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Unable to send message.");
    } finally {
      setSending(false);
    }
  }

  async function closeInquiry() {
    setClosing(true);
    setError(null);
    try { await onClose(); }
    catch (cause) { setError(cause instanceof Error ? cause.message : "Unable to close inquiry."); }
    finally { setClosing(false); }
  }

  return <>
    <div className="flex flex-wrap items-center justify-between gap-3 rounded-2xl border bg-white p-4">
      <div><p className="text-sm font-black text-navy">Conversation #{inquiry.id}</p><p className="mt-1 text-xs text-muted-foreground">{perspective === "BUYER" ? inquiry.sellerName : `${inquiry.buyerName} · ${inquiry.buyerEmail}`}</p></div>
      <div className="flex items-center gap-2"><InquiryStatusBadge status={inquiry.status}/>{inquiry.status !== "CLOSED" && <button type="button" onClick={() => void closeInquiry()} disabled={closing} className="btn btn-outline text-xs"><Lock className="size-3.5"/>{closing ? "Closing…" : "Close"}</button>}</div>
    </div>

    <div className="mt-4 space-y-3 rounded-3xl border bg-white p-5 sm:p-6">
      {inquiry.messages.map((item) => {
        const mine = item.senderType === perspective;
        return <div key={item.id} className={`flex ${mine ? "justify-end" : "justify-start"}`}>
          <div className={`max-w-[85%] rounded-2xl px-4 py-3 ${mine ? "bg-primary text-white" : "bg-surface-soft text-navy"}`}>
            <div className={`mb-1 text-[10px] font-black uppercase tracking-wider ${mine ? "text-white/70" : "text-muted-foreground"}`}>{item.authorName}</div>
            <p className="whitespace-pre-wrap text-sm leading-6">{item.message}</p>
            <p className={`mt-2 text-[10px] ${mine ? "text-white/65" : "text-muted-foreground"}`}>{new Date(item.createdAt).toLocaleString()}</p>
          </div>
        </div>;
      })}
      {inquiry.messages.length === 0 && <p className="py-8 text-center text-sm text-muted-foreground">No messages yet.</p>}
    </div>

    {error && <div className="mt-4 rounded-xl border border-red-200 bg-red-50 p-3 text-sm font-semibold text-red-700">{error}</div>}
    {inquiry.status !== "CLOSED" ? <form onSubmit={submit} className="mt-4 rounded-3xl border bg-white p-4 sm:p-5">
      <label className="text-xs font-black uppercase tracking-wider text-muted-foreground">Reply</label>
      <textarea value={message} onChange={(event) => setMessage(event.target.value)} rows={4} maxLength={2000} placeholder="Write your message…" className="field-input resize-y"/>
      <div className="mt-3 flex justify-end"><button type="submit" disabled={sending || !message.trim()} className="btn btn-primary">{sending ? <LoaderCircle className="size-4 animate-spin"/> : <Send className="size-4"/>}{sending ? "Sending…" : "Send message"}</button></div>
    </form> : <div className="mt-4 rounded-2xl border border-dashed bg-white p-5 text-center text-sm font-semibold text-muted-foreground">This inquiry is closed. Its message history remains available.</div>}
  </>;
}
