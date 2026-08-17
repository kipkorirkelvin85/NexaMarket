# NexaMarket Frontend Auth Integration

This milestone connects the existing NexaMarket landing page to the validated Spring Boot Milestones 2B/3/3B APIs.

## Implemented browser flows
- `/register` for BUYER, SELLER, AGENT (ADMIN remains blocked from public registration)
- `/login` for buyer/seller/agent
- `/admin/login` for internally provisioned administrators
- access-token session handling plus HttpOnly refresh-cookie restoration
- backend-driven `/api/v1/session/route` redirects
- `/buyer/onboarding`
- `/seller/onboarding`, pending/rejected verification states, `/seller/dashboard`
- `/agent/onboarding`, pending/rejected verification states, `/agent/dashboard`
- `/admin/dashboard` with live pending seller/agent approval and rejection
- `/marketplace` buyer placeholder until catalogue Milestone 4A

## Expected local services
- Next.js: http://localhost:3000
- Spring Boot: http://localhost:8080
- Backend CORS allows http://localhost:3000

## Security model
- access token is held in sessionStorage for the browser tab
- refresh token remains in the backend-issued HttpOnly cookie and is never read by JavaScript
- failed access-token requests can refresh once and retry
- protected screens verify user roles client-side while Spring Security remains authoritative server-side

## Next milestone
Milestone 4A: Categories & Product Foundation.
