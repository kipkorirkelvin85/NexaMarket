import { InputHTMLAttributes, SelectHTMLAttributes, TextareaHTMLAttributes } from "react";

export function Field({ label, hint, ...props }: InputHTMLAttributes<HTMLInputElement> & { label: string; hint?: string }) {
  return <label className="block"><span className="field-label mb-1.5 block">{label}</span><input {...props} className="field-input min-h-11 w-full rounded-xl border border-input bg-white px-3.5 outline-none transition focus:border-primary focus:ring-3 focus:ring-primary/10"/>{hint && <span className="mt-1.5 block text-[13px] leading-5 text-muted-foreground">{hint}</span>}</label>;
}

export function TextAreaField({ label, ...props }: TextareaHTMLAttributes<HTMLTextAreaElement> & { label: string }) {
  return <label className="block"><span className="field-label mb-1.5 block">{label}</span><textarea {...props} className="field-input min-h-28 w-full resize-y rounded-xl border border-input bg-white px-3.5 py-3 outline-none transition focus:border-primary focus:ring-3 focus:ring-primary/10"/></label>;
}

export function SelectField({ label, children, ...props }: SelectHTMLAttributes<HTMLSelectElement> & { label: string; children: React.ReactNode }) {
  return <label className="block"><span className="field-label mb-1.5 block">{label}</span><select {...props} className="field-input min-h-11 w-full rounded-xl border border-input bg-white px-3.5 outline-none transition focus:border-primary focus:ring-3 focus:ring-primary/10">{children}</select></label>;
}

export function FormError({ message }: { message?: string | null }) {
  if (!message) return null;
  return <div className="rounded-xl border border-red-200 bg-red-50 px-4 py-3 text-sm font-semibold text-red-700">{message}</div>;
}
