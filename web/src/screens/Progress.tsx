import { useEffect, useRef, useState } from "react";
import { useLiveQuery } from "dexie-react-hooks";
import { dayCounts, level, streaks } from "../data/activity";
import { db } from "../data/db";
import { useKnobs } from "../data/settings";
import { epochDay, fromEpochDay } from "../core/day";
import { date, MONTHS } from "../core/bn";
import { isDue } from "../core/srs";
import { Card, ScreenHeader } from "../ui/components";

const WEEKS = 53;
const ROWS = ["Sat", "", "Mon", "", "Wed", "", "Fri"]; // the app's week: Saturday → Friday

/** Progress: GitHub-style heatmap (green = opened the app / did something that day) + streaks and totals. */
export function ProgressScreen() {
  const knobs = useKnobs();
  const zone = (knobs.timezone as string) || "Asia/Dhaka";
  const counts = useLiveQuery(() => dayCounts(zone), [zone]);
  const totals = useLiveQuery(async () => {
    const ms = await db.mistakes.toArray();
    const lv = (await db.kv.get("vocab.learned"))?.value;
    return {
      exams: (await db.exams.toArray()).filter((a) => a.finishedAt).length,
      entries: await db.entries.count(),
      tasks: (await db.tasks.toArray()).filter((t) => t.parentId == null && t.status === "DONE").length,
      mistakes: ms.length, due: ms.filter((m) => m.options.length >= 2 && isDue(m, Date.now())).length,
      ...(() => {
        let L: Record<string, { status: string }> = {};
        try { L = JSON.parse(lv ?? "{}"); } catch { /* none */ }
        const v = Object.values(L);
        return { learned: v.filter((x) => x.status === "learned").length, mastered: v.filter((x) => x.status === "mastered").length };
      })(),
    };
  }, []);
  const today = epochDay(Date.now(), zone);
  if (!counts) return <ScreenHeader title="Progress" />;
  const active = new Set([...counts].filter(([, n]) => n > 0).map(([d]) => d));
  const s = streaks(active, today);
  const thisYear = [...active].filter((d) => fromEpochDay(d).year === fromEpochDay(today).year).length;
  return (
    <>
      <ScreenHeader title="Progress" sub="Every day you open the app or study turns green" />
      <div className="stats">
        <Stat big={s.current} label={s.current === 1 ? "day streak" : "day streak"} accent />
        <Stat big={s.longest} label="longest streak" />
        <Stat big={thisYear} label="active days this year" />
      </div>
      <Card><Heatmap counts={counts} today={today} /></Card>
      {totals && (
        <Card>
          <h3>Totals</h3>
          <div className="stats" style={{ margin: "8px 0 0", padding: 0 }}>
            <Stat big={totals.learned} label="words & idioms learned ✓" /><Stat big={totals.mastered} label="mastered ★" /><Stat big={totals.exams} label="exams taken" />
          </div>
          <p className="muted small" style={{ marginBottom: 0 }}>Mistakes: {totals.mistakes} ({totals.due} due today) · tasks done on the phone: {totals.tasks} · entries typed: {totals.entries}.</p>
        </Card>
      )}
    </>
  );
}

function Stat({ big, label, accent }: { big: number; label: string; accent?: boolean }) {
  return (
    <div className="stat">
      <div className="big" style={{ color: accent ? "var(--heat4)" : undefined }}>{big}</div>
      <div className="muted small">{label}</div>
    </div>
  );
}

function Heatmap({ counts, today }: { counts: Map<number, number>; today: number }) {
  const scroller = useRef<HTMLDivElement>(null);
  const [tip, setTip] = useState<string | null>(null);
  useEffect(() => { scroller.current?.scrollTo({ left: 1e6 }); }, []);
  // last column = the week (Sat–Fri) that contains today
  const dow = fromEpochDay(today).dow; // 1 Mon … 7 Sun
  const sinceSat = (dow + 1) % 7; // Sat → 0 … Fri → 6
  const lastSat = today - sinceSat;
  const first = lastSat - (WEEKS - 1) * 7;
  const cols = Array.from({ length: WEEKS }, (_, w) => Array.from({ length: 7 }, (_, r) => first + w * 7 + r));
  const total = [...counts].filter(([d, n]) => d >= first && d <= today && n > 0).length;
  return (
    <>
      <div className="row"><h3 className="grow">{total} active days in the last year</h3></div>
      <div className="heat-wrap" ref={scroller}>
        <div className="heat">
          <div className="heat-days">{ROWS.map((r, i) => <span key={i}>{r}</span>)}</div>
          {cols.map((col, w) => {
            const d0 = fromEpochDay(col[0]);
            const showMonth = w > 0 && fromEpochDay(cols[w - 1][0]).month !== d0.month;
            return (
              <div className="heat-col" key={w}>
                <span className="heat-month">{showMonth ? MONTHS[d0.month - 1] : ""}</span>
                {col.map((d) => {
                  const n = counts.get(d) ?? 0;
                  const future = d > today;
                  const label = `${date(fromEpochDay(d))} · ${n === 0 ? "nothing" : n === 1 ? "opened the app" : `${n} activities`}`;
                  return <span key={d} className={`cell l${future ? "x" : level(n)} ${d === today ? "today" : ""}`} title={label} onClick={() => !future && setTip(label)} />;
                })}
              </div>
            );
          })}
        </div>
      </div>
      <div className="row small muted" style={{ marginTop: 6 }}>
        <span className="grow">{tip ?? "Tap a day for details"}</span>
        Less {[0, 1, 2, 3, 4].map((l) => <span key={l} className={`cell l${l}`} />)} More
      </div>
    </>
  );
}
