#!/usr/bin/env bash
# Deploy the built site (docs/) to Firebase Hosting.
# Project: tabadel-edu (Spark plan, no billing). Sites: tabadel-app and tabadel-edu.
# Run from Cloud Shell (it is already signed in): bash deploy-firebase.sh
set -e
cd "$(dirname "$0")"
printf '%s' '{"hosting":[{"site":"tabadel-edu","public":"docs"},{"site":"tabadel-app","public":"docs"}]}' > firebase.json
firebase deploy --only hosting --project tabadel-edu
