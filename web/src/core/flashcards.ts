// Flashcard session — port of weekly/Flashcards.kt (FlashcardSession): AGAIN puts the card back AGAIN_GAP cards later,
// HARD puts it at the end once (on its second HARD it counts as done), EASY retires it.
export type Rating = "again" | "hard" | "easy";
export const AGAIN_GAP = 3;

export class FlashcardSession<T> {
  private queue: number[];
  private hardOnce = new Set<number>();
  readonly total: number;
  done = 0;
  again = 0;

  constructor(private readonly items: T[]) {
    this.queue = items.map((_, i) => i);
    this.total = items.length;
  }

  get current(): T | undefined { return this.queue.length ? this.items[this.queue[0]] : undefined; }
  get remaining(): number { return this.queue.length; }

  rate(r: Rating): void {
    const card = this.queue.shift();
    if (card === undefined) return;
    if (r === "again") { this.again++; this.queue.splice(Math.min(AGAIN_GAP, this.queue.length), 0, card); }
    else if (r === "hard") { if (this.hardOnce.has(card)) this.done++; else { this.hardOnce.add(card); this.queue.push(card); } }
    else this.done++;
  }
}
