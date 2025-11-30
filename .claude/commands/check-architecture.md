# Architecture Check

Before making any code changes, verify the architecture rules:

1. Read `.claude/docs/ARCHITECTURE.md` for the architecture guide
2. Read `.claude/docs/CODING_RULES.md` for coding standards

Verify that any proposed changes follow:
- Clean Architecture layer dependencies (Presentation → Domain ← Data)
- No Android imports in Domain layer
- Proper naming conventions
- Correct use of dependency injection

Report any violations or concerns.
