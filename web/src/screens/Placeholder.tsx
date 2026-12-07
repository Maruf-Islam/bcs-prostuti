import { Card, ScreenHeader } from "../ui/components";

export function Coming({ title, sub, stage, what }: { title: string; sub: string; stage: number; what: string }) {
  return (
    <>
      <ScreenHeader title={title} sub={sub} />
      <Card><h3>Coming in stage {stage}</h3><p className="muted" style={{ marginBottom: 0 }}>{what}</p></Card>
    </>
  );
}
