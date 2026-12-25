#!/usr/bin/env bash
set -euo pipefail

if [[ -z "${MODRINTH_TOKEN:-}" || -z "${MODRINTH_PROJECT:-}" ]]; then
  echo "::notice::Modrinth is not set up, nothing was sent"
  exit 0
fi

version="${GITHUB_REF_NAME#v}"
fabric_api="P7dR8mSH"
notes="$(awk -v head="## [$version]" 'index($0, head) == 1 { on = 1; next } /^## \[/ { on = 0 } on' CHANGELOG.md)"

send() {
  local minecraft="$1" jar="$2"
  jq --null-input \
    --arg version "$version" --arg minecraft "$minecraft" --arg notes "$notes" \
    --arg project "$MODRINTH_PROJECT" --arg api "$fabric_api" \
    '{
      project_id: $project, name: "Gewebe \($version) for \($minecraft)",
      version_number: "\($version)+\($minecraft)", changelog: $notes,
      game_versions: [$minecraft], loaders: ["fabric"], version_type: "beta", featured: false,
      dependencies: [{ project_id: $api, dependency_type: "required" }],
      file_parts: ["jar"], primary_file: "jar"
    }' > build/modrinth.json

  curl --fail-with-body --silent --show-error \
    --header @<(printf "Authorization: %s" "$MODRINTH_TOKEN") \
    --form "data=<build/modrinth.json;type=application/json" \
    --form "jar=@$jar;type=application/java-archive" \
    "https://api.modrinth.com/v2/version"
}

send 1.21.1 "fabric/build/libs/gewebe-fabric-$version.jar"
send 26.4.1 "fabric-26/build/libs/gewebe-fabric-26-$version.jar"
