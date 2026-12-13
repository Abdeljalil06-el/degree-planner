#!/usr/bin/env bash
# Publishes the installers (installers/) and the sample programme on GitHub.
#
# Usage:   packaging/publish-release.sh v1.2.0    a release for a version tag
#          packaging/publish-release.sh latest    the "latest" pre-release, replaced at every push to main
# Needs gh (the GitHub CLI) and GITHUB_TOKEN, a token allowed to write the repository's contents (CircleCI project
# settings, environment variables). Used by CircleCI.
set -euo pipefail

TAG="$1"
REPOSITORY="${CIRCLE_PROJECT_USERNAME}/${CIRCLE_PROJECT_REPONAME}"
FILES=(installers/* samples/bsc-computer-science.sql)

if [ "$TAG" = latest ]; then
    # One "latest" pre-release only: the previous one and its tag are replaced.
    gh release delete latest --repo "$REPOSITORY" --yes --cleanup-tag || true
    gh release create latest "${FILES[@]}" --repo "$REPOSITORY" --prerelease --target "$CIRCLE_SHA1" \
        --title "Latest build of main" \
        --notes "Built automatically from commit ${CIRCLE_SHA1}. Not a stable version: use a numbered release for that."
else
    gh release create "$TAG" "${FILES[@]}" --repo "$REPOSITORY" --verify-tag \
        --title "Degree Planner ${TAG#v}" --generate-notes
fi
