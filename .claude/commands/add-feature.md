# Add New Feature Guide

When adding a new feature to this project, follow these steps in order:

## Prerequisites
1. Read `CLAUDE.md` for project overview
2. Read `.claude/docs/ARCHITECTURE.md` for layer structure
3. Read `.claude/docs/CODING_RULES.md` for coding standards

## Implementation Order

### Step 1: Domain Layer (No dependencies)
- [ ] Create domain model in `domain/model/`
- [ ] Create repository interface in `domain/repository/`
- [ ] Create use case in `domain/usecase/`

### Step 2: Data Layer (Implements Domain)
- [ ] Create DTOs in `data/remote/dto/`
- [ ] Create API service in `data/remote/api/`
- [ ] Create entity in `data/local/entity/` (if needed)
- [ ] Create DAO in `data/local/dao/` (if needed)
- [ ] Implement repository in `data/repository/`
- [ ] Create mappers in `data/mapper/`

### Step 3: Dependency Injection
- [ ] Add API service provider in `di/NetworkModule.kt`
- [ ] Add DAO provider in `di/DatabaseModule.kt` (if needed)
- [ ] Add repository binding in `di/RepositoryModule.kt`

### Step 4: Presentation Layer
- [ ] Create ViewModel in `presentation/features/{name}/viewmodel/`
- [ ] Create Fragment in `presentation/features/{name}/ui/`
- [ ] Create layout in `res/layout/`
- [ ] Add navigation if needed

## Checklist
- [ ] No Android imports in domain layer
- [ ] All classes use constructor injection
- [ ] StateFlow used for state management
- [ ] Result<T> used for error handling
- [ ] ViewBinding cleanup in onDestroyView

Ask the user which feature they want to add and guide them through the process.
