# Pre-Commit Check

Before committing changes, verify the following:

## Read Standards
1. Read `.claude/docs/CODING_RULES.md` section "Checklist Before Commit"

## Automated Checks
Run the following commands:
```bash
./gradlew lint
./gradlew test
./gradlew assembleDebug
```

## Manual Checklist
- [ ] No Android imports in domain layer
- [ ] All ViewModels use @HiltViewModel
- [ ] All Fragments use @AndroidEntryPoint
- [ ] StateFlow used (not LiveData)
- [ ] Result<T> for fallible operations
- [ ] Proper null safety
- [ ] ViewBinding cleanup in onDestroyView
- [ ] No GlobalScope usage
- [ ] DTOs/Entities mapped to Domain
- [ ] Meaningful variable names
- [ ] No sensitive data in logs

Report any issues found.
