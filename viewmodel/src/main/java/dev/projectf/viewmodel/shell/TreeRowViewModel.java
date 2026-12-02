package dev.projectf.viewmodel.shell;

import dev.projectf.core.library.Card;
import dev.projectf.core.library.Category;
import dev.projectf.core.library.Deck;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Stream;
import javafx.beans.binding.Bindings;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.beans.value.ObservableBooleanValue;
import javafx.beans.value.ObservableStringValue;
import org.jspecify.annotations.Nullable;

public final class TreeRowViewModel {

  private final String name;
  private final List<TreeRowViewModel> children;
  private final @Nullable Path deckPath;
  private final List<Card> cards;
  private final Runnable selectionChanged;
  private final ObservableStringValue countText;
  private final ReadOnlyBooleanWrapper checked = new ReadOnlyBooleanWrapper();
  private final ReadOnlyBooleanWrapper indeterminate = new ReadOnlyBooleanWrapper();

  private TreeRowViewModel(
      String name,
      List<TreeRowViewModel> children,
      @Nullable Path deckPath,
      List<Card> cards,
      ShellViewModel shell,
      Runnable selectionChanged) {
    this.name = name;
    this.children = List.copyOf(children);
    this.deckPath = deckPath;
    this.cards = List.copyOf(cards);
    this.selectionChanged = selectionChanged;
    int count = this.cards.size();
    countText =
        Bindings.createStringBinding(
            () -> shell.count("count.card", count), shell.languageProperty());
  }

  static TreeRowViewModel forCategory(
      Category category, Path library, ShellViewModel shell, Runnable selectionChanged) {
    List<TreeRowViewModel> children =
        Stream.concat(
                category.categories().stream()
                    .map(child -> forCategory(child, library, shell, selectionChanged)),
                category.decks().stream()
                    .map(deck -> forDeck(deck, library, shell, selectionChanged)))
            .toList();
    List<Card> cards = children.stream().flatMap(child -> child.cards.stream()).toList();
    return new TreeRowViewModel(category.name(), children, null, cards, shell, selectionChanged);
  }

  static TreeRowViewModel forDeck(
      Deck deck, Path library, ShellViewModel shell, Runnable selectionChanged) {
    return new TreeRowViewModel(
        deck.name(),
        List.of(),
        library.relativize(deck.file()),
        deck.cards(),
        shell,
        selectionChanged);
  }

  public String name() {
    return name;
  }

  public boolean isCategory() {
    return deckPath == null;
  }

  public List<TreeRowViewModel> children() {
    return children;
  }

  public ObservableStringValue countText() {
    return countText;
  }

  public ObservableBooleanValue checked() {
    return checked.getReadOnlyProperty();
  }

  public ObservableBooleanValue indeterminate() {
    return indeterminate.getReadOnlyProperty();
  }

  public void toggle() {
    select(!checked.get());
    selectionChanged.run();
  }

  void select(boolean selected) {
    if (isCategory()) {
      children.forEach(child -> child.select(selected));
      refresh();
    } else {
      checked.set(selected);
    }
  }

  void refresh() {
    if (!isCategory()) {
      return;
    }
    children.forEach(TreeRowViewModel::refresh);
    boolean all = children.stream().allMatch(child -> child.checked.get());
    boolean any =
        children.stream().anyMatch(child -> child.checked.get() || child.indeterminate.get());
    checked.set(all);
    indeterminate.set(any && !all);
  }

  Stream<TreeRowViewModel> selectedDecks() {
    if (isCategory()) {
      return children.stream().flatMap(TreeRowViewModel::selectedDecks);
    }
    return checked.get() ? Stream.of(this) : Stream.empty();
  }

  void restore(Predicate<Path> keep) {
    if (isCategory()) {
      children.forEach(child -> child.restore(keep));
    } else {
      checked.set(deckPath != null && keep.test(deckPath));
    }
  }

  @Nullable Path deckPath() {
    return deckPath;
  }

  List<Card> cards() {
    return cards;
  }
}
