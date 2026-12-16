package dev.projectf.viewmodel.shell;

import dev.projectf.core.library.Card;
import dev.projectf.core.model.FollowUp;
import dev.projectf.core.model.Model;
import dev.projectf.core.model.ModelConfig;
import dev.projectf.core.model.ModelException;
import dev.projectf.core.model.Recording;
import dev.projectf.core.model.VoiceEvaluation;
import dev.projectf.viewmodel.UiThread;
import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.Executor;
import java.util.concurrent.Future;
import java.util.concurrent.FutureTask;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Stream;
import javafx.beans.Observable;
import javafx.beans.binding.Bindings;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyIntegerWrapper;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.beans.value.ObservableBooleanValue;
import javafx.beans.value.ObservableIntegerValue;
import javafx.beans.value.ObservableObjectValue;
import javafx.beans.value.ObservableStringValue;
import org.jspecify.annotations.Nullable;

public final class AiPanelViewModel {

  private static final String TOGGLE_KEY = "0";
  private static final String SWITCH_TARGET_KEY = "Shift+" + AiAction.TRANSLATE.key();
  private static final String SEND_KEY = "Enter";
  private static final String NEXT_TAB_KEY = "T";
  private static final String CANCEL_KEY = "X";
  private static final Language DEFAULT_TARGET = Language.ENGLISH;

  private final ShellViewModel shell;
  private Model sessionModel;
  private boolean demo;
  private final Model demoModel;
  private final UiThread uiThread;
  private final Executor background;
  private final InstantSource clock;
  private final Map<Card, CardResults> results = new HashMap<>();
  private final ReadOnlyIntegerWrapper changes = new ReadOnlyIntegerWrapper();
  private final Map<AiAction, ReadOnlyIntegerWrapper> landings = new EnumMap<>(AiAction.class);
  private final ReadOnlyObjectWrapper<Model> model;
  private final BooleanProperty expandedConnected = new SimpleBooleanProperty(true);
  private final BooleanProperty expandedDisconnected = new SimpleBooleanProperty(false);
  private final ObjectProperty<Card> card = new SimpleObjectProperty<>(RoundViewModel.NO_CARD);
  private final BooleanProperty wholeAnswer = new SimpleBooleanProperty();
  private final ObjectProperty<@Nullable Language> chosenTarget;
  private final BooleanProperty chatFocused = new SimpleBooleanProperty();
  private final StringProperty draft = new SimpleStringProperty("");
  private final BooleanProperty voiceAnswerToast = new SimpleBooleanProperty();
  private final ObjectProperty<Instant> now = new SimpleObjectProperty<>(Instant.EPOCH);
  private @Nullable Card recordingCard;
  private Instant recordingSince = Instant.EPOCH;

  public AiPanelViewModel(
      ShellViewModel shell,
      Model sessionModel,
      Model demoModel,
      UiThread uiThread,
      Executor background,
      InstantSource clock) {
    this.shell = shell;
    this.sessionModel = sessionModel;
    this.demoModel = demoModel;
    this.uiThread = uiThread;
    this.background = background;
    this.clock = clock;
    model = new ReadOnlyObjectWrapper<>(sessionModel);
    chosenTarget = new SimpleObjectProperty<>(shell.stored().getValue().translationTarget());
    card.addListener((observable, left, shownNow) -> {
      resultsOf(left).draft = draft.get();
      draft.set(resultsOf(shownNow).draft);
      chatFocused.set(false);
      voiceAnswerToast.set(false);
      stopRecording();
    });
  }

  void follow(ObservableObjectValue<Card> shown, ObservableBooleanValue wholeAnswerShown) {
    card.bind(shown);
    wholeAnswer.bind(wholeAnswerShown);
  }

  void use(boolean demo) {
    this.demo = demo;
    model.set(demo ? demoModel : sessionModel);
  }

  void useSessionModel(Model swapped) {
    sessionModel = swapped;
    if (!demo) {
      model.set(swapped);
    }
  }

  public void openSettings() {
    shell.openSettings();
  }

  public ObservableStringValue openSettingsText() {
    return shell.text("ai.openSettings");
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
                        this::switchTranslationTarget),
                    new Shortcut(List.of(NEXT_TAB_KEY), "ai.tab.next", this::nextTab),
                    new Shortcut(
                        List.of(CANCEL_KEY), "ai.cancel", pressed -> cancel(), this::cancellable),
                    new Shortcut(
                        List.of(SEND_KEY), "ai.chat.send", pressed -> send(), this::typing))))
        .toList();
  }

  public void toggle() {
    BooleanProperty expanded = model.get().connected() ? expandedConnected : expandedDisconnected;
    expanded.set(!expanded.get());
  }

  public void run(AiAction action) {
    if (!usable(action)) {
      return;
    }
    if (action == AiAction.ASK) {
      openChat();
      return;
    }
    if (action == AiAction.VOICE_ANSWER) {
      if (model.get().evaluatesVoiceAnswers()) {
        toggleRecording();
      } else {
        voiceAnswerToast.set(true);
      }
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

  public void nextTab() {
    List<AnswerTab> tabs = shownTabs();
    if (!tabs.isEmpty()) {
      select(tabs.get((tabs.indexOf(selected()) + 1) % tabs.size()));
    }
  }

  public void send() {
    String question = draft.get().strip();
    if (question.isEmpty() || !sendable()) {
      return;
    }
    draft.set("");
    CardResults asking = shown();
    asking.followUps.add(new Exchange(question));
    askFollowUp(card.get(), asking, asking.followUps.size() - 1);
  }

  public void retryFollowUp(int index) {
    CardResults asking = shown();
    if (index < asking.followUps.size()
        && asking.followUps.get(index).error != null
        && sendable()) {
      askFollowUp(card.get(), asking, index);
    }
  }

  public void focusChat(boolean focused) {
    chatFocused.set(focused);
  }

  public StringProperty draft() {
    return draft;
  }

  public void cancel() {
    CardResults shown = shown();
    if (recordingShown()) {
      recordingCard = null;
    }
    List<Request> cancelled = List.copyOf(shown.pending.values());
    shown.pending.clear();
    cancelled.forEach(Request::cancel);
    changed();
  }

  public void retry() {
    Failure failure = shown().failure;
    Recording recording = shown().recording;
    if (failure == null) {
      return;
    }
    if (failure.action() != AiAction.VOICE_ANSWER) {
      run(failure.action());
    } else if (recording != null && usable(AiAction.VOICE_ANSWER) && recordingCard == null) {
      evaluate(card.get(), recording);
    }
  }

  public void dismissError() {
    shown().failure = null;
    changed();
  }

  public void tick() {
    now.set(clock.instant());
  }

  public ObservableBooleanValue recording() {
    return Bindings.createBooleanBinding(this::recordingShown, dependencies());
  }

  public ObservableBooleanValue cancelShown() {
    return Bindings.createBooleanBinding(this::cancellable, dependencies());
  }

  public ObservableStringValue cancelText() {
    return Bindings.createStringBinding(
        () -> shell.format("ai.cancelTip", CANCEL_KEY), shell.languageProperty());
  }

  public String cancelKey() {
    return CANCEL_KEY;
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
          if (action == AiAction.VOICE_ANSWER && recordingCard != null) {
            return shell.format("ai.voiceAnswer.recording", elapsed());
          }
          if (shown.pending.containsKey(action)) {
            return shell.format("ai.working");
          }
          if (action == AiAction.VOICE_ANSWER) {
            VoiceEvaluation evaluation = shown.evaluation;
            return evaluation == null ? "" : score(evaluation);
          }
          return reply(shown, action).isPresent() ? shell.format("ai.done") : "";
        },
        dependencies(shell.languageProperty(), now));
  }

  public ObservableStringValue actionText(AiAction action) {
    return shell.text(action.labelKey());
  }

  public ObservableBooleanValue translationIntoPolish() {
    return Bindings.createBooleanBinding(() -> target() == Language.POLISH, chosenTarget);
  }

  public ObservableStringValue switchTargetText() {
    return Bindings.createStringBinding(
        () -> shell.format("ai.translate.switchTip", SWITCH_TARGET_KEY), shell.languageProperty());
  }

  public ObservableBooleanValue voiceAnswerToastShown() {
    return voiceAnswerToast;
  }

  public ObservableStringValue voiceAnswerToastText() {
    return shell.text("ai.voiceAnswer.notImplemented");
  }

  public void dismissVoiceAnswerToast() {
    voiceAnswerToast.set(false);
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

  public ObservableStringValue errorCause() {
    return Bindings.createStringBinding(
        () -> {
          Failure failure = shown().failure;
          return failure == null ? "" : cause(failure.cause());
        },
        dependencies());
  }

  public ObservableStringValue errorDetail() {
    return Bindings.createStringBinding(
        () -> {
          Failure failure = shown().failure;
          return failure == null || failure.cause().reason().isEmpty()
              ? ""
              : failure.cause().detail();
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

  public ObservableBooleanValue evaluationShown() {
    return Bindings.createBooleanBinding(() -> shown().evaluation != null, dependencies());
  }

  public ObservableObjectValue<EvaluationRow> evaluation() {
    return Bindings.createObjectBinding(
        () -> {
          VoiceEvaluation evaluation = shown().evaluation;
          return evaluation == null ? EvaluationRow.NONE : row(evaluation);
        },
        dependencies());
  }

  public ObservableStringValue evaluationTitle() {
    return shell.text("ai.voiceAnswer.title");
  }

  public ObservableStringValue transcriptCaption() {
    return shell.text("ai.voiceAnswer.transcript");
  }

  public ObservableBooleanValue chatShown() {
    return Bindings.createBooleanBinding(
        () -> wholeAnswer.get() && (shown().chatOpen || !shown().followUps.isEmpty()),
        dependencies());
  }

  public ObservableBooleanValue chatFocused() {
    return chatFocused;
  }

  public ObservableObjectValue<List<FollowUpRow>> followUps() {
    return Bindings.createObjectBinding(
        () -> shown().followUps.stream().map(exchange -> exchange.row(this::cause)).toList(),
        dependencies());
  }

  public ObservableBooleanValue sendDisabled() {
    return Bindings.createBooleanBinding(
        () -> draft.get().isBlank() || !sendable(), dependencies(draft));
  }

  public ObservableBooleanValue retryFollowUpDisabled() {
    return Bindings.createBooleanBinding(() -> !sendable(), dependencies());
  }

  public ObservableStringValue chatTitle() {
    return shell.text(AiAction.ASK.labelKey());
  }

  public ObservableStringValue chatHint() {
    return shell.text("ai.chat.hint");
  }

  public ObservableStringValue chatPrompt() {
    return shell.text("ai.chat.prompt");
  }

  public ObservableStringValue sendText() {
    return shell.text("ai.chat.send");
  }

  public ObservableStringValue followUpFailedText() {
    return shell.text(AiAction.ASK.failedKey());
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

  public String nextTabKey() {
    return NEXT_TAB_KEY;
  }

  public void typedInChat() {
    glide(AiAction.ASK);
  }

  boolean typing() {
    return chatFocused.get() && !draft.get().isBlank();
  }

  boolean inChat() {
    return chatFocused.get();
  }

  private boolean usable(AiAction action) {
    if (action == AiAction.VOICE_ANSWER) {
      return model.get().connected()
          && !card.get().equals(RoundViewModel.NO_CARD)
          && !shown().pending.containsKey(action);
    }
    return model.get().connected()
        && wholeAnswer.get()
        && (action == AiAction.ASK || !shown().pending.containsKey(action));
  }

  private boolean recordingShown() {
    return recordingCard != null && recordingCard.equals(card.get());
  }

  private boolean cancellable() {
    return recordingShown() || !shown().pending.isEmpty();
  }

  private boolean sendable() {
    return usable(AiAction.ASK) && !shown().pending.containsKey(AiAction.ASK);
  }

  private void openChat() {
    shown().chatOpen = true;
    changed();
    chatFocused.set(true);
    glide(AiAction.ASK);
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
    return chosen == null ? DEFAULT_TARGET : chosen;
  }

  private AnswerTab selected() {
    AnswerTab tab = shown().tab;
    return shownTabs().contains(tab) ? tab : AnswerTab.ANSWER;
  }

  private void request(Card asked, AiAction action) {
    resultsOf(asked).failure = null;
    Model askedModel = model.get();
    Language target = target();
    call(
        asked,
        action,
        () -> ask(askedModel, asked, action, target),
        reply -> land(asked, action, target, reply),
        cause -> fail(asked, action, cause),
        () -> {});
  }

  private void askFollowUp(Card asked, CardResults asking, int index) {
    Exchange exchange = asking.followUps.get(index);
    List<FollowUp> earlier =
        asking.followUps.subList(0, index).stream()
            .filter(Exchange::answered)
            .map(Exchange::followUp)
            .toList();
    ModelException earlierError = exchange.error;
    exchange.error = null;
    Model askedModel = model.get();
    call(
        asked,
        AiAction.ASK,
        () -> askedModel.followUp(asked, earlier, exchange.question),
        reply -> {
          exchange.reply = reply;
          changed();
          if (asked.equals(card.get())) {
            glide(AiAction.ASK);
          }
        },
        cause -> {
          exchange.error = cause;
          changed();
        },
        () -> unask(asking, exchange, earlierError));
  }

  private void unask(CardResults asking, Exchange exchange, @Nullable ModelException earlierError) {
    if (earlierError != null) {
      exchange.error = earlierError;
      return;
    }
    asking.followUps.remove(exchange);
    if (draft.get().isBlank()) {
      draft.set(exchange.question);
    }
  }

  private void toggleRecording() {
    if (recordingCard != null) {
      stopRecording();
      return;
    }
    recordingCard = card.get();
    recordingSince = clock.instant();
    now.set(recordingSince);
    changed();
  }

  private void stopRecording() {
    Card recorded = recordingCard;
    if (recorded != null) {
      recordingCard = null;
      evaluate(recorded, new Recording(Duration.between(recordingSince, clock.instant())));
    }
  }

  private void evaluate(Card asked, Recording recording) {
    CardResults asking = resultsOf(asked);
    Recording earlierRecording = asking.recording;
    asking.recording = recording;
    asking.failure = null;
    Model askedModel = model.get();
    call(
        asked,
        AiAction.VOICE_ANSWER,
        () -> askedModel.evaluateVoiceAnswer(asked, recording),
        evaluation -> {
          asking.evaluation = evaluation;
          changed();
          if (asked.equals(card.get())) {
            glide(AiAction.VOICE_ANSWER);
          }
        },
        cause -> fail(asked, AiAction.VOICE_ANSWER, cause),
        () -> asking.recording = earlierRecording);
  }

  private String elapsed() {
    Duration elapsed = Duration.between(recordingSince, now.get());
    return String.format(Locale.ROOT, "%d:%02d", elapsed.toMinutes(), elapsed.toSecondsPart());
  }

  private String score(VoiceEvaluation evaluation) {
    return shell.format("ai.voiceAnswer.score", String.valueOf(evaluation.score()));
  }

  private EvaluationRow row(VoiceEvaluation evaluation) {
    return switch (evaluation.verdict()) {
      case CORRECT -> row(evaluation, "ai.voiceAnswer.correct", "success");
      case PARTLY_CORRECT -> row(evaluation, "ai.voiceAnswer.partlyCorrect", "warning");
      case INCORRECT -> row(evaluation, "ai.voiceAnswer.incorrect", "danger");
    };
  }

  private EvaluationRow row(VoiceEvaluation evaluation, String verdictKey, String tone) {
    return new EvaluationRow(
        shell.format(verdictKey),
        tone,
        score(evaluation),
        evaluation.feedback(),
        evaluation.transcript());
  }

  private <T> void call(
      Card asked,
      AiAction action,
      Call<T> call,
      Consumer<T> landing,
      Consumer<ModelException> failing,
      Runnable undo) {
    CardResults asking = resultsOf(asked);
    Request request = new Request(undo);
    asking.pending.put(action, request);
    changed();
    FutureTask<@Nullable Void> task =
        new FutureTask<>(
            () -> {
              try {
                T reply = call.reply();
                uiThread.execute(() -> {
                  if (asking.pending.remove(action, request)) {
                    landing.accept(reply);
                  }
                });
              } catch (ModelException failure) {
                uiThread.execute(() -> {
                  if (asking.pending.remove(action, request)) {
                    failing.accept(failure);
                  }
                });
              }
            },
            null);
    request.call = task;
    background.execute(task);
  }

  private static String ask(Model model, Card card, AiAction action, Language target)
      throws ModelException {
    return switch (action) {
      case TRANSLATE -> model.translate(card, target.locale());
      case MNEMONIC -> model.mnemonic(card);
      case CONDENSE -> model.condense(card);
      case ASK -> throw new IllegalStateException("A Follow-up is asked by askFollowUp");
      case VOICE_ANSWER -> throw new IllegalStateException("A Voice answer is sent by evaluate");
    };
  }

  private void land(Card asked, AiAction action, Language target, String reply) {
    CardResults landed = resultsOf(asked);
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
      glide(action);
    }
  }

  private void glide(AiAction action) {
    ReadOnlyIntegerWrapper count = landingsOf(action);
    count.set(count.get() + 1);
  }

  private void fail(Card asked, AiAction action, ModelException cause) {
    CardResults failed = resultsOf(asked);
    failed.failure = new Failure(action, cause);
    changed();
  }

  private String cause(ModelException failure) {
    return failure
        .reason()
        .flatMap(reason -> failure.connection().map(connection -> translated(reason, connection)))
        .orElseGet(failure::detail);
  }

  private String translated(ModelException.Reason reason, ModelConfig connection) {
    String key =
        switch (reason) {
          case NOT_REACHABLE -> "ai.cause.notReachable";
          case KEY_REJECTED -> "ai.cause.keyRejected";
          case NO_SUCH_MODEL -> "ai.cause.noSuchModel";
          case TIMED_OUT -> "ai.cause.timedOut";
        };
    return shell.format(
        key,
        shell.providerName(connection.provider()),
        connection.address(),
        connection.name(),
        String.valueOf(connection.timeout().toSeconds()));
  }

  private ReadOnlyIntegerWrapper landingsOf(AiAction action) {
    return landings.computeIfAbsent(action, any -> new ReadOnlyIntegerWrapper());
  }

  private CardResults shown() {
    return resultsOf(card.get());
  }

  private CardResults resultsOf(Card shownCard) {
    return results.computeIfAbsent(shownCard, any -> new CardResults());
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

  private record Failure(AiAction action, ModelException cause) {}

  @FunctionalInterface
  private interface Call<T> {

    T reply() throws ModelException;
  }

  private static final class Request {

    private final Runnable undo;
    private @Nullable Future<?> call;

    private Request(Runnable undo) {
      this.undo = undo;
    }

    @SuppressWarnings("Interruption")
    private void cancel() {
      undo.run();
      if (call != null) {
        call.cancel(true);
      }
    }
  }

  private static final class Exchange {

    private final String question;
    private @Nullable String reply;
    private @Nullable ModelException error;

    private Exchange(String question) {
      this.question = question;
    }

    private boolean answered() {
      return reply != null;
    }

    private FollowUp followUp() {
      return new FollowUp(question, String.valueOf(reply));
    }

    private FollowUpRow row(Function<ModelException, String> cause) {
      return new FollowUpRow(
          question, reply == null ? "" : reply, error == null ? "" : cause.apply(error));
    }
  }

  private static final class CardResults {

    private final Map<AiAction, String> replies = new EnumMap<>(AiAction.class);
    private final Map<Language, String> translations = new EnumMap<>(Language.class);
    private final Map<AiAction, Request> pending = new EnumMap<>(AiAction.class);
    private final List<Exchange> followUps = new ArrayList<>();
    private boolean chatOpen;
    private String draft = "";
    private @Nullable Failure failure;
    private @Nullable Recording recording;
    private @Nullable VoiceEvaluation evaluation;
    private AnswerTab tab = AnswerTab.ANSWER;
  }
}
