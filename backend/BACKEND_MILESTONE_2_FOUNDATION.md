# NexaMarket Backend Milestone 2A - Foundation

Implemented:

- Externalized database credentials (`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`).
- Flyway schema migrations; Hibernate is now schema validation only.
- Initial identity schema: `users`, `roles`, `user_roles`.
- Seed roles: BUYER, SELLER, AGENT, ADMIN.
- JPA `User` and `Role` entities and repositories.
- Shared API error response and global exception handler.
- `/api/v1/health` endpoint.
- Feature-oriented package foundation for future modules.

Next milestone:

- Spring Security.
- Password hashing.
- Registration/login endpoints.
- JWT access/refresh token strategy.
- Role authorization.
- Buyer/Seller/Agent onboarding profiles.
