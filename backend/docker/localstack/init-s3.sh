#!/bin/sh
set -eu

awslocal s3api create-bucket \
  --bucket streaming-platform-videos \
  --region us-east-1 || true
