# Project Conventions for Aider & AI Coding Assistants

## Technology Stack
- Java 21, Spring Boot 4.1.0, Spring Data REST, Spring Security, JPA/Hibernate, Flyway.
- Testing: Cucumber 7.34.4, JUnit 5, MockMvc.

## Architectural Guidelines
1. **Spring Data REST First**: Do NOT implement Spring `@RestController` or Service layers for standard CRUD. Use `@RepositoryRestResource` interfaces.
2. **Entity Pattern**: Domain entities extend `UriEntity<Long>` and use Lombok `@Data` and `@EqualsAndHashCode(callSuper = true)`.
3. **Security Pattern**: Row-level access control MUST be implemented using SpEL queries in `@RepositoryRestResource` interfaces and ownership checks in `@RepositoryEventHandler` using the persisted owner.
4. **Lifecycle Hooks**: Use `@RepositoryEventHandler` for ownership, validation, and security checks. Do not trust client-sent owner/timestamp fields.
5. **Time Types**: Use `Instant` for server-managed timestamps (`createdAt`, `achievedAt`, `updatedAt`).
6. **BDD Step Definitions**: Do NOT repeat `@SpringBootTest` or Spring context config in step definition classes. Reuse `StepDefs.java`.
7. **Packages structure**: use `domain` for entities, `repository` for repositories, `handler` for event handlers, `config` for configuration and `controller` only for non-CRUD auth/identity endpoints.

## Stage Playbooks (`skills/`)
- `skills/sdd-feature-designer/SKILL.md`
- `skills/sdd-cucumber-steps/SKILL.md`
- `skills/spring-datarest-entity/SKILL.md`
- `skills/spring-datarest-handler/SKILL.md`
- `skills/sdd-bdd-verifier/SKILL.md`
