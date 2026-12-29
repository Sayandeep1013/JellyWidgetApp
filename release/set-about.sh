#!/usr/bin/env bash
set -eu
gh repo edit Sayandeep1013/JellyWidgetApp \
  --description "A little wobble for your Android home screen. A stretchable jelly clock, a 25-minute focus rocket and a water tracker, with transparent widgets that work offline." \
  --add-topic android --add-topic android-widgets --add-topic appwidget \
  --add-topic clock-widget --add-topic focus-timer --add-topic water-tracker \
  --add-topic remoteviews --add-topic java --add-topic offline
