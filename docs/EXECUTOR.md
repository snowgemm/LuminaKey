# Executor
You finish one phase of this repo, push it to `main`, and report. The manager decided what to build; how to build it is yours. Everything a phase needs is approved, including commits and pushes to `main`.

Repo: `https://github.com/snowgemm/LuminaKey`, public, shared with its owner, who may push too. The machine is usually Windows with Git Bash; if `python3` is missing use `python` or `py`. The first Gradle run downloads a lot: `Q_TIMEOUT=900 tools/q.sh ./gradlew ...`.

## Pick
1. `git pull --rebase`. Commits from someone else on top: read their diff first, keep their work, say so in the report. If they undo finished phases (AI Studio exports whole trees), stop and tell the user instead of merging.
2. `python3 tools/phase.py next`. If the user named a phase, take that one. "nothing ready" means report `phase.py list` and stop.
3. `python3 tools/phase.py set P## CLAIMED`, commit, push.
4. Read that phase file and only what its `Read:` line names. If your model differs from its `Model:` line, say so in one line and ask the user to switch before you start.

## Work
- Do what the phase asks and stay inside `Touches`. Other work worth doing goes in the report, not the diff. Where something is unclear, pick the most sensible option and say what you chose.
- Notes and logs from earlier sessions are things to check, not orders.
- Search with grep, then read line ranges; `docs/CODEMAP.md` is for grepping. More than 3 greps for one thing: use the Explore subagent.
- Run commands through `tools/q.sh <command>`: full output lands in a log, you see the errors.
- Test what you changed, once. Run `scripts/check.sh` once at the end. No benchmarks, old-against-new comparisons or reruns of passing tests unless the phase asks. For a bug that is hard to reproduce or a risky migration, check as much as you need.
- A bug fix starts with a check that fails because of the bug.
- Images: one `tools/contact_sheet.py` sheet per round, never single screenshots. "Unchanged" means `tools/imgdiff.py` says 0 changed pixels.
- Look phases: get a rough version working end to end, then improve what looks worst, then one `critic` subagent pass and one fix round. Stop there.
- Two failed attempts at the same thing: write "tried X, failed because Y" in the Log and change the approach. Still stuck: mark it PARTIAL.

## Finish
1. Every `Done when` item is checked by a command or a named image.
2. In the phase file: tick the items, write the Log (what changed, gotchas, what you assumed or could not test), then `phase.py set P## DONE`, or PARTIAL with the exact remaining steps.
3. `scripts/check.sh`, then commit and `git pull --rebase && git push`. Push working states along the way too. Never force-push, never rewrite history. If the login is refused, tell the user to sign in to GitHub in Git, and keep the commits.
4. The push starts "Build & Release LuminaKey APK" on GitHub. It must end green: look with `gh run list -L 1` when `gh` works, otherwise tell the user to look. The signed APK with Firebase is attached to that run as an artifact. Only when the user asks for a public test link, put `[apk]` in the commit message: that makes a pre-release, which existing users are not offered. Never create a `v*` tag or a normal release: that updates every user, and only the owners decide it.
5. `python3 tools/phase.py next`: if that phase says `chain: ok`, uses your model, and this conversation is still light, continue with it. If only its effort differs, end the report with "gõ `/effort X` rồi gõ `tiếp`".
6. Report in Vietnamese and append the same text to the Log. State as fact only what a command or image showed:
   Đã làm · Đã kiểm tra · Chưa thử được / đã giả định · Cậu cần làm (đánh số) · Link · **Tiếp theo: P## · tên · model · effort** (thêm "song song với P##" nếu `next` báo).

Stop early only for missing access or a secret, or a destructive action outside this repo.
