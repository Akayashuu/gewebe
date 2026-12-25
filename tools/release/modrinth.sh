#!/usr/bin/env bash
set -euo pipefail

if [[ -z "${MODRINTH_TOKEN:-}" || -z "${MODRINTH_PROJECT:-}" ]]; then
  echo "::notice::Modrinth is not set up, nothing was sent"
  exit 0
fi

version="${GITHUB_REF_NAME#v}"
minecraft="1.21.1"
fabric_api="P7dR8mSH"
jar="fabric/build/libs/gewebe-fabric-$version.jar"
notes="$(awk -v head="## [$version]" 'index($0, head) == 1 { on = 1; next } /^## \[/ { on = 0 } on' CHANGELOG.md)"

jq --null-input \
  --arg version "$version" --arg minecraft "$minecraft" --arg notes "$notes" \
  --arg project "$MODRINTH_PROJECT" --arg api "$fabric_api" \
  '{
    project_id: $project, name: "Gewebe \($version)", version_number: $version, changelog: $notes,
    game_versions: [$minecraft], loaders: ["fabric"], version_type: "beta", featured: false,
    dependencies: [{ project_id: $api, dependency_type: "required" }],
    file_parts: ["jar"], primary_file: "jar"
  }' > build/modrinth.json

curl --fail-with-body --silent --show-error \
  --header @<(printf "Authorization: %s" "$MODRINTH_TOKEN") \
  --form "data=<build/modrinth.json;type=application/json" \
  --form "jar=@$jar;type=application/java-archive" \
  "https://api.modrinth.com/v2/version"
