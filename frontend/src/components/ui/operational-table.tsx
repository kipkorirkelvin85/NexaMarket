import type {
  HTMLAttributes,
  TableHTMLAttributes,
  TdHTMLAttributes,
  ThHTMLAttributes,
  ReactNode,
} from "react";

function classes(...values: Array<string | undefined | false>) {
  return values.filter(Boolean).join(" ");
}

export function ResponsiveTableWrapper({ className, ...props }: HTMLAttributes<HTMLDivElement>) {
  return <div className={classes("data-table-shell", className)} {...props} />;
}

export function OperationalTable({ className, ...props }: TableHTMLAttributes<HTMLTableElement>) {
  return <table className={classes("data-table operational-table min-w-[720px]", className)} {...props} />;
}

export function TableHead({ className, ...props }: HTMLAttributes<HTMLTableSectionElement>) {
  return <thead className={classes("data-table-head operational-table-header", className)} {...props} />;
}

export function TableBody({ className, ...props }: HTMLAttributes<HTMLTableSectionElement>) {
  return <tbody className={className} {...props} />;
}

export function TableRow({ className, ...props }: HTMLAttributes<HTMLTableRowElement>) {
  return <tr className={classes("data-table-row", className)} {...props} />;
}

export function TableHeader({ className, scope = "col", ...props }: ThHTMLAttributes<HTMLTableCellElement>) {
  return <th scope={scope} className={classes("data-table-th", className)} {...props} />;
}

export function TableCell({ className, ...props }: TdHTMLAttributes<HTMLTableCellElement>) {
  return <td className={classes("data-table-cell operational-table-cell", className)} {...props} />;
}

export function TableEmptyState({ colSpan, children, className }: { colSpan: number; children: ReactNode; className?: string }) {
  return <TableRow className="hover:bg-transparent"><TableCell colSpan={colSpan} className={classes("operational-table-muted py-10 text-center text-sm", className)}>{children}</TableCell></TableRow>;
}

type StatusTone = "success" | "warning" | "danger" | "neutral" | "primary" | "information";

export function TableStatusBadge({ children, tone = "neutral", className }: { children: ReactNode; tone?: StatusTone; className?: string }) {
  return <span className={classes("status-pill", `status-${tone}`, className)}>{children}</span>;
}
