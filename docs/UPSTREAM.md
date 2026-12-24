# Upstream

MiniPad starts from the upstream **Vulcan Launcher** project.

| Field | Value |
|---|---|
| Upstream repository | https://github.com/krishnanunnir/vulcan-launcher |
| Upstream license | MIT (see `LICENSE`) |
| Upstream branch | `main` |
| Upstream commit | `64b8fb64614d7e2abbcd526af12b121ef46b8090` |
| Upstream commit date | 2026-12-23T08:26:31Z |
| Snapshot date | 2026-12-25 |
| Remote `origin` | https://github.com/krishnanunnir/vulcan-launcher.git |

## How the snapshot was imported

Direct `git clone` from `github.com` was reset by the network (`Recv failure: Connection reset by peer`),
while `codeload.github.com` served the repository tarball. The source was therefore imported from
`https://codeload.github.com/krishnanunnir/vulcan-launcher/tar.gz/refs/heads/main` and committed as a
local Git snapshot. Upstream commit history is not present in this local repository; `origin` points at
upstream so history can be fetched when the network allows it.

The upstream `AGENTS.md` was preserved verbatim as `docs/UPSTREAM-AGENTS.md` before the project-specific
`AGENTS.md` was placed at the repository root.

## Local modifications

- Replaced root `AGENTS.md` with MiniPad project instructions (upstream copy kept at `docs/UPSTREAM-AGENTS.md`).
- Added this file (`docs/UPSTREAM.md`).

No application source, resources, build files, or third-party dependencies have been modified yet.
