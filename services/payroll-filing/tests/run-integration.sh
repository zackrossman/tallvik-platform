#!/usr/bin/env bash
set -euo pipefail

aws s3 cp "s3://${ARTIFACT_BUCKET}/payroll-fixtures/latest.zip" /tmp/fixtures.zip
unzip -q /tmp/fixtures.zip -d tests/fixtures
dotnet test -c Release --filter Category=Integration
