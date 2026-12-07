import type { CSSProperties, ReactNode } from "react";
import { Icon } from "./icons";

/** Poster card: ink border + hard zero-blur offset shadow (PosterCard / StitchCard on the phone). */
export function Card({ children, flat, style, onClick, className = "" }:
  { children: ReactNode; flat?: boolean; style?: CSSProperties; onClick?: () => void; className?: string }) {
  return <div className={`card ${flat ? "flat" : ""} ${className}`} style={{ ...style, cursor: onClick ? "pointer" : undefined }} onClick={onClick}>{children}</div>;
}

/** Radius-6 bold pill with a thin border: counts, dates, tags, small buttons. */
export function Stamp({ children, color, bg, onClick, title }:
  { children: ReactNode; color?: string; bg?: string; onClick?: () => void; title?: string }) {
  const style = { color: color ?? "var(--ink)", borderColor: color ?? "var(--ink)", background: bg };
  return onClick
    ? <button className="stamp" style={style} onClick={onClick} title={title}>{children}</button>
    : <span className="stamp" style={style} title={title}>{children}</span>;
}

export function ScreenHeader({ title, sub, onBack, trailing }:
  { title: string; sub?: string; onBack?: () => void; trailing?: ReactNode }) {
  return (
    <div className={`header ${onBack ? "back" : ""}`}>
      {onBack && <button className="icon-btn" onClick={onBack} aria-label="Back"><Icon name="back" /></button>}
      <div className="grow">
        <h1>{title}</h1>
        {sub && <div className="sub">{sub}</div>}
      </div>
      {trailing}
    </div>
  );
}

export function Message({ text, kind, onClose }: { text: string | null; kind?: "err" | "ok"; onClose?: () => void }) {
  if (!text) return null;
  return (
    <div className={`msg ${kind ?? ""} row`} style={{ margin: "8px 16px", whiteSpace: "pre-wrap" }}>
      <div className="grow">{text}</div>
      {onClose && <button className="btn text" onClick={onClose}>OK</button>}
    </div>
  );
}

export function Loading({ text = "Loading…" }: { text?: string }) {
  return <div className="center"><div className="muted">{text}</div></div>;
}
