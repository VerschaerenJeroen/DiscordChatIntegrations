#!/usr/bin/env bash
set -euo pipefail

usage() {
  cat <<'EOF'
Usage: ./release.sh [patch|minor|major] [--notes FILE] [--all-branches] [--dry-run] [--yes]

  patch|minor|major  which part of mod_version to bump (default: patch)
  --notes FILE       use FILE as the release notes instead of the commit subjects;
                     {version} and {minecraft_version} in it are filled in per branch
  --all-branches     release main and every mc/* branch in one go
  --dry-run          show the new tags and release notes, change nothing
  --yes, -y          push without asking
EOF
}

bump=patch
dry_run=false
assume_yes=false
all_branches=false
notes_file=""
while [ $# -gt 0 ]; do
  case "$1" in
    patch|minor|major) bump=$1 ;;
    --notes) [ $# -ge 2 ] || { usage >&2; exit 2; }; notes_file=$2; shift ;;
    --notes=*) notes_file=${1#--notes=} ;;
    --all-branches) all_branches=true ;;
    --dry-run) dry_run=true ;;
    --yes|-y) assume_yes=true ;;
    --help|-h) usage; exit 0 ;;
    *) echo "Unknown argument: $1" >&2; usage >&2; exit 2 ;;
  esac
  shift
done

fail() { echo "error: $*" >&2; exit 1; }

if [ -n "$notes_file" ]; then
  [ -f "$notes_file" ] || fail "the notes file $notes_file does not exist"
  notes_file="$(cd "$(dirname "$notes_file")" && pwd)/$(basename "$notes_file")"
fi

cd "$(git rev-parse --show-toplevel)"

starting_branch=$(git symbolic-ref --short HEAD) || fail "not on a branch"
[ -z "$(git status --porcelain --untracked-files=no)" ] || fail "the working tree has uncommitted changes"

work_directory=$(mktemp -d)
trap 'git checkout --quiet "$starting_branch" 2> /dev/null || true; rm -rf "$work_directory"' EXIT

git fetch --quiet origin --tags

pending_branches=()
pending_tags=()

branches_to_release() {
  if $all_branches; then
    {
      git for-each-ref --format='%(refname:lstrip=2)' refs/heads/main refs/heads/mc
      git for-each-ref --format='%(refname:lstrip=3)' refs/remotes/origin/main refs/remotes/origin/mc
    } | sort -u
  else
    echo "$starting_branch"
  fi
}

switch_to() {
  local branch=$1
  if git rev-parse --verify --quiet "refs/heads/$branch" > /dev/null; then
    git checkout --quiet "$branch"
  else
    git checkout --quiet --track "origin/$branch"
  fi
  if git rev-parse --verify --quiet "origin/$branch" > /dev/null; then
    [ -z "$(git rev-list "HEAD..origin/$branch")" ] || fail "$branch is behind origin/$branch; pull first"
  fi
}

property() { grep "^$1=" gradle.properties | cut -d= -f2 | tr -d '\r'; }

next_version() {
  local major minor patch
  IFS=. read -r major minor patch <<< "$1"
  case "$bump" in
    major) echo "$((major + 1)).0.0" ;;
    minor) echo "${major}.$((minor + 1)).0" ;;
    patch) echo "${major}.${minor}.$((patch + 1))" ;;
  esac
}

write_release_notes() {
  local new_version=$1 minecraft_version=$2 changes=$3
  echo "Discord Chat Integration ${new_version} for Minecraft ${minecraft_version}"
  echo
  if [ -n "$notes_file" ]; then
    sed -e "s/{version}/${new_version}/g" -e "s/{minecraft_version}/${minecraft_version}/g" "$notes_file" | tr -d '\r'
  else
    echo "**Changes**"
    echo "$changes" | sed 's/^/- /'
  fi
}

bump_versions() {
  local current_version=$1 new_version=$2
  sed -i "s/^mod_version=.*/mod_version=${new_version}/" gradle.properties
  awk -v old="$current_version" -v new="$new_version" '
    function flush(   index_) {
      for (index_ = 1; index_ <= count; index_++) { row = rows[index_]; sub(old, new, row); print row }
      for (index_ = 1; index_ <= count; index_++) { row = rows[index_]; gsub(/\*\*/, "  ", row); print row }
      count = 0
    }
    /^\| +\*\*[0-9]/ { rows[++count] = $0; next }
    { if (count) flush(); print }
    END { if (count) flush() }
  ' README.md > README.md.new && mv README.md.new README.md
  sed -i "s/discord-chat-integration-${current_version}+mc/discord-chat-integration-${new_version}+mc/" README.md
}

prepare_release() {
  local branch=$1
  switch_to "$branch"

  local minecraft_version current_version last_tag changes new_version new_tag notes
  minecraft_version=$(property minecraft_version)
  current_version=$(property mod_version)

  last_tag=$(git describe --tags --abbrev=0 --match "v*+mc${minecraft_version}" 2> /dev/null) \
    || fail "no earlier release tag for Minecraft $minecraft_version on $branch"

  changes=$(git log --no-merges --format='%s' "${last_tag}..HEAD" \
    | grep -v -i '^chore:' | grep -v '^Release [0-9]' || true)
  if [ -z "$changes" ]; then
    echo "Nothing to release on $branch: no commits since $last_tag besides chores."
    echo
    return
  fi

  new_version=$(next_version "$current_version")
  new_tag="v${new_version}+mc${minecraft_version}"
  ! git rev-parse --verify --quiet "refs/tags/$new_tag" > /dev/null || fail "tag $new_tag already exists"

  notes="$work_directory/$new_tag.md"
  write_release_notes "$new_version" "$minecraft_version" "$changes" > "$notes"

  echo "Branch:   $branch"
  echo "Last tag: $last_tag"
  echo "New tag:  $new_tag"
  echo
  cat "$notes"
  echo

  $dry_run && return

  bump_versions "$current_version" "$new_version"
  echo "Building $branch..."
  if ! ./gradlew build --quiet; then
    git checkout -- gradle.properties README.md
    fail "the build failed on $branch; its version bump was undone"
  fi

  git add gradle.properties README.md
  git commit --quiet -m "Release ${new_version}"
  git tag -a "$new_tag" -F "$notes"
  echo "Committed and tagged $new_tag."
  echo
  pending_branches+=("$branch")
  pending_tags+=("$new_tag")
}

mapfile -t branches < <(branches_to_release)
for branch in "${branches[@]}"; do
  prepare_release "$branch"
done

if $dry_run; then
  echo "Dry run: nothing changed."
  exit 0
fi
[ ${#pending_tags[@]} -gt 0 ] || exit 0

if ! $assume_yes; then
  answer=""
  if { exec 3< /dev/tty; } 2> /dev/null; then
    read -r -p "Push ${pending_tags[*]} and their branches to origin? This publishes the release. [y/N] " answer <&3 || true
    exec 3<&-
  fi
  if [ "$answer" != "y" ] && [ "$answer" != "Y" ]; then
    echo "Not pushed. To push later:"
    for index in "${!pending_tags[@]}"; do
      echo "  git push origin ${pending_branches[$index]} ${pending_tags[$index]}"
    done
    echo "To undo instead:"
    for index in "${!pending_tags[@]}"; do
      echo "  git switch ${pending_branches[$index]} && git tag -d ${pending_tags[$index]} && git reset --hard HEAD~1"
    done
    exit 0
  fi
fi

for index in "${!pending_tags[@]}"; do
  git push --quiet origin "${pending_branches[$index]}"
  git push --quiet origin "${pending_tags[$index]}"
  echo "Pushed ${pending_branches[$index]} and ${pending_tags[$index]}."
done
echo "The Release workflow now builds and publishes each tag."
