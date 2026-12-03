package dev.projectf.viewmodel.shell;

import dev.projectf.core.library.Card;
import dev.projectf.core.model.Model;
import dev.projectf.core.model.ModelException;
import dev.projectf.viewmodel.UiThread;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.Executor;
import java.util.stream.Stream;
import javafx.beans.Observable;
import javafx.beans.binding.Bindings;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyIntegerWrapper;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.value.ObservableBooleanValue;
import javafx.beans.value.ObservableIntegerValue;
import javafx.beans.value.ObservableObjectValue;
import javafx.beans.value.ObservableStringValue;
import org.jspecify.annotations.Nullable;

public final class AiPanelViewModel {

  private static final String TOGGLE_KEY = "0";
  private static final String SWITCH_TARGET_KEY = "Shift+" + AiAction.TRANSLATE.key();
  private static final Set<AiAction> BUILT =
      EnumSet.of(AiAction.TRANSLATE, AiAction.MNEMONIC, AiAction.CONDENSE);

  private final ShellViewModel shell;
  private final Model sessionModel;
  private final Model demoModel;
  private final UiThread uiThread;
  private final Executor background;
  private final Map<Card, CardResults> results = new HashMap<>();
  private final ReadOnlyIntegerWrapper changes = new ReadOnlyIntegerWrapper();
  private final Map<AiAction, ReadOnlyIntegerWrapper> landings = new EnumMap<>(AiAction.class);
  private final ReadOnlyObjectWrapper<Model> model;
  private final BooleanProperty expandedConnected = new SimpleBooleanProperty(true);
  private final BooleanProperty expandedDisconnected = new SimpleBooleanProperty(false);
  private final ObjectProperty<Card> card = new SimpleObjectProperty<>(RoundViewModel.NO_CARD);
  private final BooleanProperty wholeAnswer = new SimpleBooleanProperty();
  private final ObjectProperty<@Nullable Language> chosenTarget;

  public AiPanelViewModel(
      ShellViewModel shell,
      Model sessionModel,
      Model demoModel,
      UiThread uiThread,
      Executor background) {
    this.shell = shell;
    this.sessionModel = sessionModel;
    this.demoModel = demoModel;
    this.uiThread = uiThread;
    this.background = background;
    model = new ReadOnlyObjectWrapper<>(sessionModel);
    chosenTarget = new SimpleObjectProperty<>(shell.stored().getValue().translationTarget());
  }

  void follow(ObservableObjectValue<Card> shown, ObservableBooleanValue wholeAnswerShown) {
    card.bind(shown);
    wholeAnswer.bind(wholeAnswerShown);
  }

  void use(boolean demo) {
    model.set(demo ? demoModel : sessionModel);
  }

  List<Shortcut> shortcuts() {
    return Stream.concat(
            Stream.of(new Shortcut(List.of(TOGGLE_KEY), "ai.toggle", this::toggle)),
            Stream.concat(
                Stream.of(AiAction.values())
                    .map(action ->
                        new Shortcut(List.of(action.key()), action.labelKey(), () -> run(action))),
                Stream.of(
                    new Shortcut(
                        List.of(SWITCH_TARGET_KEY),
                        "ai.translate.switch",
                        this::switchTranslationTarget))))
        .toList();
  }

  public void toggle() {
    BooleanProperty expanded = model.get().connected() ? expandedConnected : expandedDisconnected;
    expanded.set(!expanded.get());
  }

  public void run(AiAction action) {
    if (!BUILT.contains(action) || !usable(action)) {
      return;
    }
    if (reply(shown(), action).isPresent()) {
      AnswerTab.of(action).ifPresent(this::select);
      return;
    }
    request(card.get(), action);
  }

  public void switchTranslationTarget() {
    Language switched = target().other();
    chosenTarget.set(switched);
    shell.rememberTranslationTarget(switched);
  }

  public void select(AnswerTab tab) {
    if (shownTabs().contains(tab)) {
      shown().tab = tab;
      changed();
    }
  }

  public void retry() {
    Failure failure = shown().failure;
    if (failure != null) {
      run(failure.action());
    }
  }

  public void dismissError() {
    shown().failure = null;
    changed();
  }

  public ObservableBooleanValue connected() {
    return Bindings.createBooleanBinding(() -> model.get().connected(), model);
  }

  public ObservableBooleanValue expanded() {
    return Bindings.createBooleanBinding(
        () -> model.get().connected() ? expandedConnected.get() : expandedDisconnected.get(),
        model,
        expandedConnected,
        expandedDisconnected);
  }

  public ObservableBooleanValue disconnectedMessageShown() {
    return Bindings.createBooleanBinding(
        () -> !model.get().connected() && expandedDisconnected.get(), model, expandedDisconnected);
  }

  public ObservableBooleanValue loading() {
    return Bindings.createBooleanBinding(() -> !shown().pending.isEmpty(), dependencies());
  }

  public ObservableStringValue status() {
    return Bindings.createStringBinding(
        () -> {
          if (!shown().pending.isEmpty()) {
            return shell.format("ai.working");
          }
          return model.get().connected() || expandedDisconnected.get()
              ? ""
              : shell.format("ai.disconnected");
        },
        dependencies(shell.languageProperty(), expandedDisconnected));
  }

  public ObservableBooleanValue disabled(AiAction action) {
    return Bindings.createBooleanBinding(() -> !usable(action), dependencies());
  }

  public ObservableStringValue actionStatus(AiAction action) {
    return Bindings.createStringBinding(
        () -> {
          CardResults shown = shown();
          if (shown.pending.contains(action)) {
            return shell.format("ai.working");
          }
          return reply(shown, action).isPresent() ? shell.format("ai.done") : "";
        },
        dependencies(shell.languageProperty()));
  }

  public ObservableStringValue actionText(AiAction action) {
    return shell.text(action.labelKey());
  }

  public ObservableBooleanValue translationIntoPolish() {
    return Bindings.createBooleanBinding(
        () -> target() == Language.POLISH, chosenTarget, shell.languageProperty());
  }

  public ObservableStringValue switchTargetText() {
    return Bindings.createStringBinding(
        () -> shell.format("ai.translate.switchTip", SWITCH_TARGET_KEY), shell.languageProperty());
  }

  public ObservableBooleanValue errorShown() {
    return Bindings.createBooleanBinding(() -> shown().failure != null, dependencies());
  }

  public ObservableStringValue errorText() {
    return Bindings.createStringBinding(
        () -> {
          Failure failure = shown().failure;
          return failure == null ? "" : shell.format(failure.action().failedKey());
        },
        dependencies(shell.languageProperty()));
  }

  public ObservableStringValue errorDetail() {
    return Bindings.createStringBinding(
        () -> {
          Failure failure = shown().failure;
          return failure == null ? "" : failure.detail();
        },
        dependencies());
  }

  public ObservableStringValue mnemonic() {
    return Bindings.createStringBinding(
        () -> shown().replies.getOrDefault(AiAction.MNEMONIC, ""), dependencies());
  }

  public ObservableBooleanValue mnemonicShown() {
    return Bindings.createBooleanBinding(
        () -> wholeAnswer.get() && shown().replies.containsKey(AiAction.MNEMONIC), dependencies());
  }

  public ObservableIntegerValue landings(AiAction action) {
    return landingsOf(action).getReadOnlyProperty();
  }

  public ObservableObjectValue<List<AnswerTab>> tabs() {
    return Bindings.createObjectBinding(this::shownTabs, dependencies());
  }

  public ObservableObjectValue<AnswerTab> selectedTab() {
    return Bindings.createObjectBinding(this::selected, dependencies());
  }

  public ObservableStringValue tabReply() {
    return Bindings.createStringBinding(
        () -> selected().action().flatMap(action -> reply(shown(), action)).orElse(""),
        dependencies());
  }

  public ObservableStringValue tabText(AnswerTab tab) {
    return shell.text(tab.labelKey());
  }

  public ObservableStringValue title() {
    return shell.text("ai.title");
  }

  public ObservableStringValue mnemonicCaption() {
    return shell.text("ai.mnemonic");
  }

  public ObservableStringValue disconnectedTitle() {
    return shell.text("ai.disconnected");
  }

  public ObservableStringValue disconnectedText() {
    return shell.text("ai.connectHint");
  }

  public ObservableStringValue retryText() {
    return shell.text("ai.retry");
  }

  public ObservableStringValue dismissText() {
    return shell.text("ai.dismiss");
  }

  public String toggleKey() {
    return TOGGLE_KEY;
  }

  private boolean usable(AiAction action) {
    return model.get().connected() && wholeAnswer.get() && !shown().pending.contains(action);
  }

  private List<AnswerTab> shownTabs() {
    if (!wholeAnswer.get()) {
      return List.of();
    }
    CardResults shown = shown();
    List<AnswerTab> tabs =
        Stream.of(AnswerTab.values())
            .filter(
                tab -> tab.action().map(action -> reply(shown, action).isPresent()).orElse(true))
            .toList();
    return tabs.size() > 1 ? tabs : List.of();
  }

  private Optional<String> reply(CardResults results, AiAction action) {
    return Optional.ofNullable(
        action == AiAction.TRANSLATE
            ? results.translations.get(target())
            : results.replies.get(action));
  }

  private Language target() {
    Language chosen = chosenTarget.get();
    return chosen == null ? shell.languageProperty().get().other() : chosen;
  }

  private AnswerTab selected() {
    AnswerTab tab = shown().tab;
    return shownTabs().contains(tab) ? tab : AnswerTab.ANSWER;
  }

  private void request(Card asked, AiAction action) {
    CardResults asking = results.computeIfAbsent(asked, any -> new CardResults());
    asking.pending.add(action);
    asking.failure = null;
    changed();
    Model askedModel = model.get();
    Language target = target();
    background.execute(() -> {
      try {
        String reply = ask(askedModel, asked, action, target);
        uiThread.execute(() -> land(asked, action, target, reply));
      } catch (ModelException failure) {
        String detail = String.valueOf(failure.getMessage());
        uiThread.execute(() -> fail(asked, action, detail));
      }
    });
  }

  private static String ask(Model model, Card card, AiAction action, Language target)
      throws ModelException {
    return switch (action) {
      case TRANSLATE -> model.translate(card, target.locale());
      case MNEMONIC -> model.mnemonic(card);
      case CONDENSE -> model.condense(card);
      case ASK -> throw new IllegalStateException("Not built yet: " + action);
    };
  }

  private void land(Card asked, AiAction action, Language target, String reply) {
    CardResults landed = results.computeIfAbsent(asked, any -> new CardResults());
    landed.pending.remove(action);
    if (action == AiAction.TRANSLATE) {
      landed.translations.put(target, reply);
    } else {
      landed.replies.put(action, reply);
    }
    boolean landsOnShownCard = asked.equals(card.get()) && reply(landed, action).isPresent();
    if (landsOnShownCard && wholeAnswer.get()) {
      AnswerTab.of(action).ifPresent(tab -> landed.tab = tab);
    }
    changed();
    if (landsOnShownCard) {
      ReadOnlyIntegerWrapper count = landingsOf(action);
      count.set(count.get() + 1);
    }
  }

  private void fail(Card asked, AiAction action, String detail) {
    CardResults failed = results.computeIfAbsent(asked, any -> new CardResults());
    failed.pending.remove(action);
    failed.failure = new Failure(action, detail);
    changed();
  }

  private ReadOnlyIntegerWrapper landingsOf(AiAction action) {
    return landings.computeIfAbsent(action, any -> new ReadOnlyIntegerWrapper());
  }

  private CardResults shown() {
    return results.computeIfAbsent(card.get(), any -> new CardResults());
  }

  private void changed() {
    changes.set(changes.get() + 1);
  }

  private Observable[] dependencies(Observable... more) {
    return Stream.concat(
            Stream.of(card, changes, model, wholeAnswer, chosenTarget, shell.languageProperty()),
            Stream.of(more))
        .toArray(Observable[]::new);
  }

  private record Failure(AiAction action, String detail) {}

  private static final class CardResults {

    private final Map<AiAction, String> replies = new EnumMap<>(AiAction.class);
    private final Map<Language, String> translations = new EnumMap<>(Language.class);
    private final Set<AiAction> pending = EnumSet.noneOf(AiAction.class);
    private @Nullable Failure failure;
    private AnswerTab tab = AnswerTab.ANSWER;
  }
}
