# AWS frontend deployment

This folder contains the fastest production path for the React UI:
- build the Vite app with a production API base URL
- upload the static files to S3
- invalidate CloudFront

## Recommended AWS shape
- S3 bucket for static hosting origin
- CloudFront distribution in front of that bucket
- backend API exposed separately, for example:
  - `https://api.example.com`

## Required tools
- `aws` CLI configured with credentials and region
- `npm`

## Deploy steps
1. Copy the production env example and fill in your API URL:
   ```bash
   cp deploy/aws-frontend/.env.production.example .env.production.local
   ```
2. Export the deployment variables:
   ```bash
   export AWS_REGION=us-east-1
   export S3_BUCKET=my-payments-reporting-ui
   export CLOUDFRONT_DISTRIBUTION_ID=E1234567890
   export API_BASE_URL=https://api.example.com
   ```
3. Run the deploy script:
   ```bash
   ./deploy/aws-frontend/deploy-s3-cloudfront.sh
   ```

## Notes
- The script writes a temporary `.env.production.local` before the build so the app points at your AWS backend.
- The script assumes CloudFront fronts the S3 bucket and invalidates `/*` after upload.
- If you prefer a separate CI/CD pipeline later, this script is still a good baseline for GitHub Actions or CodeBuild.
