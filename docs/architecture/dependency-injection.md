## Dependency Injection (Koin)

Every module has exactly one file in `di/`:

```kotlin
// di/someFeatureModule.kt
val someFeatureModule = module {
    singleOf(::SomeRepositoryImpl).bind<SomeRepository>()
    factoryOf(::GetSomethingFlowUseCase).bind<GetSomethingFlow>()
    factoryOf(::AnotherUseCaseImpl)
    factoryOf(::SomeUseCases)
    viewModelOf(::SomeViewModel)
}
```

**Register the new module** in `core/provider/koin/src/commonMain/.../CommonKoinUtils.kt`:

```kotlin
val modules = listOf(
    // ... existing modules
    someFeatureModule,
)
```

**Keep type names unique.** Koin on Kotlin/JS, the web app's target, keys a type by its simple name, so two bound classes
named alike in different packages take each other's place at runtime. `WebTypeNamesTest` fails on two top-level types of
one name in the sources the web compiles (nested ones count too in what only the web compiles), and
`CommonKoinGraphTest` on two bound types of one name in the desktop graph.
