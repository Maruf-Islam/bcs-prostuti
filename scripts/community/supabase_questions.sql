-- BCS Prostuti — community library, part 2: MCQs people import (Exams → "Import questions (JSON)").
-- Run ONCE in the Supabase SQL Editor (after supabase.sql). Safe to run again.
-- key = the app's duplicate fingerprint (community/CommunityKeys.questionKey: SHA-256 of the question text + its option
-- set, ignoring case, spaces and punctuation) — the same MCQ imported by two people is stored once.
create table if not exists public.questions (
  key          text primary key check (key ~ '^[0-9a-f]{64}$'),
  subject      text not null check (char_length(subject) between 1 and 100),
  topic        text not null default '' check (char_length(topic) <= 200),
  question     text not null check (char_length(question) between 1 and 4000),
  options      jsonb not null check (jsonb_typeof(options) = 'array' and jsonb_array_length(options) between 2 and 6),
  answer       text not null check (char_length(answer) between 1 and 1000),
  explanation  text not null default '' check (char_length(explanation) <= 6000),
  source       text not null default '' check (char_length(source) <= 500),
  bcs          integer,
  confidence   text not null default 'high' check (confidence in ('high', 'low')),
  created_at   timestamptz not null default now()
);

create or replace function public.questions_fill() returns trigger language plpgsql as $$
begin
  new.created_at := now();
  return new;
end $$;

drop trigger if exists questions_fill on public.questions;
create trigger questions_fill before insert on public.questions for each row execute function public.questions_fill();
create index if not exists questions_created_at on public.questions (created_at);

alter table public.questions enable row level security;
drop policy if exists "questions readable" on public.questions;
drop policy if exists "questions addable" on public.questions;
create policy "questions readable" on public.questions for select to anon, authenticated using (true);
create policy "questions addable"  on public.questions for insert to anon, authenticated with check (true);
revoke all on public.questions from anon, authenticated;
grant select, insert on public.questions to anon, authenticated;
