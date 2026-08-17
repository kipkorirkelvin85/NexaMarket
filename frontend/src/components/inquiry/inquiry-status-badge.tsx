import { InquiryStatus, inquiryStatusLabel } from "@/lib/inquiries";

export function InquiryStatusBadge({ status }: { status: InquiryStatus }) {
  const classes = status === "CLOSED"
    ? "bg-slate-100 text-slate-600"
    : status === "RESPONDED"
      ? "bg-blue-50 text-blue-700"
      : "bg-amber-50 text-amber-700";
  return <span className={`rounded-full px-2.5 py-1 text-[10px] font-black uppercase tracking-wider ${classes}`}>{inquiryStatusLabel(status)}</span>;
}
