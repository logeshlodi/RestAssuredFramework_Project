# Part 2. Java and OOP for automation engineers

Interviewers for SDET roles test Java as hard as they test Rest Assured. The good news: a well-built framework is a tour of object-oriented design. Every concept below is shown with a class from this repository.

## Classes and objects

A **class** is a blueprint; an **object** is one instance of it with its own state.

```java
FriendsApiClient friends = new FriendsApiClient(spec); // an object of FriendsApiClient
Friend asha = friends.getFriend("999");                  // object of record Friend
```

**In the repo:** `framework/client/FriendsApiClient.java` (behaviour: create, update, patch, delete, getFriend) and `framework/client/Friend.java` (data).

## The four pillars

### Encapsulation

Hide internal state and expose only safe operations. Fields are `private`; access goes through methods that keep the object valid.

```java
public final class ConfigManager {
    private final Properties fileProperties;          // hidden
    private final Map<String, String> overrides;      // hidden, copied with Map.copyOf
    public Optional<String> find(String key) { ... }  // the only way in
}
```

**Why it matters:** callers cannot corrupt configuration halfway through a run, and you can change how lookup works (system property, then environment variable, then file) without touching any test. **Repo:** `framework/config/ConfigManager.java`; also the records that copy their lists (`framework/client/Page.java`, `UserSummary.java`) so callers cannot change them after creation.

### Inheritance

A subclass reuses and extends a parent. Use it for a true "is-a" relationship.

```java
public abstract class BaseApiClient {
    private final RequestSpecification spec;
    protected BaseApiClient(RequestSpecification spec) { this.spec = spec; }
    protected RequestSpecification request() { return given().spec(spec); }
}

public class FriendsApiClient extends BaseApiClient {
    public Response delete(String id) { return request().delete("/friends/{id}", id); }
}
```

**Repo:** `BaseApiClient` with `FriendsApiClient` and `UsersApiClient`; `BaseApiTest` (Template Method) extended by the design-pattern tests.

**Interview trap:** "Should every test extend a big BaseTest?" No. Deep inheritance chains become hard to follow and force every test to carry set-up it does not need. Keep one thin base class and prefer **composition** (a test *has* an API client) for everything else.

### Polymorphism

One interface, many forms; the right method runs at runtime.

```java
// Basic, Bearer, ApiKey, OAuth2 or NoAuth, chosen from config:
AuthStrategy auth = AuthStrategyFactory.fromConfig(config, baseUrl);
// Which apply()? Decided at runtime by the object's real class:
RequestSpecification request = auth.apply(given());
```

- **Runtime polymorphism (overriding):** each `AuthStrategy` implementation overrides `apply`.
- **Compile-time polymorphism (overloading):** `ConfigManager.get(String key)` and `get(String key, String defaultValue)`.

**Repo:** `framework/auth/*`, tested in `designpatterns/AuthStrategyTest.java`.

### Abstraction

Show what something does, hide how. Interfaces and abstract classes are the tools.

```java
@FunctionalInterface
public interface AuthStrategy {
    RequestSpecification apply(RequestSpecification request);
    default String name() { return getClass().getSimpleName(); }
}
```

Tests only know "this request gets authenticated"; they never see tokens, form posts or header names.

## Interface or abstract class?

| | Interface | Abstract class |
| --- | --- | --- |
| Multiple inheritance | A class can implement many | A class extends only one |
| State (fields) | Constants only | Instance fields allowed |
| Constructors | No | Yes |
| Methods | Abstract, `default`, `static`, `private` | Any |
| Use when | Defining a capability or role (`AuthStrategy`, Rest Assured `Filter`, TestNG `IRetryAnalyzer`) | Sharing code and state among close relatives (`BaseApiClient`, `BaseApiTest`) |

## Constructors, `this` and `super`

`FriendsApiClient(RequestSpecification spec) { super(spec); }` passes the spec up to `BaseApiClient`. `OAuth2ClientCredentialsAuth` has two constructors: the public one calls `this(tokenUrl, clientId, clientSecret, Clock.systemUTC())`, and tests use the second to inject a fake clock. That is **constructor chaining** and a simple form of **dependency injection**.

## `static`, `final` and immutability

- `static` belongs to the class, not an object. `AuthStrategyFactory.fromConfig(...)` and `SpecFactory.requestSpec(...)` are static utility methods; their classes have a `private` constructor so nobody can create them.
- `final` on a field: assigned once. On a class: cannot be extended (`ConfigManager`, `AuthStrategyFactory`). On a method: cannot be overridden (`BaseApiTest.setUpFramework()` is final so no test can break the set-up order).
- **Immutable objects** (all fields final, defensive copies) are automatically thread-safe, which matters in parallel runs.

**Danger:** `static` mutable fields are shared by every thread. The original 2022 flow (`crudflow/testcases/CreateFriendTestCase.java`) stores `createdFriendId` in a static field; it works in a serial run but breaks under parallel execution. Part 8 shows the fix with `ThreadLocal`.

## Records (Java 16+)

A record is a compact, immutable data class: constructor, accessors, `equals`, `hashCode` and `toString` are generated.

```java
public record Page<T>(int page, int total, List<T> data) {
    // compact constructor: copy the list so callers cannot change it
    public Page { data = data == null ? List.of() : List.copyOf(data); }
}
```

Jackson maps JSON to records directly: `response.as(Friend.class)`. **Repo:** `framework/client/*`, `models/*`, `service/PaymentCommand.java`.

## Generics

Generics let one type work with many element types safely.

```java
Page<UserSummary> page = response.as(new TypeRef<Page<UserSummary>>() {});
```

`TypeRef` (Rest Assured) works around **type erasure**: at runtime `Page<UserSummary>` is just `Page`, so the anonymous subclass carries the full type for Jackson. Interviewers love this question. **Repo:** `designpatterns/ApiClientPatternTest.java`.

## Collections you use every day

| Need | Use | Repo |
| --- | --- | --- |
| Ordered list of results | `List`, `List.of`, `ArrayList` | pagination collector in `ResiliencePatternsTest` |
| Key/value headers or params | `Map`, `LinkedHashMap` (keeps order) | `framework/client/ApiRequest.java` |
| Unique values, thread-safe | `ConcurrentHashMap.newKeySet()` | `parallel/ParallelSafetyTest.java` |
| Immutable copies | `List.copyOf`, `Map.copyOf` | records, `ConfigManager` |
| TestNG data rows | `Object[][]` | `datadriven/DataDrivenTest.java` |

## Exceptions

- **Checked** (`IOException`): the compiler forces you to handle or declare them (file reading in `TestDataReaders`).
- **Unchecked** (`IllegalStateException`, `IllegalArgumentException`): programming or configuration errors. `ConfigManager.get` throws `IllegalStateException` with a message that says exactly which key is missing and where to set it.
- **Try-with-resources** closes streams automatically: `try (InputStream in = ...) { ... }`.
- Wrap checked in unchecked when a caller cannot recover: `throw new UncheckedIOException(e)`.

**Good practice:** fail with a message a stranger can act on. "Missing configuration 'base.url' for environment QA. Set it in /config/qa.properties, as -Dbase.url=..., or as an environment variable" beats a `NullPointerException` three classes later.

## Lambdas, functional interfaces and streams

```java
await().until(() -> given().get(location).jsonPath().getString("status"), "DONE"::equals);
List<Object[]> rows = CASES.stream().map(c -> new Object[] {c}).toList();
```

`AuthStrategy` is a `@FunctionalInterface`, so a one-off strategy can be a lambda: `request -> request.header("X-Test", "1")`. `Supplier<String>` feeds tokens to `TokenRefreshFilter`; `Supplier<Response>` feeds calls to `RetryAfterHandler`.

## `equals`, `hashCode` and `==`

`==` compares references; `equals` compares values. Records and `String` implement `equals`. The repo's Checkstyle rules flag `StringLiteralEquality` (`"x" == s`) and `EqualsHashCode` (overriding one without the other), two classic bugs.

## SOLID, with this framework as the example

| Principle | Meaning | In the repo |
| --- | --- | --- |
| **S**ingle responsibility | One reason to change | `SpecFactory` builds specs; `ConfigManager` reads config; `FriendsApiClient` knows friend endpoints |
| **O**pen/closed | Add behaviour without editing existing code | New auth scheme = new `AuthStrategy` class plus one factory case |
| **L**iskov substitution | Any subtype works where the parent is expected | Every `AuthStrategy` can be passed to `SpecFactory.requestSpec` |
| **I**nterface segregation | Small, focused interfaces | `AuthStrategy` has one abstract method |
| **D**ependency inversion | Depend on abstractions, inject concrete ones | Clients take a `RequestSpecification`; the OAuth strategy takes a `Clock` |

Also: **DRY** (do not repeat yourself: specs and clients), **KISS** (the Checkstyle set is deliberately small), **YAGNI** (no abstraction until a second use appears), **composition over inheritance**.

## Java questions you must be able to answer

1. Difference between JDK, JRE and JVM? JDK = tools plus JRE; JRE = JVM plus libraries; JVM runs bytecode.
2. Why is `String` immutable? Security, caching (string pool), thread safety, safe hash keys.
3. `String` vs `StringBuilder` vs `StringBuffer`? Immutable / mutable fast / mutable synchronized.
4. `ArrayList` vs `LinkedList`? Fast random access vs fast insert/delete in the middle.
5. `HashMap` internals? Array of buckets; `hashCode` picks the bucket; `equals` finds the key; collisions become a list then a tree.
6. `HashMap` vs `ConcurrentHashMap`? Not thread-safe vs fine-grained thread-safe.
7. Overloading vs overriding? Same name, different parameters, compile time / same signature in subclass, runtime.
8. Can you override a static method? No, you can only hide it.
9. `final`, `finally`, `finalize`? Modifier / block that always runs / deprecated GC hook.
10. Checked vs unchecked exception? Must be declared or handled / need not be.
11. What is a functional interface? Exactly one abstract method; can be a lambda target.
12. What does `Optional` solve? Makes "may be absent" explicit instead of returning null (`ConfigManager.find`).
13. What is type erasure? Generic types are removed at compile time; hence `TypeRef`.
14. How do you make a class immutable? `final` class, `private final` fields, no setters, defensive copies.
15. What is a `ThreadLocal`? One value per thread; used for per-test state in parallel runs.
