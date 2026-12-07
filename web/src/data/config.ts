// content/config.json is public (it is also in the public updates repo), so it is bundled into the web app.
import raw from "../../../content/config.json";

export interface SubjectDef { id: string; name: string; short?: string; marks: number; kind?: string; nameEn?: string }
export interface ExamBody { id: string; name: string; match: string[]; nameEn?: string }
export interface TopicDef { id: string; name: string; subject?: string }
export interface AppConfig {
  version: number;
  settings: Record<string, unknown>;
  subjects: SubjectDef[];
  memoTopics: TopicDef[];
  examBodies: ExamBody[];
  community: { url: string; key: string };
}

export const config = raw as unknown as AppConfig;

/** English label of a stored (Bangla) subject name; unknown names are shown as they are. */
export function subjectLabel(name: string): string {
  const s = config.subjects.find((x) => x.name === name || x.id === name);
  return s?.nameEn || s?.name || name;
}
export const subjectByName = (name: string) => config.subjects.find((x) => x.name === name);
