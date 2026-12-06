-- BCS Prostuti — community library (notes + quotes everyone adds). Free Supabase project.
-- Run ONCE: supabase.com → your project → SQL Editor → New query → paste this file → Run.
-- Then put the project URL and its public key (Project Settings → API Keys: "publishable" or legacy "anon")
-- into content/config.json → "community": {"url": "https://<ref>.supabase.co", "key": "<public key>"} and raise "version".
-- The public key is meant to be inside apps: these policies let it READ and ADD rows only — never change or delete.
-- You (the owner) can delete spam or a bad note in the dashboard: Table Editor → notes/quotes → delete row.

-- ---------- notes: one row per distinct HTML file ----------
create table if not exists public.notes (
  sha        text primary key,                       -- fingerprint, computed by the trigger below (duplicates → 409)
  title      text not null check (char_length(title) between 1 and 200),
  subject    text not null default 'General' check (char_length(subject) <= 100),
  html       text not null check (octet_length(html) <= 6000000),
  size       integer not null default 0,
  created_at timestamptz not null default now()
);

-- Same fingerprint as the app (community/CommunityKeys.noteKey): SHA-256 of the HTML with all ASCII whitespace
-- (space, tab, LF, CR, FF, VT) removed — so the same file re-saved with other line breaks is still a duplicate.
-- Computed here, not trusted from the phone.
create or replace function public.notes_fill() returns trigger language plpgsql as $$
begin
  new.sha := encode(sha256(convert_to(
    regexp_replace(new.html, '[' || chr(32) || chr(9) || chr(10) || chr(13) || chr(12) || chr(11) || ']+', '', 'g'),
    'UTF8')), 'hex');
  new.size := octet_length(new.html);
  new.created_at := now();
  return new;
end $$;

drop trigger if exists notes_fill on public.notes;
create trigger notes_fill before insert on public.notes for each row execute function public.notes_fill();

-- ---------- quotes: one row per distinct wording ----------
create table if not exists public.quotes (
  norm       text primary key check (char_length(norm) between 2 and 1000),  -- words without case/spaces/punctuation
  text       text not null check (char_length(text) between 2 and 1000),
  meaning    text not null default '' check (char_length(meaning) <= 3000),
  author     text not null default '' check (char_length(author) <= 200),
  topic      text not null default '' check (char_length(topic) <= 3000),
  created_at timestamptz not null default now()
);

create or replace function public.quotes_fill() returns trigger language plpgsql as $$
begin
  new.created_at := now();
  return new;
end $$;

drop trigger if exists quotes_fill on public.quotes;
create trigger quotes_fill before insert on public.quotes for each row execute function public.quotes_fill();

-- ---------- access: read + add for the app, nothing else ----------
alter table public.notes enable row level security;
alter table public.quotes enable row level security;

drop policy if exists "notes readable" on public.notes;
drop policy if exists "notes addable" on public.notes;
drop policy if exists "quotes readable" on public.quotes;
drop policy if exists "quotes addable" on public.quotes;
create policy "notes readable"  on public.notes  for select to anon, authenticated using (true);
create policy "notes addable"   on public.notes  for insert to anon, authenticated with check (true);
create policy "quotes readable" on public.quotes for select to anon, authenticated using (true);
create policy "quotes addable"  on public.quotes for insert to anon, authenticated with check (true);

revoke all on public.notes, public.quotes from anon, authenticated;
grant select, insert on public.notes, public.quotes to anon, authenticated;
