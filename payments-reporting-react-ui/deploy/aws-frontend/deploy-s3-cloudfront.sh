#!/usr/bin/env bash
set -euo pipefail

AWS_REGION="${AWS_REGION:?Set AWS_REGION}"
S3_BUCKET="${S3_BUCKET:?Set S3_BUCKET}"
CLOUDFRONT_DISTRIBUTION_ID="${CLOUDFRONT_DISTRIBUTION_ID:?Set CLOUDFRONT_DISTRIBUTION_ID}"
API_BASE_URL="${API_BASE_URL:?Set API_BASE_URL}"

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
TEMP_ENV_FILE="${ROOT_DIR}/.env.production.local"

cleanup() {
  rm -f "${TEMP_ENV_FILE}"
}

trap cleanup EXIT

cat > "${TEMP_ENV_FILE}" <<EOF
VITE_API_BASE_URL=${API_BASE_URL}
EOF

cd "${ROOT_DIR}"
npm ci
npm run build

aws s3 sync dist/ "s3://${S3_BUCKET}" \
  --region "${AWS_REGION}" \
  --delete \
  --cache-control "public,max-age=300"

aws cloudfront create-invalidation \
  --distribution-id "${CLOUDFRONT_DISTRIBUTION_ID}" \
  --paths "/*"

echo "Frontend deployed to s3://${S3_BUCKET} and CloudFront invalidation started."
