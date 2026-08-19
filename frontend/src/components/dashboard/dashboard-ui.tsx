import type { LucideIcon } from "lucide-react";
import type { ReactNode } from "react";

export type DashboardVariant = "neutral" | "accent" | "success" | "warning" | "danger";

const borderClasses: Record<DashboardVariant, string> = {
  neutral: "dashboard-card-neutral",
  accent: "dashboard-card-accent",
  success: "dashboard-card-success",
  warning: "dashboard-card-warning",
  danger: "dashboard-card-danger",
};

export function MetricCard({ icon: Icon, label, value, supportingText, variant = "neutral" }: { icon?: LucideIcon; label: string; value: ReactNode; supportingText?: ReactNode; variant?: DashboardVariant }) {
  return <article className={`dashboard-card ${borderClasses[variant]}`}>
    {Icon && <span className={`metric-icon metric-icon-${variant}`}><Icon className="size-5" aria-hidden="true" /></span>}
    <p className={Icon ? "metric-label mt-4" : "metric-label"}>{label}</p>
    <p className="metric-value">{value}</p>
    {supportingText && <p className="metric-note">{supportingText}</p>}
  </article>;
}

export function SectionCard({ title, description, action, children, variant = "neutral", className = "" }: { title: string; description?: string; action?: ReactNode; children: ReactNode; variant?: DashboardVariant; className?: string }) {
  return <section className={`dashboard-section ${borderClasses[variant]} ${className}`}>
    <div className="flex flex-wrap items-start justify-between gap-4">
      <div><h2 className="dashboard-section-title">{title}</h2>{description && <p className="dashboard-section-description">{description}</p>}</div>
      {action}
    </div>
    <div className="mt-5">{children}</div>
  </section>;
}
