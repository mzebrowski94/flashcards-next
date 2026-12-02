package dev.projectf.core.model;

import dev.projectf.core.library.Card;
import java.util.List;
import org.jspecify.annotations.Nullable;

final class DemoReplies {

  private static final String CORE_JAVA = "Core Java";
  private static final String CLEAN_CODE = "Clean Code";

  private static final List<CannedReplies> REPLIES =
      List.of(
          new CannedReplies(
              CORE_JAVA,
              "What is the difference between `==` and `equals()` in Java?",
              """
              - `==` compares references: the very same object (values for primitives).
              - `equals()` compares logical content, as the class defines it.
              - `Object.equals()` falls back to `==`; override it for value equality.
              - Override `hashCode()` together with `equals()`.\
              """,
              """
              **`==` asks "same box?", `equals()` asks "same contents?"**\
              """,
              """
              `==` porównuje dwie referencje: daje `true` tylko wtedy, gdy obie wskazują \
              dokładnie ten sam obiekt w pamięci. Dla typów prostych, takich jak `int` czy \
              `double`, porównuje same wartości.

              `equals()` porównuje logiczną zawartość dwóch obiektów, tak jak definiuje ją \
              klasa. `Object.equals()` sprowadza się do `==`, więc klasa, która chce równości \
              wartości, musi go nadpisać.

              - `String`, `Integer` i pozostałe typy opakowujące nadpisują `equals()`, by \
              porównywać wartości.
              - Dwa obiekty `new String("abc")` są równe według `equals()`, ale nie według `==`.
              - Gdy nadpisujesz `equals()`, nadpisz też `hashCode()`, inaczej kolekcje oparte \
              na haszach, takie jak `HashMap` i `HashSet`, przestaną znajdować twoje obiekty.

              ```java
              String a = new String("abc");
              String b = new String("abc");
              a == b;      // false: dwa obiekty
              a.equals(b); // true: te same znaki
              ```\
              """),
          new CannedReplies(
              CORE_JAVA,
              "What is the contract between `equals()` and `hashCode()`?",
              """
              - Equal objects must have equal hash codes; not the other way round.
              - `HashMap` picks a bucket by `hashCode()`, then searches it with `equals()`.
              - Use the same, immutable fields in both methods.
              - A `record` keeps the contract for free.\
              """,
              """
              **Equal twins share one locker**: `equals()` twins must get the same \
              `hashCode()` locker, though strangers may share a locker too.\
              """,
              """
              Gdy dwa obiekty są równe według `equals()`, muszą zwracać ten sam \
              `hashCode()`. Odwrotnie to nie działa: dwa różne obiekty mogą mieć ten sam kod \
              haszujący, co nazywamy kolizją.

              Kolekcje oparte na haszach zależą od tego kontraktu. `HashMap` najpierw używa \
              `hashCode()`, by wybrać kubełek, a dopiero potem wywołuje `equals()` wewnątrz \
              tego kubełka. Gdyby równe obiekty miały różne kody haszujące, trafiłyby do \
              różnych kubełków i mapa nigdy nie znalazłaby drugiego z nich.

              - Używaj tych samych pól w obu metodach.
              - Nie używaj pól zmiennych: obiekt, którego kod haszujący zmieni się, gdy leży \
              w `HashSet`, gubi się w zbiorze.
              - `record` generuje obie metody ze swoich komponentów, więc dotrzymuje kontraktu \
              za darmo.

              ```java
              record Point(int x, int y) {}

              new Point(1, 2).equals(new Point(1, 2));                  // true
              new Point(1, 2).hashCode() == new Point(1, 2).hashCode(); // true
              ```\
              """),
          new CannedReplies(
              CORE_JAVA,
              "How do checked and unchecked exceptions differ?",
              """
              - Checked: extends `Exception`, not `RuntimeException`; must be caught or \
              declared. For expected, recoverable failures such as `IOException`.
              - Unchecked: `RuntimeException` or `Error`; not enforced. For bugs and broken \
              preconditions.
              - Lambdas and streams do not pass checked exceptions through.\
              """,
              """
              **Checked = the compiler checks you; unchecked = you checked nothing.**\
              """,
              """
              Wyjątek kontrolowany (checked) rozszerza `Exception`, ale nie \
              `RuntimeException`. Kompilator zmusza wywołującego, by go obsłużył: złapał go \
              albo zadeklarował przez `throws`. Opisuje błąd, którego wywołujący może się \
              spodziewać i z którego może się podnieść, na przykład `IOException`, gdy brakuje \
              pliku.

              Wyjątek niekontrolowany (unchecked) rozszerza `RuntimeException` (albo jest \
              `Error`). Kompilator nikogo nie zmusza do jego obsługi. Zwykle sygnalizuje błąd \
              programisty, na przykład `NullPointerException`, `IllegalArgumentException` czy \
              `IndexOutOfBoundsException`.

              - Wyjątków kontrolowanych używaj dla sytuacji poza kontrolą programu, na które \
              wywołujący może zareagować.
              - Wyjątków niekontrolowanych używaj dla złamanych warunków wstępnych i błędów.
              - Lambdy i strumienie nie przepuszczają wyjątków kontrolowanych, co jest jednym \
              z powodów, dla których wiele nowoczesnych API woli niekontrolowane, na przykład \
              `UncheckedIOException`.\
              """),
          new CannedReplies(
              CORE_JAVA,
              "What does the `final` keyword mean on a variable, a method and a class?",
              """
              - Variable: assigned once; the object it points to can still change.
              - Method: cannot be overridden.
              - Class: cannot be extended (`String`, `Integer`).
              - Lambdas may use only effectively final locals.\
              """,
              """
              **V-M-C, "Very Much Closed"**: the Variable is not reassigned, the Method is \
              not overridden, the Class is not extended.\
              """,
              """
              `final` znaczy „od tego miejsca nie można zmienić”, a dokładny skutek zależy od \
              tego, gdzie stoi:

              - Przy **zmiennej**: można ją przypisać tylko raz. Dla referencji ustalona jest \
              referencja, ale obiekt, na który wskazuje, nadal może się zmieniać: do \
              `final List` wciąż można dodawać elementy.
              - Przy **metodzie**: podklasy nie mogą jej nadpisać.
              - Przy **klasie**: żadna klasa nie może jej rozszerzyć. `String` i `Integer` są \
              finalne, co jest częścią tego, co czyni je niezmiennymi.

              Zmienna lokalna, której nigdy się nie przypisuje ponownie, jest „efektywnie \
              finalna” i tylko takich zmiennych można używać w lambdzie lub klasie anonimowej.

              ```java
              final List<String> names = new ArrayList<>();
              names.add("Ada");          // wolno: zmienia się lista
              names = new ArrayList<>(); // błąd kompilacji: referencja jest finalna
              ```\
              """),
          new CannedReplies(
              CORE_JAVA,
              "What does the Java Stream API give you over a plain loop?",
              """
              - A pipeline that says *what* to compute: source, intermediate operations, one \
              terminal operation.
              - Intermediate operations are lazy; the terminal one runs the pipeline once.
              - Laziness lets `findFirst` and `limit` stop early.
              - `parallelStream()` pays off only for large, CPU-heavy work.
              - Prefer a loop for early `return`, checked exceptions or mutable state.\
              """,
              """
              **"Filter, map, then collect: nothing moves till the end is met."**\
              """,
              """
              Strumień opisuje potok operacji na ciągu elementów: źródło, zero lub więcej \
              operacji pośrednich i jedną operację końcową. Mówi, *co* obliczyć, a nie *jak* \
              iterować.

              - **Operacje pośrednie**, takie jak `filter`, `map` i `sorted`, są leniwe: nic \
              się nie dzieje, dopóki operacja końcowa nie zażąda wyniku.
              - **Operacje końcowe**, takie jak `toList`, `count`, `reduce` i `forEach`, \
              uruchamiają potok i zamykają strumień. Strumienia można użyć tylko raz.
              - Lenistwo pozwala potokowi skończyć wcześniej: `findFirst` czy `limit` \
              przetwarzają tylko tyle elementów, ile potrzebują.
              - `parallelStream()` może rozdzielić pracę na wątki, ale opłaca się tylko przy \
              dużych, obciążających procesor zadaniach bez współdzielonego zmiennego stanu.

              ```java
              List<String> shortNames = people.stream()
                  .filter(person -> person.age() >= 18)
                  .map(Person::name)
                  .filter(name -> name.length() <= 5)
                  .sorted()
                  .toList();
              ```

              Zwykła pętla jest nadal lepsza, gdy logika potrzebuje wczesnego `return`, \
              wyjątków kontrolowanych albo kilku elementów zmiennego stanu.\
              """),
          new CannedReplies(
              CLEAN_CODE,
              "What makes a good name for a variable, a method or a class?",
              """
              - Says why it exists, what it does and how it is used.
              - Nouns for variables and classes, verbs for methods.
              - Domain words over technical ones; no `Manager`, `Helper`, `Util`.
              - Length follows scope; no type encoded in the name.\
              """,
              """
              **"Name it so the comment becomes redundant."**\
              """,
              """
              Dobra nazwa mówi czytelnikowi, po co dana rzecz istnieje, co robi i jak się jej \
              używa, więc czytelnik nie potrzebuje komentarza ani zaglądania do implementacji.

              - Zmienne i klasy nazywaj rzeczownikami (`invoice`, `PaymentGateway`), a metody \
              czasownikami (`sendInvoice`, `isOverdue`).
              - Używaj słów dziedziny, nie technologii: `overdueInvoices` mówi więcej niż \
              `filteredList`.
              - Unikaj mglistych przyrostków, takich jak `Manager`, `Helper` czy `Util`; \
              zwykle ukrywają klasę, która robi za dużo.
              - Dopasuj długość do zasięgu: `i` wystarczy w trzylinijkowej pętli, pole \
              potrzebuje pełnej nazwy.
              - Nie koduj typu w nazwie (`strName`, `listOfUsers`): kompilator już go zna.

              ```java
              // przed
              int d; // czas, który upłynął, w dniach
              // po
              int daysSinceLastLogin;
              ```\
              """),
          new CannedReplies(
              CLEAN_CODE,
              "Why should a function do one thing, and how do you tell that it does?",
              """
              - One thing is easy to name, test and reuse.
              - Test: describe it in one sentence without "and" or "or".
              - Keep its steps at one level of abstraction; extract the rest.
              - A boolean flag parameter means two functions.\
              """,
              """
              **"No *and*, no *or*: one function, one chore."**\
              """,
              """
              Funkcję, która robi jedną rzecz, łatwo nazwać, łatwo przetestować i łatwo użyć \
              ponownie. Funkcja, która robi kilka rzeczy, ukrywa swój cel i zmusza każdego \
              wywołującego do przyjęcia wszystkich jej skutków.

              Praktyczny test: spróbuj opisać funkcję jednym zdaniem bez „i” oraz „lub”. Gdy \
              się nie da, robi więcej niż jedną rzecz. Innym znakiem jest funkcja, której \
              ciało działa na kilku poziomach abstrakcji naraz, na przykład parsuje nagłówek \
              HTTP tuż obok reguły biznesowej.

              - Wydziel każdy krok do osobnej, dobrze nazwanej funkcji.
              - Trzymaj kroki jednej funkcji na tym samym poziomie abstrakcji.
              - Unikaj parametrów-flag typu boolean, takich jak `render(true)`: flaga znaczy, \
              że funkcja robi dwie rzeczy, więc podziel ją na dwie funkcje.

              ```java
              void checkout(Cart cart) {
                Order order = createOrder(cart);
                charge(order);
                sendConfirmation(order);
              }
              ```\
              """),
          new CannedReplies(
              CLEAN_CODE,
              "When is a code comment a good idea, and when is it a smell?",
              """
              - Good: *why* a decision was made, a warning, a link to a spec, a public API \
              contract.
              - Smell: repeats the code, or explains code that better names would explain.
              - Comments are not tested, so they drift and lie.
              - Delete commented-out code; keep `TODO`s rare.\
              """,
              """
              **"Code says *what*, comments say *why*."**\
              """,
              """
              Komentarz jest dobrym pomysłem, gdy mówi to, czego kod powiedzieć nie może: \
              *dlaczego* podjęto decyzję, ostrzega przed skutkiem, odsyła do specyfikacji albo \
              opisuje kontrakt publicznego API.

              Komentarz jest zapaszkiem, gdy powtarza to, co mówi już kod, albo tłumaczy kod, \
              który mógłby wyjaśnić się sam lepszymi nazwami. Komentarzy nikt nie kompiluje \
              ani nie testuje, więc rozjeżdżają się z kodem i zaczynają kłamać.

              - Wybierz dobrze nazwaną funkcję lub zmienną zamiast komentarza objaśniającego \
              blok.
              - Usuwaj zakomentowany kod: przechowuje go system kontroli wersji.
              - Niech komentarze `TODO` będą rzadkie i krótkotrwałe.

              ```java
              // źle: mówi to, co kod
              i++; // zwiększ i

              // dobrze: mówi dlaczego
              // Dostawca płatności odrzuca kwoty z więcej niż dwoma miejscami po przecinku.
              amount = amount.setScale(2, RoundingMode.HALF_EVEN);
              ```\
              """),
          new CannedReplies(
              CLEAN_CODE,
              "What does the DRY principle say, and when can it go wrong?",
              """
              - Every piece of *knowledge* has one authoritative place.
              - Code that looks alike but changes for different reasons is not duplication.
              - Wait for the third repetition ("rule of three").
              - A wrong abstraction costs more than duplication.\
              """,
              """
              **DRY = "Don't Repeat Yourself", not "Don't Repeat Your Characters".**\
              """,
              """
              DRY, „Don't Repeat Yourself” („nie powtarzaj się”), mówi, że każda porcja \
              wiedzy powinna mieć w systemie jedno, rozstrzygające miejsce. Gdy reguła \
              biznesowa żyje w dwóch miejscach, zmiana musi znaleźć oba, a prędzej czy później \
              o jednym się zapomina.

              DRY dotyczy *wiedzy*, a nie tekstu, który przypadkiem wygląda podobnie. Dwa \
              fragmenty kodu, które dziś wyglądają tak samo, ale zmieniają się z różnych \
              powodów, nie są duplikacją. Scalenie ich wiąże dwa niezwiązane pojęcia i każda \
              późniejsza zmiana jednego musi obchodzić drugie.

              - Poczekaj na trzecie powtórzenie, zanim wydzielisz abstrakcję („reguła trzech”).
              - Zapytaj, czy obie kopie zawsze zmieniałyby się razem. Jeśli nie, trzymaj je \
              osobno.
              - Zła abstrakcja kosztuje więcej niż duplikacja: taniej jest ją z powrotem \
              rozwinąć, niż dokładać jej kolejne parametry.\
              """),
          new CannedReplies(
              CLEAN_CODE,
              "What makes a unit test clean?",
              """
              - Readable, fast, independent, trustworthy.
              - One behaviour per test, named as a sentence.
              - Arrange, act, assert.
              - Assert on behaviour, not implementation; no logic in tests.\
              """,
              """
              **F.I.R.S.T.**: Fast, Independent, Repeatable, Self-validating, Timely.\
              """,
              """
              Czysty test jest czytelny, szybki, niezależny i wiarygodny: gdy nie przechodzi, \
              przyczyna jest oczywista, a gdy przechodzi, zachowanie naprawdę działa.

              - **Jedno zachowanie na test**, nazwane zdaniem o tym zachowaniu: \
              `rejectsAnExpiredCard`, a nie `testPayment2`.
              - **Arrange, act, assert**: przygotuj stan, wykonaj jedną akcję, sprawdź wynik, \
              z pustą linią między trzema częściami.
              - **Testuj zachowanie, nie implementację**: sprawdzaj to, co widzi wywołujący, \
              by refaktoryzacja nie psuła testu.
              - **Bez logiki w testach**: żadnych pętli ani warunków, które mogłyby ukryć \
              własny błąd.
              - **Niezależność**: bez współdzielonego zmiennego stanu i bez kolejności między \
              testami.

              ```java
              @Test
              void rejectsAnExpiredCard() {
                Card card = new Card("4111", YearMonth.of(2020, 1));

                PaymentResult result = gateway.charge(card, Money.of(10, "EUR"));

                assertThat(result.declineReason()).isEqualTo(DeclineReason.EXPIRED);
              }
              ```\
              """));

  private DemoReplies() {}

  static @Nullable CannedReplies of(Card card) {
    return REPLIES.stream()
        .filter(replies -> replies.deck().equals(card.deck()))
        .filter(replies -> replies.question().equals(card.question()))
        .findFirst()
        .orElse(null);
  }
}
