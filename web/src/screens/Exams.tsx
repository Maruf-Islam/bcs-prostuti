import { useLiveQuery } from "dexie-react-hooks";
import { db } from "../data/db";
import { Coming } from "./Placeholder";

export function ExamsScreen() {
  const n = useLiveQuery(() => db.questions.count(), [], 0);
  return <Coming title="Exams" sub={`Question bank: ${n} questions downloaded`} stage={1}
    what="Question bank (exam → subject → topic, search, tap-to-answer), practice, custom exam, then Mistakes in stage 2." />;
}
