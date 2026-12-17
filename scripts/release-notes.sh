#!/usr/bin/env bash
# Prints the GitHub release notes for a tag:
#   1. the matching `## [<version>]` section of CHANGELOG.md;
#   2. a Contributors list built from the pull requests merged since the previous tag,
#      grouped by author (the maintainer included);
#   3. an "Ideas & reports" list crediting who opened the issues those pull requests close
#      ("Closes #N"), grouped by author (the maintainer and bots left out);
#   4. a Full Changelog compare link.
#
# Usage: scripts/release-notes.sh v1.4.0 [previous-tag]
# Needs git history with tags and an authenticated `gh` (GH_TOKEN in CI).
set -euo pipefail

tag="${1:?usage: scripts/release-notes.sh <tag> [previous-tag]}"
version="${tag#v}"
is_prerelease=false
if [[ "$version" == *-* ]]; then
  is_prerelease=true
fi
prev="${2:-$(git describe --tags --abbrev=0 --exclude '*-*' "${tag}^" 2>/dev/null || true)}"
repo="$(gh repo view --json nameWithOwner --jq .nameWithOwner)"

extract_changelog_section() {
  local heading="$1"
  awk -v v="$heading" '
    index($0, "## [" v "]") == 1 { on = 1; next }
    on && (/^## \[/ || /^---$/) { exit }
    on { print }
  ' CHANGELOG.md | sed -e '/./,$!d'
}

section="$(extract_changelog_section "$version")"
if [[ -z "${section//[[:space:]]/}" ]] && [[ "$is_prerelease" == "true" ]]; then
  section="$(extract_changelog_section "Unreleased")"
fi
if [[ -z "${section//[[:space:]]/}" ]] && [[ "$is_prerelease" != "true" ]]; then
  echo "No '## [$version]' section in CHANGELOG.md" >&2
  exit 1
fi
if [[ "$is_prerelease" == "true" ]]; then
  printf '> Pre-release build for testing before the stable release.\n'
  if [[ -n "${section//[[:space:]]/}" ]]; then
    printf '\n'
    printf '%s\n' "$section" | sed -e :a -e '/^\n*$/{$d;N;ba' -e '}'
  fi
else
  printf '%s\n' "$section" | sed -e :a -e '/^\n*$/{$d;N;ba' -e '}'
fi

if [[ -n "$prev" ]]; then
  range="$prev..$tag"
else
  range="$tag"
fi

# Squash merges end with "(#N)", merge commits start with "Merge pull request #N".
prs="$(git log --format=%s "$range" \
  | sed -nE 's/.*\(#([0-9]+)\)$/\1/p; s/^Merge pull request #([0-9]+).*/\1/p' \
  | sort -n -u)"

# Prints "* @author: item; item" lines from "author<TAB>item" input, authors in first-seen order.
group_by_author() {
  awk -F'\t' '
    !($1 in seen) { seen[$1] = 1; order[++count] = $1 }
    { items[$1] = ($1 in items) ? items[$1] "; " $2 : $2 }
    END { for (i = 1; i <= count; i++) print "* @" order[i] ": " items[order[i]] }
  '
}

owner="${repo%%/*}"

if [[ -n "$prs" ]]; then
  lines=""
  issues=""
  for n in $prs; do
    # A "(#N)" suffix can name an issue rather than a pull request: skip those.
    row="$(gh pr view "$n" --repo "$repo" --json author,title,closingIssuesReferences \
      --jq '[.author.login, .title, ([.closingIssuesReferences[].number | tostring] | join(" "))] | @tsv' \
      2>/dev/null)" || continue
    IFS=$'\t' read -r author title closes <<<"$row"
    # Release bookkeeping is not a contribution worth listing.
    if [[ "$title" =~ ^(Bump\ version|docs\(release\)) ]]; then
      continue
    fi
    issues+="${closes:+$closes }"
    # Drop the conventional-commit prefix ("feat(theme): ") for readability.
    title="$(sed -E 's/^[a-z]+(\([^)]*\))?!?: //' <<<"$title")"
    title="$(tr '[:lower:]' '[:upper:]' <<<"${title:0:1}")${title:1}"
    lines+="$author"$'\t'"$title (#$n)"$'\n'
  done
  if [[ -n "$lines" ]]; then
    printf '\n## Contributors\n'
    printf '%s' "$lines" | group_by_author
  fi

  # Credit whoever suggested or reported what shipped: only issues a released PR closes.
  reports=""
  for i in $(tr ' ' '\n' <<<"$issues" | sed '/^$/d' | sort -n -u); do
    row="$(gh issue view "$i" --repo "$repo" --json author,title \
      --jq '[.author.login, (.author.is_bot | tostring), .title] | @tsv' 2>/dev/null)" || continue
    IFS=$'\t' read -r author is_bot title <<<"$row"
    if [[ "$is_bot" == "true" || "$author" == "$owner" || "$author" == *"[bot]" ]]; then
      continue
    fi
    # Drop a "[Feature]"-style tag; a title that is only a tag keeps its text.
    title="$(sed -E 's/^[[:space:]]+|[[:space:]]+$//g' <<<"$title")"
    stripped="$(sed -E 's/^\[[^]]*\][[:space:]]*//' <<<"$title")"
    if [[ -n "$stripped" ]]; then
      title="$stripped"
    else
      title="$(sed -E 's/^\[(.*)\]$/\1/' <<<"$title")"
    fi
    reports+="$author"$'\t'"$title (#$i)"$'\n'
  done
  if [[ -n "$reports" ]]; then
    printf '\n## Ideas & reports\n'
    printf 'Thanks for suggesting or reporting what this release ships:\n'
    printf '%s' "$reports" | group_by_author
  fi
fi

if [[ -n "$prev" ]]; then
  printf '\n**Full Changelog**: https://github.com/%s/compare/%s...%s\n' "$repo" "$prev" "$tag"
fi
