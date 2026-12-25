#!/usr/bin/env bash
set -euo pipefail

if [[ -z "${CENTRAL_USER:-}" || -z "${CENTRAL_PASSWORD:-}" || -z "${SIGNING_KEY:-}" ]]; then
  echo "::notice::Maven Central is not set up, nothing was sent"
  exit 0
fi

rm -rf build/bundle build/bundle.zip
./gradlew publishAllPublicationsToBundleRepository
find build/bundle -name "maven-metadata*" -delete
(cd build/bundle && zip -qr ../bundle.zip .)

token="$(printf "%s:%s" "$CENTRAL_USER" "$CENTRAL_PASSWORD" | base64 -w0)"
curl --fail-with-body --silent --show-error \
  --header @<(printf "Authorization: Bearer %s" "$token") \
  --form "bundle=@build/bundle.zip" \
  "https://central.sonatype.com/api/v1/publisher/upload?name=gewebe-${GITHUB_REF_NAME#v}&publishingType=AUTOMATIC"
