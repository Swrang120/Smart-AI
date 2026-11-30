create table if not exists public.smart_ai_bodo_contributions (
 id uuid primary key default gen_random_uuid(),
 user_id uuid not null references auth.users(id) on delete cascade,
 prompt_text text not null check (char_length(btrim(prompt_text)) between 2 and 300),
 bodo_answer text not null check (char_length(btrim(bodo_answer)) between 1 and 500),
 dialect text not null default 'standard' check (dialect in ('standard','kokrajhar','udalguri')),
 script text not null default 'Devanagari' check (script in ('Devanagari','Roman')),
 status text not null default 'pending' check (status in ('pending','approved','rejected')),
 points_awarded integer not null default 0 check (points_awarded in (0,10)),
 answer_fingerprint text generated always as (md5(lower(btrim(prompt_text))||'|'||lower(btrim(bodo_answer))||'|'||dialect)) stored,
 created_at timestamptz not null default now(),
 reviewed_at timestamptz,
 reviewer_id uuid references auth.users(id),
 constraint smart_ai_bodo_unique_answer unique(answer_fingerprint)
);
alter table public.smart_ai_bodo_contributions enable row level security;
create policy "Bodo approved contributions are public" on public.smart_ai_bodo_contributions for select to anon using(status='approved');
create policy "Users read own and approved Bodo contributions" on public.smart_ai_bodo_contributions for select to authenticated using((select auth.uid())=user_id or status='approved');
create policy "Users submit own pending Bodo contributions" on public.smart_ai_bodo_contributions for insert to authenticated with check((select auth.uid())=user_id and status='pending' and points_awarded=0 and reviewer_id is null and reviewed_at is null);
create policy "Only app admins review Bodo contributions" on public.smart_ai_bodo_contributions for update to authenticated using((auth.jwt()->'app_metadata'->>'role')='admin') with check((auth.jwt()->'app_metadata'->>'role')='admin' and points_awarded=case when status='approved' then 10 else 0 end);
revoke select on public.smart_ai_bodo_contributions from anon,authenticated;\ngrant select(id,prompt_text,bodo_answer,dialect,script,status,created_at) on public.smart_ai_bodo_contributions to anon;\ngrant select on public.smart_ai_bodo_contributions to authenticated;
grant insert on public.smart_ai_bodo_contributions to authenticated;
grant update(status,points_awarded,reviewed_at,reviewer_id) on public.smart_ai_bodo_contributions to authenticated;
create or replace function public.review_smart_ai_bodo_contribution(p_contribution_id uuid,p_decision text)
returns void language plpgsql security invoker set search_path='' as $$
begin
 if p_decision not in ('approved','rejected') then raise exception 'Decision must be approved or rejected'; end if;
 update public.smart_ai_bodo_contributions
 set status=p_decision,points_awarded=case when p_decision='approved' then 10 else 0 end,reviewed_at=now(),reviewer_id=(select auth.uid())
 where id=p_contribution_id and status='pending';
 if not found then raise exception 'Pending contribution not found or review is not authorized'; end if;
end; $$;
revoke all on function public.review_smart_ai_bodo_contribution(uuid,text) from public,anon;
grant execute on function public.review_smart_ai_bodo_contribution(uuid,text) to authenticated;
create or replace function public.get_my_smart_ai_bodo_points()
returns integer language sql stable security invoker set search_path='' as $$
 select coalesce(sum(points_awarded),0)::integer from public.smart_ai_bodo_contributions
 where user_id=(select auth.uid()) and status='approved';
$$;
revoke all on function public.get_my_smart_ai_bodo_points() from public,anon;
grant execute on function public.get_my_smart_ai_bodo_points() to authenticated;