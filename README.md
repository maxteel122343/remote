# RemoteHub (Android)

**RemoteHub** is an Android application built with Kotlin, Jetpack Compose, Material Design 3, and Room, rewriting the curated [`awesome-remote-job`](https://github.com/lukasz-madon/awesome-remote-job) repository into a native mobile workspace for remote workers and digital nomads.

## Core Features

- **Home Dashboard**: Personalized greeting, global instant search across jobs, companies, and resources, quick-access hub tiles, Jobs of the Day, and featured Remote DNA companies.
- **Live Remote Jobs Aggregator**: Fetches real remote openings from Remotive and Arbeitnow public APIs with offline curated fallback, multi-facet filtering (job type, category, salary, saved), job detail views, and application status tracking (`Saved`, `Applied`, `Interviewing`, `Offer`).
- **Remote DNA Companies Directory**: Parses 200+ distributed companies directly from the bundled `awesome-remote-job` dataset (`app/src/main/assets/readme.md`) with tech stack extraction, remote policy badges, region filters, and careers links.
- **Curated Resource Directory**: Browse 350+ job boards, aggregators, remote work tools, articles, interviewing prep tools, books, podcasts, communities, and law/tax resources with search and bookmarking.
- **Digital Nomad Hub**: Interactive world map of nomad hubs, monthly budget & lifestyle filters, coliving/coworking spaces, and cash relocation incentive programs.
- **Smart Skill Match & Profile**: Editable skill tags and experience level with transparent skill-based match scoring, custom keyword job alerts, and local Room persistence.
