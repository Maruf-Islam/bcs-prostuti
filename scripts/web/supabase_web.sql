-- BCS Prostuti — web version: who may download the book-derived content (WEB_PLAN.md).
-- Run ONCE: supabase.com → your project → SQL Editor → New query → paste this file → Run. Safe to run again.
--
-- The web app itself is public (GitHub Pages); questions / vocab / idioms / chapters live in the PRIVATE storage
-- bucket "web-content" and can only be downloaded by a signed-in user whose email is in public.web_allowed.
-- Add a friend: Table Editor → web_allowed → Insert row → their email. Remove: delete the row.
-- Uploads are done by scripts/web/upload_content.py with the project's SECRET key (.env), which bypasses these rules.

-- ---------- allowlist ----------
create table if not exists public.web_allowed (
  email      text primary key check (email = lower(email) and position('@' in email) > 1),
  note       text not null default '',
  created_at timestamptz not null default now()
);
-- RLS on with no policies: nobody can read or change the list through the public key; only the dashboard / secret key.
alter table public.web_allowed enable row level security;

-- Is the signed-in user on the list? SECURITY DEFINER so it can look at the table that RLS hides.
create or replace function public.web_is_allowed() returns boolean
language sql stable security definer set search_path = public as $$
  select exists (
    select 1 from public.web_allowed w
    where w.email = lower(coalesce(auth.jwt() ->> 'email', ''))
  );
$$;
revoke all on function public.web_is_allowed() from public, anon;
grant execute on function public.web_is_allowed() to authenticated;

-- ---------- private bucket for the content files ----------
insert into storage.buckets (id, name, public)
values ('web-content', 'web-content', false)
on conflict (id) do update set public = false;

drop policy if exists "web content for allowed users" on storage.objects;
create policy "web content for allowed users" on storage.objects
  for select to authenticated
  using (bucket_id = 'web-content' and public.web_is_allowed());
