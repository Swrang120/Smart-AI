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
