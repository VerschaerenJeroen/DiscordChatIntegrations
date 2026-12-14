#!/usr/bin/env bash
set -euo pipefail

usage() {
  cat <<'EOF'
Usage: ./release.sh [patch|minor|major] [--notes FILE] [--dry-run] [--yes]

Releases every Minecraft version under versions/ from one commit, with one tag per version.

  patch|minor|major  which part of mod_version to bump (default: patch)
  --notes FILE       use FILE as the release notes instead of the commit subjects;
                     {version} and {minecraft_version} in it are filled in per Minecraft version
  --dry-run          show the new tags and release notes, change nothing
  --yes, -y          push without asking
EOF
}

bump=patch
dry_run=false
assume_yes=false
notes_file=""
while [ $# -gt 0 ]; do
  case "$1" in
    patch|minor|major) bump=$1 ;;
    --notes) [ $# -ge 2 ] || { usage >&2; exit 2; }; notes_file=$2; shift ;;
    --notes=*) notes_file=${1#--notes=} ;;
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

git symbolic-ref --quiet HEAD > /dev/null || fail "not on a branch"
[ -z "$(git status --porcelain --untracked-files=no)" ] || fail "the working tree has uncommitted changes"

work_directory=$(mktemp -d)
trap 'rm -rf "$work_directory"' EXIT

git fetch --quiet origin --tags

branch=$(git symbolic-ref --short HEAD)
if git rev-parse --verify --quiet "origin/$branch" > /dev/null; then
  [ -z "$(git rev-list "HEAD..origin/$branch")" ] || fail "$branch is behind origin/$branch; pull first"
fi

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

mapfile -t minecraft_versions < <(find versions -mindepth 1 -maxdepth 1 -type d -printf '%f\n' | sort -V)
[ ${#minecraft_versions[@]} -gt 0 ] || fail "no Minecraft versions found under versions/"

current_version=$(property mod_version)
last_tag=$(git describe --tags --abbrev=0 --match 'v*+mc*' 2> /dev/null) || fail "no earlier release tag on $branch"

changes=$(git log --no-merges --format='%s' "${last_tag}..HEAD" \
  | grep -v -i '^chore:' | grep -v '^Release [0-9]' || true)
if [ -z "$changes" ]; then
  echo "Nothing to release: no commits since $last_tag besides chores."
  exit 0
fi

new_version=$(next_version "$current_version")
new_tags=()
for minecraft_version in "${minecraft_versions[@]}"; do
  new_tag="v${new_version}+mc${minecraft_version}"
  ! git rev-parse --verify --quiet "refs/tags/$new_tag" > /dev/null || fail "tag $new_tag already exists"
  new_tags+=("$new_tag")
  write_release_notes "$new_version" "$minecraft_version" "$changes" > "$work_directory/$new_tag.md"
done

echo "Branch:   $branch"
echo "Last tag: $last_tag"
echo "Version:  $current_version -> $new_version"
echo
for new_tag in "${new_tags[@]}"; do
  echo "--- $new_tag"
  cat "$work_directory/$new_tag.md"
  echo
done

if $dry_run; then
  echo "Dry run: nothing changed."
  exit 0
fi
bump_versions "$current_version" "$new_version"
echo "Building every Minecraft version..."
if ! ./gradlew build --quiet; then
  git checkout -- gradle.properties README.md
  fail "the build failed; the version bump was undone"
fi

git add gradle.properties README.md
git commit --quiet -m "Release ${new_version}"
for new_tag in "${new_tags[@]}"; do
  git tag -a "$new_tag" -F "$work_directory/$new_tag.md"
done
echo "Committed Release ${new_version} and tagged ${new_tags[*]}."
echo

if ! $assume_yes; then
  answer=""
  if { exec 3< /dev/tty; } 2> /dev/null; then
    read -r -p "Push $branch with ${new_tags[*]} to origin? This publishes the release. [y/N] " answer <&3 || true
    exec 3<&-
  fi
  if [ "$answer" != "y" ] && [ "$answer" != "Y" ]; then
    echo "Not pushed. To push later:"
    echo "  git push origin $branch"
    for new_tag in "${new_tags[@]}"; do
      echo "  git push origin $new_tag"
    done
    echo "To undo instead:"
    echo "  git tag -d ${new_tags[*]} && git reset --hard HEAD~1"
    exit 0
  fi
fi

git push --quiet origin "$branch"
echo "Pushed $branch."
for new_tag in "${new_tags[@]}"; do
  git push --quiet origin "$new_tag"
  echo "Pushed $new_tag."
done
echo "The Release workflow now builds and publishes each tag."
