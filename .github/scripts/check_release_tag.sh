#!/usr/bin/env bash
# Fetch just the selected tag; a stale local ref must never authorize a release.
set -euo pipefail
TAG=${1:?expected v<version>}
: "${GITHUB_SHA:?missing build SHA}"
git check-ref-format "refs/tags/${TAG}"
git fetch --no-tags origin "refs/tags/${TAG}"
TAG_SHA=$(git rev-parse --verify 'FETCH_HEAD^{commit}')
HEAD_SHA=$(git rev-parse --verify 'HEAD^{commit}')
if [[ "$TAG_SHA" != "$GITHUB_SHA" || "$HEAD_SHA" != "$GITHUB_SHA" ]]; then
  echo "::error::${TAG} resolves to ${TAG_SHA}; checkout ${HEAD_SHA}, expected ${GITHUB_SHA}"
  exit 1
fi
