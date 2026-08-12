# Java Developer — Support & Maintenance Assignment

## Environment

- Java: 17
- Spring Boot: 3.x compatible
- Scope: Bug fixes only; no architectural redesign
- Approach: Minimal, surgical changes

The assignment itself does not require any Spring Framework API. The fixes therefore remain plain Java and are compatible with a Spring Boot 3 application.

---

## Task 1 — LoanAccountService.getOverdueLoans()

### Defect 1: `result` is initialized to `null`

The original code declares:

```java
List<LoanAccount> result = null;
```

and later calls:

```java
result.add(account);
```

If an overdue account is found, this causes a `NullPointerException`.

### Fix

Initialize it as:

```java
List<LoanAccount> result = new ArrayList<>();
```

### Defect 2: `dueDate` can be null

The assignment explicitly says that `dueDate` may be null for restructured accounts. Calling:

```java
account.getDueDate().before(new Date())
```

when `getDueDate()` returns null causes a `NullPointerException`.

### Fix

Check for null before comparing:

```java
account.getDueDate() != null
```

### Defect 3: Zero outstanding balance must not be overdue

An account is only returned when its outstanding balance is greater than zero.

The corrected condition is:

```java
account.getDueDate() != null
        && account.getDueDate().before(new Date())
        && account.getOutstandingBalance() > 0
```

This also naturally returns an empty list when there are no matching accounts.

---

## Task 2 — ConcurrentModificationException

### 1. Exact cause

`ConcurrentModificationException` occurs when a collection such as `ArrayList` is structurally modified while it is being iterated through an iterator, such as with an enhanced `for` loop.

Example:

```java
for (Transaction transaction : transactions) {
    if (someCondition(transaction)) {
        transactions.remove(transaction);
    }
}
```

The iterator detects that the list was structurally changed outside the iterator and fails fast.

### 2. Most likely pattern at line 142

The most likely pattern is removing or adding an element directly to the same `ArrayList` being traversed:

```java
for (Transaction transaction : transactions) {
    if (someCondition(transaction)) {
        transactions.remove(transaction);
    }
}
```

### 3. Minimal safe fix

Use the iterator's own `remove()` operation:

```java
Iterator<Transaction> iterator = transactions.iterator();
while (iterator.hasNext()) {
    Transaction transaction = iterator.next();
    if (someCondition(transaction)) {
        iterator.remove();
    }
}
```

If the actual code is a simple predicate-based removal, Java 8+ also provides:

```java
transactions.removeIf(this::someCondition);
```

The key is that the collection must not be structurally modified directly through the list while its iterator is active.

---

## Task 3 — Thread-safety in BankStatementBatchProcessor

### Defect

The original code uses:

```java
processedCount++;
```

This is not an atomic operation.

It effectively involves:

1. Read the current value.
2. Add one.
3. Write the new value.

With multiple worker threads, two threads can read the same old value and both write the same incremented value. One update is then lost.

For example:

- Thread A reads `10`
- Thread B reads `10`
- Thread A writes `11`
- Thread B writes `11`

Two records were processed, but the counter increased only once.

### Fix

Use `AtomicInteger`:

```java
private final AtomicInteger processedCount = new AtomicInteger(0);
```

and:

```java
processedCount.incrementAndGet();
```

The getter becomes:

```java
return processedCount.get();
```

This changes only the counter mechanism and does not change the executor, pool size, or `processRecord()`.

---

## Task 4 — Connection Leak in ReportDAO

### Defect

The original code opens:

- `Connection`
- `PreparedStatement`
- `ResultSet`

but does not close any of them.

Under sustained traffic, database connections remain checked out from the pool until the pool is exhausted.

### Fix

Use try-with-resources:

```java
try (Connection conn = dataSource.getConnection();
     PreparedStatement ps = conn.prepareStatement(...)) {

    try (ResultSet rs = ps.executeQuery()) {
        ...
    }
}
```

This guarantees resource cleanup even if `executeQuery()` or `mapRow()` throws an exception.

### Closure order

The logical close order is:

1. `ResultSet`
2. `PreparedStatement`
3. `Connection`

try-with-resources closes resources in reverse order of declaration, which gives exactly this order for the nested structure.

Query logic and `mapRow()` are unchanged.

---

## Task 5 — Exception Handling in DocumentValidator

### Issue 1: `e.printStackTrace()`

The original code uses:

```java
e.printStackTrace();
```

This writes directly to standard error and is not appropriate for application logging.

### Fix

Use the existing application's SLF4J logging mechanism:

```java
log.warn("Document validation failed: {}", e.getMessage());
```

for expected validation failures, and:

```java
log.error("Unexpected error while validating document", e);
```

for unexpected runtime failures.

---

### Issue 2: `return null`

The original catch block returns:

```java
return null;
```

This hides the failure and forces callers to deal with a null result. It can also create a second failure such as:

```java
r.isValid();
```

### Fix

Expected validation failures are represented by `IllegalArgumentException` and propagated to the batch caller. Unexpected runtime failures are also logged and rethrown.

This preserves the failure instead of converting it into an unexplained null.

---

### Issue 3: `r.isValid()` can throw NullPointerException

The original code assumes:

```java
ValidationResult r = validate(doc);
if (r.isValid()) {
    saveResult(r);
}
```

But the original `validate()` can return null after an exception.

### Fix

`validate()` no longer returns null on an exception. It either returns a `ValidationResult` or throws an exception.

Therefore, the normal path can safely call:

```java
if (r.isValid()) {
    saveResult(r);
}
```

---

### Issue 4: Exception is silently swallowed in `validateBatch()`

The original code has:

```java
catch (Exception e) {
    // silent
}
```

This makes production failures impossible to diagnose.

### Fix

Expected validation failures are logged at warning level, while unexpected runtime errors are logged at error level with the stack trace:

```java
catch (IllegalArgumentException e) {
    log.warn("Skipping invalid document: {}", e.getMessage());
} catch (RuntimeException e) {
    log.error("Unexpected error while processing document", e);
}
```

---

## Final Fix Summary

| Task | Root Cause | Fix |
|---|---|---|
| T1 | Null result list | Initialize `ArrayList` |
| T1 | Nullable `dueDate` | Null-check before `before()` |
| T1 | Zero balance included incorrectly | Require balance `> 0` |
| T2 | Structural modification during iteration | Use `Iterator.remove()` / `removeIf()` |
| T3 | Non-atomic `++` | Use `AtomicInteger` |
| T4 | JDBC resources never closed | Use try-with-resources |
| T5 | `printStackTrace()` | Use SLF4J |
| T5 | `return null` | Propagate validation failure |
| T5 | Possible NPE from null result | Ensure validate doesn't return null on failure |
| T5 | Silent catch | Log expected and unexpected failures separately |

## Important Submission Note

The assignment explicitly says to keep changes minimal and not add new classes, endpoints, business logic, or structural refactoring. The solution follows that principle.

`Task1.java` through `Task5.java` are task-focused corrected snippets. The domain classes (`LoanAccount`, `StatementRecord`, `ReportEntry`, `Document`, and `ValidationResult`) are assumed to already exist in the assessment project, exactly as described in the assignment.
