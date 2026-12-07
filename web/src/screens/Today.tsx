import { dateWithDay } from "../core/bn";
import { epochDay, fromEpochDay } from "../core/day";
import { Coming } from "./Placeholder";

export function TodayScreen() {
  const today = fromEpochDay(epochDay(Date.now()));
  return <Coming title={["Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"][today.dow - 1]}
    sub={dateWithDay(today)} stage={3}
    what="The weekly stack: week strip, today's checklist, word and idiom cards, typed entries, flashcards, Thursday revision and the Friday exam." />;
}
