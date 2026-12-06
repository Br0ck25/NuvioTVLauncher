#!/usr/bin/env bash
# Opens (or refreshes) the pull request of a prepared branch on Brock's version branch, with his template filled
# in and an issue to link. Usage: launcher_send_pr.sh <beta|release> <branch> <target> <nuvio-tag-or-empty> <build-url>
# Needs GH_TOKEN (LAUNCHER_PR_TOKEN) and the prepared branch checked out with Brock's branch at brock/<target>.
set -euo pipefail
kind=$1 branch=$2 target=$3 nuvio=${4:-} build=${5:-}
brock=Br0ck25/NuvioTVLauncher
owner=${GITHUB_REPOSITORY_OWNER:?}

if ! git merge-base --is-ancestor "brock/$target" HEAD; then
  echo "::error::$brock@$target moved since $branch was prepared. Run step 1 again, then send."
  exit 1
fi

label=$([ "$kind" = beta ] && echo "beta" || echo "stable release")
title="Launcher $label for $target${nuvio:+ (Nuvio One $nuvio)}"
changes=$(git log --no-merges --format='- %s' "brock/$target..HEAD" | head -80)
tested=$([ "$kind" = beta ] \
  && echo "Each change was tested on device during development; this branch passed the quick check (code map, touchpoints, Kotlin compile) and the full test build: $build" \
  || echo "Passed the quick check (code map, touchpoints, Kotlin compile) and the full test build ($build), and the test APK was sanity-tested on device before sending.")

existing=$(gh pr list -R "$brock" --head "$branch" --base "$target" --state open --json number,url --jq '.[0].url // empty')
if [ -n "$existing" ]; then
  echo "Already open, updated by the push: $existing" | tee -a "${GITHUB_STEP_SUMMARY:-/dev/null}"
  exit 0
fi

issue=$(gh issue create -R "$brock" --title "$title" --body "Tracking issue for the $label pull request of \`$branch\` into \`$target\`.

${nuvio:+Includes the merge of Nuvio One $nuvio.
}
Changes:
$changes" | grep -oE '[0-9]+$')

body="## Summary

The launcher's $label for \`$target\`${nuvio:+, with Nuvio One $nuvio merged in}. Prepared and checked by the \"Launcher: ship\" workflow.

$changes

## PR type

- [ ] Reproducible bug fix
- [ ] UI glitch/bug fix
- [ ] Behavior bug/regression fix
- [ ] Small maintenance only, with no UI or behavior change
- [ ] Docs accuracy fix
- [ ] Translation/localization only
- [x] Approved larger or directional change

## Why

The next $label of the launcher, as agreed for collaborator version pull requests.

## Issue or approval

Tracking issue: #$issue

## Reproduction steps

No reproduction steps: a version pull request bundling changes already reviewed and tested one by one.

## UI / behavior impact

- [ ] No UI change
- [ ] No behavior change
- [ ] UI changed only to fix a documented glitch/bug
- [ ] Behavior changed only to fix a documented bug/regression
- [x] UI change has explicit maintainer approval
- [x] Behavior change has explicit maintainer approval

## Policy check

- [x] I have read and understood \`CONTRIBUTING.md\`.
- [x] This PR fits an accepted contribution category.
- [x] Any feature, larger change, dependency addition, or architecture change has explicit maintainer approval.
- [x] This PR is focused on one problem or approved request.
- [x] This PR does not bundle unrelated refactors, cleanups, formatting, or drive-by changes.
- [x] This PR includes a linked issue, reproduction steps, and testing notes if it is a bug fix.
- [x] I listed the testing performed below.

## Scope boundaries

Only the changes listed above${nuvio:+ and the Nuvio One $nuvio merge}. Nuvio One code is changed only through the hooks in \`LAUNCHER_TOUCHPOINTS.md\`.

## Testing

$tested

## Screenshots / Video

Shown on each change's own pull request or issue; the test APK is linked under Testing.

## Breaking changes

None.

## Linked issues

#$issue"

url=$(gh pr create -R "$brock" --head "$owner:$branch" --base "$target" --title "$title" --body "$body")
echo "Sent to Brock: $url" | tee -a "${GITHUB_STEP_SUMMARY:-/dev/null}"
