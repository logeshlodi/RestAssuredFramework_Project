# Part 12. Coding exercises with solutions

Try each one before reading the solution. They are the kind of live-coding tasks set in SDET interviews.

### Exercise 1. GET, then assert three things

Call `GET /users/42` and check status 200, JSON content type, and that `roles` contains `tester`.

```java
given().baseUri(api.baseUrl()).accept(ContentType.JSON)
.when().get("/users/{id}", 42)
.then().statusCode(200)
       .contentType(ContentType.JSON)
       .body("roles", hasItem("tester"));
```

### Exercise 2. Create, extract the id, read it back

```java
String id = given().baseUri(api.baseUrl()).contentType(ContentType.JSON)
        .body(FriendBuilder.aFriend().withFirstName("Asha").build())
    .when().post("/friends")
    .then().statusCode(201).extract().path("id");

given().baseUri(api.baseUrl()).get("/friends/{id}", id).then().statusCode(200);
```

### Exercise 3. Find the oldest user's name with GPath

```java
String oldest = given().baseUri(api.baseUrl()).get("/users").jsonPath()
        .getString("data.max { it.age }.name");
```

Follow-up: without GPath, using Java streams:

```java
List<Map<String, Object>> users = response.jsonPath().getList("data");
String oldest = users.stream()
        .max(Comparator.comparingInt(u -> (Integer) u.get("age")))
        .map(u -> (String) u.get("name")).orElseThrow();
```

### Exercise 4. Write a filter that adds a correlation id

```java
public final class CorrelationIdFilter implements Filter {
    @Override
    public Response filter(FilterableRequestSpecification req,
                           FilterableResponseSpecification res, FilterContext ctx) {
        if (!req.getHeaders().hasHeaderWithName("X-Correlation-Id")) {
            req.header("X-Correlation-Id", "ra-" + UUID.randomUUID());
        }
        return ctx.next(req, res);
    }
}
```

### Exercise 5. A data-driven test from a CSV

```java
@DataProvider(name = "users")
public Object[][] users() throws IOException {
    Path csv = Path.of("src/test/resources/testdata/users.csv");
    List<String> lines = Files.readAllLines(csv);
    return lines.stream().skip(1)          // skip the header row
            .map(l -> l.split(","))
            .map(c -> new Object[] {c[0].trim(), c[1].trim()})
            .toArray(Object[][]::new);
}

@Test(dataProvider = "users")
public void userName(String id, String name) {
    given().baseUri(api.baseUrl()).get("/users/{id}", id)
        .then().body("name", equalTo(name));
}
```

### Exercise 6. A thread-safe, lazy Singleton

```java
public final class Settings {
    private Settings() { }
    private static final class Holder {
        private static final Settings INSTANCE = new Settings();
    }
    public static Settings getInstance() { return Holder.INSTANCE; }
}
```

Why it works: the JVM initialises `Holder` once, on first use, with class-loading guarantees.

### Exercise 7. A builder with defaults

```java
public final class PaymentRequestBuilder {
    private String merchantId = "M-1";
    private long amountMinor = 1500;
    private String currency = "INR";
    private String cardNumber = TestCards.VISA;

    public static PaymentRequestBuilder aPayment() { return new PaymentRequestBuilder(); }
    public PaymentRequestBuilder amount(long minor) { this.amountMinor = minor; return this; }
    public PaymentRequestBuilder currency(String c) { this.currency = c; return this; }
    public CreatePaymentRequest build() {
        return new CreatePaymentRequest(merchantId, amountMinor, currency, cardNumber);
    }
}
```

### Exercise 8. Poll an async job without sleeping

```java
String location = given().post("/reports")
        .then().statusCode(202).extract().header("Location");
await().atMost(Duration.ofSeconds(10)).pollInterval(Duration.ofMillis(200))
       .until(() -> given().get(location).jsonPath().getString("status"), "DONE"::equals);
```

### Exercise 9. Luhn check (often asked in payments interviews)

```java
static boolean passesLuhn(String digits) {
    int sum = 0;
    boolean doubleIt = false;
    for (int i = digits.length() - 1; i >= 0; i--) {
        int d = digits.charAt(i) - '0';
        if (doubleIt) { d *= 2; if (d > 9) { d -= 9; } }
        sum += d;
        doubleIt = !doubleIt;
    }
    return sum % 10 == 0;
}
```

Test it with a known-valid test card, the same number with the last digit changed, and two digits swapped.

### Exercise 10. Mask a card number

```java
static String mask(String pan) {
    return pan.substring(0, 6)
            + "*".repeat(pan.length() - 10)
            + pan.substring(pan.length() - 4);
}
```

Then assert in an API test: `.body("maskedPan", matchesPattern("\\d{6}\\*+\\d{4}"))` and `.body("$", not(hasKey("cardNumber")))`.

### Bonus: classic Java warm-ups

- Reverse a string without `StringBuilder.reverse()`: loop from the end and append.
- Count character frequency: `s.chars().boxed().collect(groupingBy(c -> (char) c.intValue(), counting()))`.
- Find duplicates in a list: add to a `HashSet` and collect the ones where `add` returns false.
- Check a palindrome: compare `i` and `length - 1 - i` up to the middle.
- Second largest number: one pass tracking largest and second largest.
