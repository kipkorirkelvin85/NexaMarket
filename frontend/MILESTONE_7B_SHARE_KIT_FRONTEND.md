# NexaMarket Milestone 7B — Agent Share Kit Frontend

## Scope

Milestone 7B connects the validated 7A referral backend to the Agent browser experience.

Implemented:
- Share Kit page per promoted product.
- Product image, customer price, Agent commission, Agent code, referral code and referral URL.
- Live tracked click count with manual refresh.
- Copy referral URL.
- Copy ready-to-share promotional message.
- WhatsApp sharing.
- Native Web Share API with copy-link fallback.
- Public `/r/[code]` referral landing route.
- Referral click registration before product redirect.
- Attribution token persistence in localStorage plus a SameSite=Lax browser cookie for later checkout integration.
- Invalid/expired referral fallback to the marketplace.
- Share Kit shortcuts from My Promotions and Agent product detail.

Not implemented in this milestone:
- Commission creation from clicks.
- Orders / checkout attribution consumption.
- Agent wallet or commission ledger.
- Media downloading or cloud image upload.

## Attribution browser storage

The current frontend stores the opaque attribution token and metadata under `nexamarket_referral_attribution` in localStorage and mirrors only the attribution token into a `nexamarket_attribution` SameSite=Lax cookie. The later checkout milestone should send this token to Spring Boot for server-side validation rather than trusting any Agent identity submitted by the browser.
