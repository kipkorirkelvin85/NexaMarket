"use client";

import React from "react";
import { kes } from "@/lib/finance-api";

export function FinanceShell({
  title,
  subtitle,
  children,
}: {
  title: string;
  subtitle: string;
  children: React.ReactNode;
}) {
  return (
    <main className="space-y-6">
      <header>
        <p className="eyebrow">Finance</p>
        <h1 className="mt-2 text-3xl font-black tracking-tight text-navy">
          {title}
        </h1>
        <p className="mt-2 max-w-3xl text-sm leading-6 text-muted-foreground">
          {subtitle}
        </p>
      </header>

      {children}
    </main>
  );
}

export function Metric({
  label,
  value,
  note,
}: {
  label: string;
  value: number | string;
  note?: string;
}) {
  return (
    <article className="dashboard-card">
      <p className="metric-label">{label}</p>

      <p className="metric-value">
        {typeof value === "number" ? kes(value) : value}
      </p>

      {note ? (
        <p className="metric-note">{note}</p>
      ) : null}
    </article>
  );
}

export function Status({ value }: { value?: string | null }) {
  const status = value || "UNKNOWN";

  const tone =
    status === "PAID" ||
    status === "AVAILABLE" ||
    status === "COMPLETED" ||
    status === "ACTIVE" ||
    status === "VERIFIED"
      ? "status-success"
      : status === "PROCESSING" ||
          status === "REQUESTED" ||
          status === "PENDING" ||
          status === "CONFIRMED" ||
          status === "READY_FOR_PICKUP"
        ? "status-warning"
        : status === "FAILED" ||
            status === "CANCELLED" ||
            status === "REJECTED" ||
            status === "SUSPENDED"
          ? "status-danger"
          : "status-neutral";

  return (
    <span className={`status-pill ${tone}`}>
      {status.replaceAll("_", " ")}
    </span>
  );
}

export function Empty({ children }: { children: React.ReactNode }) {
  return (
    <div className="empty-state">
      {children}
    </div>
  );
}

export function ErrorBox({ message }: { message: string }) {
  return (
    <div className="error-state">
      {message}
    </div>
  );
}

export function Section({
  title,
  action,
  children,
}: {
  title: string;
  action?: React.ReactNode;
  children: React.ReactNode;
}) {
  return (
    <section className="space-y-3">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <h2 className="dashboard-section-title">{title}</h2>
        {action}
      </div>

      {children}
    </section>
  );
}
