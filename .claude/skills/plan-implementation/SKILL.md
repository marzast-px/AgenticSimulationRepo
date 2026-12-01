---
name: plan-implementation
description: Plan and implement one feature in small, user-approved steps on a feature branch. Use when the user starts a new implementation, picks an item from IMPLEMENTATION_PLAN.md, or wants to resume a plan in docs/plans/.
---

# Plan and implement a feature

Use this workflow for every implementation in this repo.
`IMPLEMENTATION_PLAN.md` is the high-level roadmap.
This skill handles one roadmap item (or one feature) at a time.

## Hard rules
- Stop at every **STOP** below. Wait for the user's answer.
- Do one step at a time. Never start the next step before the user says so.
- Never run `git commit` or `git push`. The user commits.
- You may create the feature branch. Nothing else in git.
- Follow `CLAUDE.md` (repo rules, writing style).
- Be honest. Challenge the user's assumptions (see Phase 1).

## Resume check
At the start, look in `docs/plans/`.
If a plan file exists for this work:
1. Read it.
2. Tell the user the objective and the first unchecked step.
3. **STOP.** Ask if you should continue from that step.
Then go to Phase 4.

## Phase 1 - Discuss and challenge
1. Ask what the user wants and why. Ask only what you need.
2. Read the relevant code and docs before you judge the idea.
3. Challenge the idea if it does not make obvious sense. Do this when:
   - it conflicts with `CLAUDE.md`, the plan, or the code,
   - it has a simpler alternative,
   - it has a hidden cost or risk,
   - it rests on an assumption you can show is wrong.
4. If there is more than one sensible solution, give 2-3 options.
   For each: one line on what it is, one line on the trade-off.
   Give your recommendation first.
5. Do not agree just to be polite.

## Phase 2 - Restate and high-level plan
1. Write, in plain words:
   - **Objective:** what we build and why.
   - **Out of scope:** what we do not build.
   - **Approach:** 3-7 high-level bullets.
   - **Open questions / risks.**
2. **STOP.** Ask the user to correct or accept.
3. Repeat until the user accepts.

## Phase 3 - Detail the steps and write the plan file
1. Break the approach into small steps. One step = one reviewable commit.
2. For each step, agree with the user:
   - what changes (files, behavior),
   - how the user can verify it (command, output, or check).
3. **STOP.** Show the step list. Ask the user to accept it.
4. After acceptance, create the branch `feature/<short-name>` from the
   current default branch. Do not commit.
   If the working tree is not clean, tell the user and ask first.
5. Write `docs/plans/<short-name>.md` from the template below.
6. **STOP.** Tell the user the plan file is ready. The user commits it
   as the first commit on the branch. Suggest a one-line commit message.

## Phase 4 - Implement, one step at a time
For each unchecked step, in order:
1. **Agree.** State what you will do in a few lines: files, changes, how
   to verify. Mention any change from the plan. **STOP.** Wait for approval.
2. **Implement** only that step. Keep the change small.
3. **Check it** if you can (run the script, compile, test). Report the
   real result. If it fails or you skipped a check, say so.
4. **Update the plan file:** tick the step, add notes to the decisions
   log if something changed.
5. **Report** in a few lines, then give a one-line commit message in a
   code block. The message is imperative, under 72 characters, no
   trailing period.
6. **STOP.** The user verifies and commits. Wait for "next".

If a step turns out wrong or too big, stop. Tell the user. Propose a
change to the plan. Update the plan file only after the user agrees.

## Phase 5 - Finish
After the last feature step:
1. Add a final step to the plan: **remove `docs/plans/<short-name>.md`**
   and tick the item in `IMPLEMENTATION_PLAN.md`. The plan is temporary.
   It must not reach the default branch.
2. Do that step like any other (agree, implement, commit message).
3. Write the PR message from the plan file's objective, steps, and
   decisions log. Write it before you delete the file. The goal is to give
   the reviewer context: why the changes were made, and which decisions
   matter. Use this format:
   - **Title:** one line.
   - **Summary:** 1-2 sentences. The main change of the PR, at a high level.
   - **Changes:** the main code changes, each with the reason it was made.
     Leave out documentation changes, unless they are a substantial change
     (for example, new rules for PRs).
   - **Testing:** how the change was tested. List the automated tests and
     the manual checks. Say what has no automated test.
4. Show the PR message in chat. Do not push. Do not open the PR.

## Plan file template
Save as `docs/plans/<short-name>.md`.

```markdown
# Plan: <title>

Branch: `feature/<short-name>`
Roadmap item: <link or name in IMPLEMENTATION_PLAN.md, or "none">
Status: <Step N of M - short note>

## Objective
<what and why>

## Out of scope
- <item>

## Approach
- <high-level bullet>

## Steps
- [ ] **1. <name>**
  - Changes: <files / behavior>
  - Verify: <how the user checks it>
- [ ] **2. <name>**
  - Changes: ...
  - Verify: ...
- [ ] **N. Clean up** - remove this plan file, tick the roadmap item.

## Decisions log
- <date> - <decision and reason>

## PR notes
<facts to reuse in the PR message>
```
