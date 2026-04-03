# Testing Strategy for Integration Tests

## Two approaches — pick ONE, not both

This project contains two integration test classes that both spin up a real PostgreSQL container and cover the same use-cases. They represent **two different philosophies** for where to draw the integration-test boundary, and it makes no sense to run both in production CI — pick the one that matches your strategy, and delete or archive the other.

---

## Approach A — Integration test at the Resource (HTTP) layer

**File:** `src/test/java/org/example/resource/StudentResourceIT.java`

```
HTTP request → [StudentResource] → StudentService → StudentRepository → PostgreSQL
       ↑
  tested here
  (RestAssured)
```

The test fires real HTTP calls through the full application stack and asserts on JSON responses and HTTP status codes.

**What you get:**
- Confidence that the whole vertical slice works end-to-end, including HTTP routing, JSON serialisation, status codes, and Bean Validation responses.
- One test catches a bug anywhere in the stack.

**What you give up:**
- When a test fails it can be hard to pinpoint which layer broke.
- Tests are slower to write because setup requires knowing the REST contract.
- You can only call what the REST API exposes — internal service behaviour that has no HTTP surface is invisible.

**What tests live at the other layers when you choose this approach?**

| Layer | Test type |
|---|---|
| `StudentResource` | ✅ **Integration test** (`StudentResourceIT`) |
| `StudentService` | ✅ **Unit test** (`StudentServiceTest`) — mock the repository |
| `StudentRepository` | *(covered implicitly by the IT)* |

---

## Approach B — Integration test at the Service layer

**File:** `src/test/java/org/example/service/StudentServiceIT.java`

```
HTTP request → StudentResource → [StudentService] → StudentRepository → PostgreSQL
                                        ↑
                                  tested here
                                  (direct method call)
```

The test injects `StudentService` as a real CDI bean and calls its methods directly. No HTTP involved.

**What you get:**
- Tests are focused purely on business logic and database interaction — no HTTP noise.
- Easier to test edge cases and internal behaviour that is never exposed via HTTP.
- Faster to write new test scenarios (no REST boilerplate).

**What you give up:**
- HTTP routing, JSON serialisation, and Bean Validation error responses are **not** covered here — you need something else for those.

**What tests live at the other layers when you choose this approach?**

| Layer | Test type |
|---|---|
| `StudentResource` | ✅ **Unit test** — mock `StudentService`, assert HTTP responses |
| `StudentService` | ✅ **Integration test** (`StudentServiceIT`) |
| `StudentRepository` | *(covered implicitly by the IT)* |

> The Resource unit test uses `@QuarkusTest` + `@InjectMock` (or `@TestHTTPEndpoint` + Mockito) to stub `StudentService` and verify only that the resource translates inputs/outputs correctly — no DB needed.

---

## Why having both at the same time is wasteful

`StudentResourceIT` and `StudentServiceIT` both:

- Pull up a Docker PostgreSQL container (slow).
- Truncate and re-seed the same `students` table.
- Verify the same business rules (create, read, update, delete).

Running both doubles your CI time for **zero extra coverage**. Every assertion in `StudentServiceIT` is already exercised — indirectly — by `StudentResourceIT`, and vice versa.

---

## Recommendation

```
Unit test  (fast, no DB)      ──►  StudentServiceTest      ✅ keep always
Unit test  (fast, no DB)      ──►  StudentResourceTest     add when choosing Approach B
Integration test  (real DB)   ──►  StudentServiceIT        choose Approach B  ┐
                               OR                                              │ pick ONE
Integration test  (real DB)   ──►  StudentResourceIT       choose Approach A  ┘
```

- Choose **Approach A (ResourceIT)** if the REST contract is the most important thing to protect and you want a single end-to-end safety net.
- Choose **Approach B (ServiceIT)** if business logic is complex and you want fine-grained control over what you test, plus a separate lightweight unit test for the HTTP layer.

