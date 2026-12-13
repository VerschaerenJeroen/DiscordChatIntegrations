#!/usr/bin/env bash
set -euo pipefail

bump=patch
dry_run=false
assume_yes=false
for argument in "$@"; do
  case "$argument" in
    patch|minor|major) bump=$argument ;;
    --dry-run) dry_run=true ;;
    --yes|-y) assume_yes=true ;;
    *) echo "Unknown argument: $argument" >&2; exit 2 ;;
  esac
done

fail() { echo "error: $*" >&2; exit 1; }

cd "$(git rev-parse --show-toplevel)"

branch=$(git symbolic-ref --short HEAD) || fail "not on a branch"
[ -z "$(git status --porcelain)" ] || fail "the working tree has uncommitted changes"

git fetch --quiet origin --tags
if git rev-parse --verify --quiet "origin/$branch" > /dev/null; then
  [ -z "$(git rev-list "HEAD..origin/$branch")" ] || fail "$branch is behind origin/$branch; pull first"
fi

property() { grep "^$1=" gradle.properties | cut -d= -f2 | tr -d '\r'; }
minecraft_version=$(property minecraft_version)
current_version=$(property mod_version)

last_tag=$(git describe --tags --abbrev=0 --match "v*+mc${minecraft_version}" 2> /dev/null) \
  || fail "no earlier release tag for Minecraft $minecraft_version on this branch"

changes=$(git log --no-merges --format='%s' "${last_tag}..HEAD" \
  | grep -v -i '^chore:' | grep -v '^Release [0-9]' || true)
if [ -z "$changes" ]; then
  echo "Nothing to release on $branch: no commits since $last_tag besides chores."
  exit 0
fi

IFS=. read -r major minor patch <<< "$current_version"
case "$bump" in
  major) new_version="$((major + 1)).0.0" ;;
  minor) new_version="${major}.$((minor + 1)).0" ;;
  patch) new_version="${major}.${minor}.$((patch + 1))" ;;
esac
new_tag="v${new_version}+mc${minecraft_version}"
! git rev-parse --verify --quiet "refs/tags/$new_tag" > /dev/null || fail "tag $new_tag already exists"

changelog_file=$(mktemp)
trap 'rm -f "$changelog_file"' EXIT
{
  echo "Discord Chat Integration ${new_version} for Minecraft ${minecraft_version}"
  echo
  echo "**Changes**"
  echo "$changes" | sed 's/^/- /'
} > "$changelog_file"

echo "Branch:   $branch"
echo "Last tag: $last_tag"
echo "New tag:  $new_tag"
echo
cat "$changelog_file"
echo

if $dry_run; then
  echo "Dry run: nothing changed."
  exit 0
fi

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

echo "Building..."
if ! ./gradlew build --quiet; then
  git checkout -- gradle.properties README.md
  fail "the build failed; the version bump was undone"
fi

git add gradle.properties README.md
git commit --quiet -m "Release ${new_version}"
git tag -a "$new_tag" -F "$changelog_file"
echo "Committed and tagged $new_tag."

if ! $assume_yes; then
  read -r -p "Push $branch and $new_tag to origin? This publishes the release. [y/N] " answer
  if [ "$answer" != "y" ] && [ "$answer" != "Y" ]; then
    echo "Not pushed. To push later: git push origin $branch $new_tag"
    echo "To undo instead:          git tag -d $new_tag && git reset --hard HEAD~1"
    exit 0
  fi
fi

git push --quiet origin "$branch"
git push --quiet origin "$new_tag"
echo "Pushed. The Release workflow now builds and publishes $new_tag."
