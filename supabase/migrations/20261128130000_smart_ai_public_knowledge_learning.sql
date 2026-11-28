-- Public learning library for Smart AI.
-- Visitor submissions remain private (pending) until a moderator approves them.
create table if not exists public.smart_ai_knowledge (
  id uuid primary key default gen_random_uuid(),
  title text not null check (char_length(btrim(title)) between 5 and 120),
  content text not null check (char_length(btrim(content)) between 20 and 3000),
  category text not null default 'General' check (category in ('General','Technology','Education','Language','Science','Culture','Health & Safety','Other')),
  language text not null default 'en' check (language in ('en','hi','brx')),
  contributor_name text check (contributor_name is null or char_length(contributor_name) <= 60),
  status text not null default 'pending' check (status in ('pending','approved','rejected')),
  created_at timestamptz not null default now(),
  reviewed_at timestamptz
);
create index if not exists smart_ai_knowledge_public_idx
  on public.smart_ai_knowledge (category, language, created_at desc)
  where status = 'approved';
alter table public.smart_ai_knowledge enable row level security;
revoke all on public.smart_ai_knowledge from anon, authenticated;
grant select, insert on public.smart_ai_knowledge to anon, authenticated;
drop policy if exists "Anyone can suggest knowledge for review" on public.smart_ai_knowledge;
create policy "Anyone can suggest knowledge for review"
  on public.smart_ai_knowledge for insert to anon, authenticated
  with check (
    status = 'pending'
    and reviewed_at is null
    and char_length(btrim(title)) between 5 and 120
    and char_length(btrim(content)) between 20 and 3000
    and (contributor_name is null or char_length(contributor_name) <= 60)
  );
drop policy if exists "Anyone can read approved knowledge" on public.smart_ai_knowledge;
create policy "Anyone can read approved knowledge"
  on public.smart_ai_knowledge for select to anon, authenticated
  using (status = 'approved');
