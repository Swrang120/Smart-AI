# Smart AI

Smart AI is an Android Kotlin application with a separate public learning website.

## Public Learning Hub

The website lives in `docs/` and is deployed with GitHub Actions to GitHub Pages. It is intentionally separate from the Android app source.

- Explore reviewed community lessons.
- Visitors can submit learning notes in English, Hindi, or Bodo.
- New submissions are stored as `pending`; they are not publicly visible until reviewed and approved.
- Community submissions do **not** automatically train or modify the underlying AI model. They populate a moderated knowledge library.

## Supabase

The website uses the dedicated Smart AI Supabase project. The browser uses only the project's publishable key. Never put a service-role key or provider secret in website code.

The database migration is in `supabase/migrations/`. The public table uses Row Level Security: anonymous visitors may submit pending notes and read approved notes only.

## GitHub Pages

The GitHub Actions workflow at `.github/workflows/pages.yml` publishes the `docs/` directory. In repository Settings → Pages, select **GitHub Actions** as the build and deployment source if it is not already selected.

Expected project-site URL: https://swrang120.github.io/Smart-AI/


## Interactive AI Chat

The public Learning Hub includes an interactive chat interface. The Supabase Edge Function source is tracked at `supabase/functions/smart-ai-chat/index.ts` and is deployed as `smart-ai-chat`.

The function calls Gemini server-side. Configure the production secret `GEMINI_API_KEY` in Supabase Dashboard → Edge Functions → Secrets. Never put the Gemini key in the website, GitHub, or a chat message. The chat keeps its recent conversation in the visitor's browser; shared learning notes still go through moderation and do not automatically train the model.

The chat function currently accepts requests from the GitHub Pages site origin and applies a basic per-instance request limit. Before broad public promotion, add persistent rate limiting / abuse protection and monitor usage.

## Teach Bodo learning module

The public Learning Hub links to `docs/teach-bodo.html`. Contributors sign in with a Supabase email magic link, submit Hindi-to-Bodo phrase pairs, choose a regional variety and script, and see their own review history. Contributions remain private to the contributor and reviewers until approved; approved phrase pairs are added to the context used by `smart-ai-chat`.

The additive database migration is `supabase/migrations/20261130170350_smart_ai_bodo_learning.sql`. It creates `smart_ai_bodo_contributions` with RLS, duplicate detection, reviewer-only status changes, and server-calculated points (10 only after approval). The follow-up index/RLS tuning migration is `supabase/migrations/20261130170439_smart_ai_bodo_performance_hardening.sql`. The reviewer page is shown only to a signed-in account whose **app_metadata** contains `role: admin`; do not use editable user_metadata for this role.

### One-time Supabase dashboard setup

1. In Authentication → URL Configuration, add this exact Redirect URL: `https://swrang120.github.io/Smart-AI/teach-bodo.html`.
2. After confirming the intended reviewer account, set its trusted **app_metadata** role to `admin` using the Supabase Dashboard user-management controls. Do not set this in user-editable metadata. The reviewer must sign out and sign in again to refresh the JWT.
3. The reviewer opens Teach Bodo, approves or rejects pending entries, and the database awards 10 points only on approval.

Voice dictation uses the browser's Hindi speech-recognition engine when available; it is not a Bodo speech-recognition model. Users must check the transcription before submitting. Approved community phrase pairs are reference context for the chat, not automatic model fine-tuning.
