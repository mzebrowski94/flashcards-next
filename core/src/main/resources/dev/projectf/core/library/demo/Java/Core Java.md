# Core Java

1. **What is the difference between `==` and `equals()` in Java?**

`==` compares two references: it is `true` only when both point to the very same object in memory. For primitives such as `int` or `double` it compares the values themselves.

`equals()` compares the logical content of two objects, as the class defines it. `Object.equals()` falls back to `==`, so a class that wants value equality must override it.

- `String`, `Integer` and the other wrappers override `equals()` to compare their values.
- Two `new String("abc")` objects are `equals()` but not `==`.
- Whenever you override `equals()`, override `hashCode()` too, or hash-based collections such as `HashMap` and `HashSet` stop finding your objects.

```java
String a = new String("abc");
String b = new String("abc");
a == b;      // false: two objects
a.equals(b); // true: same characters
```

2. **What is the contract between `equals()` and `hashCode()`?**

When two objects are equal according to `equals()`, they must return the same `hashCode()`. The reverse does not hold: two different objects may share a hash code, which is a collision.

Hash-based collections depend on this contract. `HashMap` first uses `hashCode()` to pick a bucket and only then calls `equals()` inside that bucket. If equal objects had different hash codes, they would land in different buckets and the map would never find the second one.

- Use the same fields in both methods.
- Do not use mutable fields: an object whose hash code changes while it is in a `HashSet` gets lost in the set.
- A `record` generates both methods from its components, so it keeps the contract for free.

```java
record Point(int x, int y) {}

new Point(1, 2).equals(new Point(1, 2));                  // true
new Point(1, 2).hashCode() == new Point(1, 2).hashCode(); // true
```

3. **How do checked and unchecked exceptions differ?**

A checked exception extends `Exception` but not `RuntimeException`. The compiler forces the caller to handle it: either catch it or declare it with `throws`. It models a failure the caller can reasonably expect and recover from, such as `IOException` when a file is missing.

An unchecked exception extends `RuntimeException` (or is an `Error`). The compiler does not force anyone to handle it. It usually signals a programming mistake, such as `NullPointerException`, `IllegalArgumentException` or `IndexOutOfBoundsException`.

- Use checked exceptions for conditions outside the program's control that the caller can act on.
- Use unchecked exceptions for broken preconditions and bugs.
- Lambdas and streams do not let checked exceptions through, which is one reason many modern APIs prefer unchecked ones, for example `UncheckedIOException`.

4. **What does the `final` keyword mean on a variable, a method and a class?**

`final` means "cannot be changed after this point", and its exact effect depends on where it stands:

- On a **variable**: it can be assigned only once. For a reference, the reference is fixed, but the object it points to can still change: a `final List` can still get new elements.
- On a **method**: subclasses cannot override it.
- On a **class**: no class can extend it. `String` and `Integer` are final, which is part of what keeps them immutable.

A local variable that is never reassigned is "effectively final", and only such variables can be used inside a lambda or an anonymous class.

```java
final List<String> names = new ArrayList<>();
names.add("Ada");          // allowed: the list changes
names = new ArrayList<>(); // compile error: the reference is final
```

5. **What does the Java Stream API give you over a plain loop?**

A stream describes a pipeline of operations over a sequence of elements: a source, zero or more intermediate operations and one terminal operation. It says *what* to compute rather than *how* to iterate.

- **Intermediate operations** such as `filter`, `map` and `sorted` are lazy: nothing runs until a terminal operation asks for a result.
- **Terminal operations** such as `toList`, `count`, `reduce` and `forEach` run the pipeline and close the stream. A stream can be used only once.
- Laziness lets a pipeline stop early: `findFirst` or `limit` process only as many elements as they need.
- `parallelStream()` can split the work across threads, but it pays off only for large, CPU-heavy workloads without shared mutable state.

```java
List<String> shortNames = people.stream()
    .filter(person -> person.age() >= 18)
    .map(Person::name)
    .filter(name -> name.length() <= 5)
    .sorted()
    .toList();
```

A plain loop is still the better choice when the logic needs early `return`, checked exceptions, or several pieces of mutable state.
