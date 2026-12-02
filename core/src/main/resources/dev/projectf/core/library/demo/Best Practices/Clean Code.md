# Clean Code

1. **What makes a good name for a variable, a method or a class?**

A good name tells the reader why the thing exists, what it does and how it is used, so the reader does not need a comment or a look at the implementation.

- Name variables and classes with nouns (`invoice`, `PaymentGateway`) and methods with verbs (`sendInvoice`, `isOverdue`).
- Use the words of the domain, not of the technology: `overdueInvoices` says more than `filteredList`.
- Avoid vague suffixes such as `Manager`, `Helper` or `Util`; they usually hide a class that does too many things.
- Make the length follow the scope: `i` is fine in a three-line loop, a field needs a full name.
- Do not encode the type in the name (`strName`, `listOfUsers`): the compiler already knows it.

```java
// before
int d; // elapsed time in days
// after
int daysSinceLastLogin;
```

2. **Why should a function do one thing, and how do you tell that it does?**

A function that does one thing is easy to name, easy to test and easy to reuse. A function that does several things hides its intent and forces every caller to accept all of its effects.

A practical test: try to describe the function in one sentence without "and" or "or". When you cannot, it does more than one thing. Another sign is a function whose body works at several levels of abstraction at once, for example parsing an HTTP header right next to a business rule.

- Extract each step into its own well-named function.
- Keep the steps of one function at the same level of abstraction.
- Avoid boolean flag parameters such as `render(true)`: a flag means the function does two things, so split it into two functions.

```java
void checkout(Cart cart) {
  Order order = createOrder(cart);
  charge(order);
  sendConfirmation(order);
}
```

3. **When is a code comment a good idea, and when is it a smell?**

A comment is a good idea when it says what the code cannot: *why* a decision was made, a warning about a consequence, a link to a specification, or the contract of a public API.

A comment is a smell when it repeats what the code already says, or when it explains code that could explain itself with better names. Comments are not compiled or tested, so they drift away from the code and start to lie.

- Prefer a well-named function or variable over a comment that explains a block.
- Delete commented-out code: version control keeps it.
- Keep `TODO` comments rare and short-lived.

```java
// bad: says what the code says
i++; // increment i

// good: says why
// The payment provider rejects amounts with more than two decimals.
amount = amount.setScale(2, RoundingMode.HALF_EVEN);
```

4. **What does the DRY principle say, and when can it go wrong?**

DRY, "Don't Repeat Yourself", says that every piece of knowledge should have one single, authoritative place in the system. When a business rule lives in two places, a change must find both, and sooner or later one of them is forgotten.

DRY is about *knowledge*, not about text that happens to look alike. Two pieces of code that look the same today but change for different reasons are not duplication. Merging them couples two unrelated concepts, and every later change to one of them has to work around the other.

- Wait for the third repetition before you extract an abstraction ("rule of three").
- Ask whether both copies would always change together. If not, keep them apart.
- A wrong abstraction costs more than duplication: it is cheaper to inline it again than to keep adding parameters to it.

5. **What makes a unit test clean?**

A clean test is readable, fast, independent and trustworthy: when it fails, the cause is obvious, and when it passes, the behaviour really works.

- **One behaviour per test**, named as a sentence about that behaviour: `rejectsAnExpiredCard`, not `testPayment2`.
- **Arrange, act, assert**: set up the state, run one action, check the result, with a blank line between the three parts.
- **Test behaviour, not implementation**: assert on what a caller can see, so a refactoring does not break the test.
- **No logic in tests**: no loops or conditions that could hide a bug of their own.
- **Independent**: no shared mutable state and no order between tests.

```java
@Test
void rejectsAnExpiredCard() {
  Card card = new Card("4111", YearMonth.of(2020, 1));

  PaymentResult result = gateway.charge(card, Money.of(10, "EUR"));

  assertThat(result.declineReason()).isEqualTo(DeclineReason.EXPIRED);
}
```
