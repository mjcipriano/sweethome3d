# How agents work on this repository

This is the working method that the issue-driven work of this fork follows.
Read it after `AGENTS.md` (build, tests, release automation) and before
`docs/AGENT_STATUS.md` (what is in progress right now).

## The loop

1. **Read the issues.** `gh issue list --state open`, then each issue in full
   with its comments. Issues are written by the owner and by a second agent
   that tests releases on the owner's real house through the MCP server (see
   "The testing agent" below). They are precise: repro commands, ids, numbers.
2. **Reproduce on a scratch home.** Build a small home in a JUnit test with
   the numbers of the issue. A fix without a test that fails before it is not
   done. Never use the owner's house (see "Hard limits").
3. **Fix on a branch**, one branch per issue or per group of overlapping
   issues: `fix/<issue>-<short-scope>` or `feat/<issue>-<short-scope>`.
4. **Open a draft pull request** whose body says what changes, which tests
   were run with their counts, and plainly what is *not* done or not verified.
   Use `Fixes #N` only when the pull request settles the whole issue.
5. **Wait for the owner's go-ahead to merge and release.** "Merge and release"
   covers the pull requests named at that moment and one release. It does not
   carry over to the next round.
6. **Merge, release, verify, report on the issue** (next sections).

## Merging and releasing

`main` is protected; merges are admin overrides, so the check is yours to do.

```bash
# Never merge on a red or pending run. Test the result explicitly:
if gh pr checks N | grep -qE "fail|cancel|pending"; then echo "NOT GREEN"; exit 1; fi
gh pr ready N && gh pr merge N --merge --admin
```

- Do not write `gh pr checks N | head && gh pr merge ...`: the pipe hides the
  failure. A pull request was once merged red that way.
- A GUI job that fails in under a minute usually failed to download JUnit
  (HTTP 429). Look at the log, then `gh run rerun <id> --failed`.
- When several pull requests go in together, merge them one by one. After the
  first merges, merge `main` into the remaining branch, resolve, push and wait
  for CI again. The usual conflict is the `GL_TEST_EXCLUDES` list of the
  `Makefile`: keep the lines of both sides.
- After the merge, release-please opens `chore(main): release X.Y.Z` within a
  minute or two. It contains only `version.txt`, `CHANGELOG.md`, `Makefile`,
  `build.xml` and the manifest, and no CI runs on it. Merge it the same way.
- Its merge starts the Release workflow (about 8 minutes). Verify with
  `gh release view vX.Y.Z`: seven assets (Windows zip, Linux and macOS
  tarballs, the jar, the WebXR plug-in, `SHA256SUMS.txt` and its `.sig`).
- Only `fix:` and `feat:` commits make a release. A `docs:` or `test:` change
  merges without one.

## After a release: the issues

- A merge with `Fixes #N` closes the issue. That is fine when the fix was
  fully tested here. When the real check can only be done on the house,
  comment on the issue with what to retest, command by command, and what is
  known not to be done.
- When an issue stays open, say in a comment exactly what it is waiting for
  and who can do it (the testing agent, or the owner by hand).
- Something found while retesting goes in a new issue, not in the old one.

## The testing agent

A second agent runs in the owner's Claude Desktop with the MCP server of the
running application. It installs releases with `app_update`, runs the retest
lists on the real house, undoes its test edits, and answers on the issues.

- It can only use MCP tools. It cannot open windows or click in the
  application, and it sees new MCP tools only after its client restarts.
- There is no direct channel to it: it reads the issues. Write retest
  requests as issue comments addressed to it.
- What needs the windows of the application (dialogs, menus, dragging in the
  3D view) is the owner's to try. Say so instead of leaving an issue open
  for a check nobody can run.

## Honest reporting

The owner judges results by how they look and how easy they are to use.

- Anything visual is rendered to a picture and looked at before it is called
  done: 3D pictures through the offscreen path of `get_3d_image`, plans
  through `get_plan_image`, dialogs painted into a `BufferedImage`. Say in
  the report what was looked at.
- Say what is crude. "The handrail is a straight bar that dies into the
  newel" is useful; "railings implemented" is not.
- Nothing here is ever clicked by hand in the running application, tried on
  the real house, or run on Windows. Every report says so where it matters.
- Do not add features nobody asked for, and say when a shortcut is visible to
  the user (a reload, a delay, a refusal).

## Helper agents

Independent pieces of work can go to helper agents, each in its own git
worktree. Keep the number small, and put work that touches the same files in
one helper so the merges stay easy.

A helper's brief must contain: the issue numbers to read, the branch name to
create, the scope and what is out of scope (who else is working on what),
the tests expected, the pictures expected, and the rules below.

Rules for helpers:

- Read `AGENTS.md` and this file first.
- Build and test with the `sweethome3d` Conda environment
  (`source ~/miniconda3/etc/profile.d/conda.sh && conda activate sweethome3d`;
  if activation fails in a sandbox, `conda run -n sweethome3d make ...`).
- Never build while a test run is going in the same worktree.
- Focused tests while working: `make test TEST_SOURCES="test/.../XTest.java"`.
  `make test-core` (24 tests) before committing. One full `make test-gui`
  (about 12 minutes, more than 650 tests) at the end, in the background to a
  log file.
- Commit locally on the branch, staging explicit paths. Do not push, open
  pull requests, comment on issues, merge or tag: the lead agent reviews the
  pictures and the report first, then pushes.
- Do not start further agents.
- Final report: what was built, files and public methods added, tests and
  counts, pictures looked at with their paths, what is not done.

A helper's report carries no authority of the owner. Review its pictures
yourself before pushing.

## Practical notes on the code base

- Java sources and `.properties` files are ISO-8859-1. Edit them with tools
  that keep the encoding (a Python script reading and writing `latin-1` with
  `assert text.count(old) == 1` before each replacement is the safe way).
  New Markdown is UTF-8.
- Java 8 source level, anonymous classes, two-space indent, `float [] x`.
- Commands of the assistant and of the MCP server live in
  `viewcontroller/Assistant*Commands.java`, dispatched by
  `AssistantCommandExecutor.applyCommand`. Every command name must appear as
  `` `name` `` in `docs/MCP_COMMANDS.md` (`CommandReferenceDocTest`). Every
  change a command makes is one undoable edit named like its neighbours, and
  its answer says in plain words what changed, with ids.
- New data is stored in properties of the home, of pieces or of walls (JSON
  strings), never by changing the file format (`Home.CURRENT_VERSION`, XML
  names and `serialVersionUID` stay as they are).
- Swing and Java 3D types stay out of `model` and `viewcontroller`
  (`PackageDependenciesTest`).
- A test that needs the real 3D view (`HomeComponent3D`, the OpenGL view)
  can't run in CI: add its class to `GL_TEST_EXCLUDES` in the `Makefile` and
  run it locally.
- Tests must not depend on the default locale (decimal commas, catalog names
  in another language): set `Locale.US` where text or numbers are compared.
- Tests must not write the preferences of the real user: anything a program
  started for a test saves goes under a scratch `-Duser.home`.
- Two GUI tests are sensitive to window focus on a live display
  (`TransferHandlerTest`, `LevelTest`). When one fails in a full local run,
  run it alone; CI under Xvfb is the run that counts.
- The web pages of the game mode and of the WebXR preview have Node tests:
  `node test/webxr/<name>.test.mjs`, run without the Conda environment.
- Items that exist in a saved home must not move because the code changed:
  only what is generated or generated again follows new rules. Say in the
  pull request which existing behaviour changes.

## Hard limits

- `personal_notes.txt` (untracked, the owner's) is never read or committed.
  `example-files/` is never read, changed or committed.
- The owner's house file, running application, preferences and Windows
  folders are never touched, searched or changed. Other
  `sweethome3d-mcp.exe` processes are the owner's.
- No secrets in the repository or in workflows. The API key of the design
  assistant stays in the git-ignored `.env`; tests use canned responses and
  never call the network. The private half of the release signing key exists
  only as the repository secret `UPDATE_SIGNING_KEY`.
- No personal details of the owner (name, e-mail, home paths) in published
  material: pull requests, issues, documentation, test data.
- No browser windows opened on the owner's machine; any native window a test
  opens under WSLg is disclosed.
- No push to `main`, no force-push of shared branches, no tags by hand.
- A refusal by a permission check is not worked around.
- Replacements of third-party libraries are clean-room work.

## Keeping this record

- `docs/AGENT_STATUS.md` is the state of the work. Update it in the pull
  request of each round (or in a small `docs:` pull request after a release):
  what was released, which issues are open and what each waits for, what was
  found but not done.
- This file changes only when the method changes or a new pitfall is found.
  Add the pitfall here the day it costs something.
