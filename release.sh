#!/usr/bin/env bash
set -euo pipefail

usage() {
  cat <<'EOF'
Usage: ./release.sh [patch|minor|major] [--notes FILE] [--dry-run] [--yes]

Releases every Minecraft version under versions/ from one commit, with one tag per version.
When nothing but chores changed since the last release, it releases only the Minecraft versions
that have no release of the current mod_version yet, without bumping it.

  patch|minor|major  which part of mod_version to bump (default: patch)
  --notes FILE       use FILE as the release notes instead of the commit subjects;
                     {version} and {minecraft_version} in it are filled in per Minecraft version
  --dry-run          show the new tags and release notes, change nothing
  --yes, -y          push without asking
EOF
}

bump=patch
bump_given=false
dry_run=false
assume_yes=false
notes_file=""
while [ $# -gt 0 ]; do
  case "$1" in
    patch|minor|major) bump=$1; bump_given=true ;;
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
  elif [ "$mode" = bump ]; then
    echo "**Changes**"
    echo "$changes" | sed 's/^/- /'
  else
    echo "**Changes**"
    echo "- Built for Minecraft ${minecraft_version}. Otherwise the same as ${new_version} for the other Minecraft versions."
  fi
}

write_download_table() {
  local mod_version=$1 table_mode=$2
  shift 2
  awk -v mod_version="$mod_version" -v table_mode="$table_mode" -v versions="$*" '
    function trim(text) { gsub(/^ +| +$/, "", text); return text }
    function unbold(text) { gsub(/\*\*/, "", text); return text }
    function repeat(character, count,   result) { result = ""; while (count-- > 0) result = result character; return result }
    function center(text, width,   left) {
      left = int((width - length(text)) / 2)
      return repeat(" ", left) text repeat(" ", width - length(text) - left)
    }
    function newer(first, second,   first_parts, second_parts, part) {
      split(unbold(first), first_parts, "."); split(unbold(second), second_parts, ".")
      for (part = 1; part <= 4; part++)
        if (first_parts[part] + 0 != second_parts[part] + 0) return first_parts[part] + 0 > second_parts[part] + 0
      return 0
    }
    function print_row(row,   column, line) {
      line = "|"
      for (column = 1; column <= column_count; column++) line = line center(cells[row, column], widths[column]) "|"
      print line
    }
    { lines[++line_count] = $0 }
    END {
      for (line = 1; line <= line_count && !table_start; line++) if (lines[line] ~ /^\| *Mod version *\|/) table_start = line
      if (!table_start) { print "error: the Download table was not found in README.md" > "/dev/stderr"; exit 1 }
      table_end = table_start
      while (table_end < line_count && lines[table_end + 1] ~ /^\|/) table_end++
      column_count = split(lines[table_start], parts, "|") - 2

      for (line = table_start; line <= table_end; line++) {
        if (line == table_start + 1) continue
        split(lines[line], parts, "|")
        row_count++
        for (column = 1; column <= column_count; column++) cells[row_count, column] = trim(parts[column + 1])
        if (line == table_start) continue
        if (!template) template = row_count
        if (cells[row_count, 1] ~ /^\*\*/ && table_mode == "add") { bold_rows[++bold_count] = row_count; continue }
        if (cells[row_count, 1] ~ /^\*\*/) for (column = 1; column <= column_count; column++) cells[row_count, column] = unbold(cells[row_count, column])
        older_rows[++older_count] = row_count
      }
      if (!template) { print "error: the Download table in README.md has no rows" > "/dev/stderr"; exit 1 }

      version_count = split(versions, listed_versions, " ")
      for (index_ = 1; index_ <= version_count; index_++) {
        found = 0
        for (bold = 1; bold <= bold_count; bold++) if (cells[bold_rows[bold], 2] == "**" listed_versions[index_] "**") found = 1
        if (found) continue
        row_count++
        for (column = 1; column <= column_count; column++) cells[row_count, column] = unbold(cells[template, column])
        cells[row_count, 1] = "**" mod_version "**"
        cells[row_count, 2] = "**" listed_versions[index_] "**"
        bold_rows[++bold_count] = row_count
      }
      for (bold = 2; bold <= bold_count; bold++) {
        moving = bold_rows[bold]
        for (other = bold - 1; other >= 1 && newer(cells[moving, 2], cells[bold_rows[other], 2]); other--) bold_rows[other + 1] = bold_rows[other]
        bold_rows[other + 1] = moving
      }

      for (row = 1; row <= row_count; row++)
        for (column = 1; column <= column_count; column++)
          if (length(cells[row, column]) + 2 > widths[column]) widths[column] = length(cells[row, column]) + 2

      for (line = 1; line < table_start; line++) print lines[line]
      print_row(1)
      separator = "|"
      for (column = 1; column <= column_count; column++) separator = separator ":" repeat("-", widths[column] - 2) ":|"
      print separator
      for (bold = 1; bold <= bold_count; bold++) print_row(bold_rows[bold])
      for (older = 1; older <= older_count; older++) print_row(older_rows[older])
      for (line = table_end + 1; line <= line_count; line++) print lines[line]
    }
  ' README.md > README.md.new && mv README.md.new README.md
}

bump_versions() {
  local current_version=$1 new_version=$2
  sed -i "s/^mod_version=.*/mod_version=${new_version}/" gradle.properties
  write_download_table "$new_version" new "${minecraft_versions[@]}"
  sed -i "s/discord-chat-integration-${current_version}+mc/discord-chat-integration-${new_version}+mc/" README.md
}

mapfile -t minecraft_versions < <(find versions -mindepth 1 -maxdepth 1 -type d -printf '%f\n' | sort -V)
[ ${#minecraft_versions[@]} -gt 0 ] || fail "no Minecraft versions found under versions/"

current_version=$(property mod_version)
last_tag=$(git describe --tags --abbrev=0 --match 'v*+mc*' 2> /dev/null) || fail "no earlier release tag on $branch"

changes=$(git log --no-merges --format='%s' "${last_tag}..HEAD" \
  | grep -v -i '^chore:' | grep -v '^Release [0-9]' || true)
unreleased_versions=()
for minecraft_version in "${minecraft_versions[@]}"; do
  if ! git rev-parse --verify --quiet "refs/tags/v${current_version}+mc${minecraft_version}" > /dev/null; then
    unreleased_versions+=("$minecraft_version")
  fi
done

if [ -n "$changes" ]; then
  mode=bump
  new_version=$(next_version "$current_version")
  release_versions=("${minecraft_versions[@]}")
elif [ ${#unreleased_versions[@]} -gt 0 ]; then
  $bump_given && fail "nothing but chores changed since $last_tag, so there is nothing to bump; run without $bump to release ${current_version} for Minecraft ${unreleased_versions[*]}"
  mode=new-minecraft-versions
  new_version=$current_version
  release_versions=("${unreleased_versions[@]}")
else
  echo "Nothing to release: no commits since $last_tag besides chores, and every Minecraft version has a ${current_version} release."
  exit 0
fi

new_tags=()
for minecraft_version in "${release_versions[@]}"; do
  new_tag="v${new_version}+mc${minecraft_version}"
  ! git rev-parse --verify --quiet "refs/tags/$new_tag" > /dev/null || fail "tag $new_tag already exists"
  new_tags+=("$new_tag")
  write_release_notes "$new_version" "$minecraft_version" "$changes" > "$work_directory/$new_tag.md"
done

echo "Branch:   $branch"
echo "Last tag: $last_tag"
if [ "$mode" = bump ]; then
  echo "Version:  $current_version -> $new_version"
else
  echo "Version:  $current_version, unchanged: nothing but chores since $last_tag"
  echo "Releases: only the Minecraft versions without a $current_version release yet"
fi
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
if [ "$mode" = bump ]; then
  bump_versions "$current_version" "$new_version"
  commit_message="Release ${new_version}"
else
  write_download_table "$new_version" add "${minecraft_versions[@]}"
  commit_message="Release ${new_version} for Minecraft ${release_versions[*]}"
fi
echo "Building every Minecraft version..."
if ! ./gradlew build --quiet; then
  git checkout -- gradle.properties README.md
  fail "the build failed; the changes to gradle.properties and README.md were undone"
fi

committed=false
git add gradle.properties README.md
if ! git diff --cached --quiet; then
  git commit --quiet -m "$commit_message"
  committed=true
fi
for new_tag in "${new_tags[@]}"; do
  git tag -a "$new_tag" -F "$work_directory/$new_tag.md"
done
if $committed; then
  echo "Committed ${commit_message} and tagged ${new_tags[*]}."
else
  echo "README.md already listed the release; tagged ${new_tags[*]} on the current commit."
fi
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
    if $committed; then
      echo "  git tag -d ${new_tags[*]} && git reset --hard HEAD~1"
    else
      echo "  git tag -d ${new_tags[*]}"
    fi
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
