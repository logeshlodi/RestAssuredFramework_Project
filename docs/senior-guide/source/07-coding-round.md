# Part 7. The coding round

SDET coding rounds are usually easier than developer rounds but strict on clean code. Expect one or two of: a Java problem (strings, collections, streams), a JSON or API task, and a "write a test for this endpoint" exercise. Think out loud, write a test for your own solution, and mention edge cases before they ask.

**The approach for every problem**

1. Repeat the problem and ask about edge cases (empty, null, duplicates, case, very large input).
2. Say the simple solution and its cost, then improve if needed.
3. Write clean code with good names.
4. Walk through one example by hand.
5. Say how you would test it.

## Twelve Java problems with solutions

### 1. Reverse each word but keep word order

```java
static String reverseWords(String s) {
    return Arrays.stream(s.trim().split("\\s+"))
        .map(w -> new StringBuilder(w).reverse().toString())
        .collect(Collectors.joining(" "));
}
// "rest assured" -> "tser derussa"
```

### 2. First non-repeating character

```java
static Optional<Character> firstUnique(String s) {
    Map<Character, Long> counts = s.chars().mapToObj(c -> (char) c)
        .collect(Collectors.groupingBy(Function.identity(),
            LinkedHashMap::new, Collectors.counting()));
    return counts.entrySet().stream()
        .filter(e -> e.getValue() == 1).map(Map.Entry::getKey).findFirst();
}
```

`LinkedHashMap` keeps insertion order, so the first unique is found in one pass over the map.

### 3. Are two strings anagrams?

```java
static boolean isAnagram(String a, String b) {
    char[] x = a.replace(" ", "").toLowerCase(Locale.ROOT).toCharArray();
    char[] y = b.replace(" ", "").toLowerCase(Locale.ROOT).toCharArray();
    Arrays.sort(x);
    Arrays.sort(y);
    return Arrays.equals(x, y);
}
```

### 4. Find duplicates in a list

```java
static Set<Integer> duplicates(List<Integer> list) {
    Set<Integer> seen = new HashSet<>();
    return list.stream().filter(n -> !seen.add(n))
        .collect(Collectors.toCollection(LinkedHashSet::new));
}
```

### 5. Second highest number

```java
static OptionalInt secondHighest(int[] nums) {
    return Arrays.stream(nums).distinct().boxed()
        .sorted(Comparator.reverseOrder()).skip(1)
        .mapToInt(Integer::intValue).findFirst();
}
```

Mention: with duplicates of the highest, `distinct` matters; for huge arrays a single pass with two variables is O(n).

### 6. Balanced brackets

```java
static boolean balanced(String s) {
    Deque<Character> stack = new ArrayDeque<>();
    Map<Character, Character> pairs = Map.of(')', '(', ']', '[', '}', '{');
    for (char c : s.toCharArray()) {
        if (pairs.containsValue(c)) {
            stack.push(c);
        } else if (pairs.containsKey(c)) {
            if (stack.isEmpty() || stack.pop() != pairs.get(c)) {
                return false;
            }
        }
    }
    return stack.isEmpty();
}
```

### 7. Sort a map by value, highest first

```java
static List<String> topByValue(Map<String, Integer> scores, int n) {
    return scores.entrySet().stream()
        .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
        .limit(n).map(Map.Entry::getKey).toList();
}
```

### 8. Group users by city and count them (streams)

```java
record User(String name, String city, int age) { }

static Map<String, Long> countByCity(List<User> users) {
    return users.stream().collect(Collectors.groupingBy(
        User::city, TreeMap::new, Collectors.counting()));
}

static Map<Boolean, List<String>> adultsAndMinors(List<User> users) {
    return users.stream().collect(Collectors.partitioningBy(
        u -> u.age() >= 18,
        Collectors.mapping(User::name, Collectors.toList())));
}
```

### 9. Find the missing number from 1 to n

```java
static int missing(int[] nums, int n) {
    int expected = n * (n + 1) / 2;
    return expected - Arrays.stream(nums).sum();
}
```

Mention overflow for very large n (use `long`).

### 10. Character frequency, case-insensitive, letters only

```java
static Map<Character, Long> frequency(String s) {
    return s.toLowerCase(Locale.ROOT).chars().filter(Character::isLetter)
        .mapToObj(c -> (char) c)
        .collect(Collectors.groupingBy(Function.identity(), TreeMap::new,
            Collectors.counting()));
}
```

### 11. Compare two JSON responses, ignoring order of fields

```java
static boolean sameJson(String a, String b) throws JsonProcessingException {
    ObjectMapper mapper = new ObjectMapper();
    return mapper.readTree(a).equals(mapper.readTree(b));
}
```

`JsonNode.equals` ignores field order in objects but not order in arrays. Say how you would ignore array order too (sort both arrays by a key first).

### 12. Extract all values of a key from nested JSON

```java
static List<String> valuesOf(JsonNode node, String key) {
    List<String> out = new ArrayList<>();
    if (node.isObject()) {
        node.fields().forEachRemaining(e -> {
            if (e.getKey().equals(key)) {
                out.add(e.getValue().asText());
            }
            out.addAll(valuesOf(e.getValue(), key));
        });
    } else if (node.isArray()) {
        node.forEach(child -> out.addAll(valuesOf(child, key)));
    }
    return out;
}
```

With Rest Assured you would often write the GPath instead: `response.path("**.findAll { it.id }.id")` or `jsonPath().getList("data.id")`.

## The 20-minute live API test

They give you an endpoint and say "write tests for it". What they score: structure, assertions, data, negative thinking and communication.

**Minute 0 to 3: ask questions.** What does it do, what auth, what are the rules, what does an error look like?

**Minute 3 to 5: list test ideas out loud.** Happy path, required fields, boundaries, wrong types, auth missing, not found, duplicates, response time.

**Minute 5 to 17: write three to five tests well,** not twenty badly:

```java
public class FriendsApiTest {

    private RequestSpecification spec;

    @BeforeClass
    public void setUp() {
        spec = new RequestSpecBuilder()
            .setBaseUri(System.getProperty("baseUrl", "http://localhost:8080"))
            .setContentType(ContentType.JSON)
            .build();
    }

    @Test
    public void createsFriendAndReturnsIt() {
        Map<String, String> body = Map.of(
            "firstName", "Asha", "lastName", "Rao", "profession", "tester");

        String id = given().spec(spec).body(body)
            .when().post("/friends")
            .then().statusCode(201)
            .body("firstName", equalTo("Asha"))
            .body("id", not(emptyOrNullString()))
            .extract().path("id");

        given().spec(spec).get("/friends/{id}", id)
            .then().statusCode(200).body("lastName", equalTo("Rao"));
    }

    @Test
    public void rejectsMissingFirstName() {
        given().spec(spec).body(Map.of("lastName", "Rao"))
            .post("/friends")
            .then().statusCode(400);
    }

    @Test
    public void returns404ForUnknownFriend() {
        given().spec(spec).get("/friends/{id}", "does-not-exist")
            .then().statusCode(404);
    }
}
```

**Minute 17 to 20: say what you would add** with more time: a schema check, data providers for boundaries, a builder for the body, cleanup, moving the spec into a base class, and running it in CI.

**Common mistakes to avoid:** only testing status codes; hard-coding ids that only exist on your machine; no negative tests; one giant test with ten assertions on different behaviours; silence while typing.
