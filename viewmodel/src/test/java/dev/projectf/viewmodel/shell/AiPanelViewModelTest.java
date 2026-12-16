package dev.projectf.viewmodel.shell;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import dev.projectf.core.library.Card;
import dev.projectf.core.model.FollowUp;
import dev.projectf.core.model.Model;
import dev.projectf.core.model.ModelConfig;
import dev.projectf.core.model.ModelException;
import dev.projectf.core.model.ModelException.Reason;
import dev.projectf.core.model.Recording;
import dev.projectf.core.model.Verdict;
import dev.projectf.core.model.VoiceEvaluation;
import dev.projectf.core.round.Mode;
import dev.projectf.core.round.Round;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;

final class AiPanelViewModelTest {

  private static final Card MEMORY =
      new Card("What is the heap?", "Shared memory", "Memory", List.of("Java", "JVM"));
  private static final Card LISTS =
      new Card("What is a list?", "An ordered collection", "Collections", List.of("Java"));

  private static final EvaluationRow FIRST_EVALUATION =
      new EvaluationRow(
          "Correct", "success", "100 %", "Feedback 1 on What is the heap?", "Heard 1");

  private final ShellViewModel shell =
      new ShellViewModel(Locale.ENGLISH, () -> ColourMode.LIGHT, () -> {});
  private final RoundSummaryViewModel summary =
      new RoundSummaryViewModel(shell, () -> Instant.EPOCH);
  private final List<Runnable> requests = new ArrayList<>();
  private final List<Runnable> heldReplies = new ArrayList<>();
  private boolean holdingReplies;
  private boolean threaded;
  private final CountDownLatch threadReturned = new CountDownLatch(1);
  private final StubModel sessionModel = new StubModel(false);
  private final StubModel demoModel = new StubModel(true);
  private Instant now = Instant.EPOCH;
  private final AiPanelViewModel ai =
      new AiPanelViewModel(
          shell, sessionModel, demoModel, this::onUiThread, this::inBackground, () -> now);
  private final RoundViewModel round = new RoundViewModel(shell, () -> Instant.EPOCH, summary, ai);

  @Test
  void aNormalSessionIsDisconnectedAndTheDemoSessionIsConnected() {
    start(false, MEMORY);
    boolean normal = ai.connected().get();

    start(true, MEMORY);

    assertThat(List.of(normal, ai.connected().get())).containsExactly(false, true);
  }

  @Test
  void disconnectedThePanelStartsCollapsedAndExpandedShowsTheMessageOverDisabledActions() {
    start(false, MEMORY);
    press("Space");
    Panel collapsed = panel();

    press("0");

    assertThat(List.of(collapsed, panel()))
        .extracting(
            Panel::expanded,
            Panel::status,
            Panel::message,
            Panel::mnemonicDisabled,
            Panel::askDisabled)
        .containsExactly(
            tuple(false, "No Model connected", false, true, true),
            tuple(true, "", true, true, true));
  }

  @Test
  void connectedThePanelStartsExpandedAndZeroCollapsesItForTheRestOfTheRun() {
    start(true, MEMORY);
    Panel first = panel();
    press("0");
    Panel collapsed = panel();

    start(true, LISTS);

    assertThat(List.of(first, collapsed, panel()))
        .extracting(Panel::expanded, Panel::message)
        .containsExactly(tuple(true, false), tuple(false, false), tuple(false, false));
  }

  @Test
  void theActionsWaitForTheWholeAnswerAfterTheHintAndAfterGoingBack() {
    startWithHints(MEMORY, LISTS);
    Panel question = panel();
    press("Space");
    Panel hint = panel();
    press("Space");
    Panel answer = panel();
    press("Space");
    Panel nextQuestion = panel();
    press("Left");

    assertThat(List.of(question, hint, answer, nextQuestion, panel()))
        .extracting(Panel::mnemonicDisabled, Panel::askDisabled)
        .containsExactly(
            tuple(true, true),
            tuple(true, true),
            tuple(false, false),
            tuple(true, true),
            tuple(false, false));
  }

  @Test
  void theMnemonicLoadsOnItsCardOnlyAndLandsThereAfterTheRoundMovedOn() {
    start(true, MEMORY, LISTS);
    press("Space");
    press("3");
    Panel asking = panel();
    press("Space");
    press("Space");
    Panel otherCard = panel();

    answerRequests();
    Panel otherCardAfter = panel();
    press("Left");

    assertThat(List.of(asking, otherCard, otherCardAfter, panel()))
        .extracting(
            Panel::loading,
            Panel::status,
            Panel::mnemonicStatus,
            Panel::mnemonicDisabled,
            Panel::condenseDisabled,
            Panel::mnemonic)
        .containsExactly(
            tuple(true, "Working…", "Working…", true, false, ""),
            tuple(false, "", "", false, false, ""),
            tuple(false, "", "", false, false, ""),
            tuple(false, "", "Done", false, false, "Mnemonic of What is the heap?"));
    assertThat(ai.landings(AiAction.MNEMONIC).get()).isZero();
  }

  @Test
  void aMnemonicLandingOnTheShownCardIsGlidedToAndStaysAfterAgain() {
    start(true, MEMORY);
    press("Space");
    press("3");
    answerRequests();
    int landings = ai.landings(AiAction.MNEMONIC).get();
    press("Space");

    summary.again();
    press("Space");

    assertThat(List.of(landings, ai.landings(AiAction.MNEMONIC).get())).containsExactly(1, 1);
    assertThat(ai.mnemonic().get()).isEqualTo("Mnemonic of What is the heap?");
  }

  @Test
  void aCardHasOnePendingMnemonicAndASecondPressAfterItLandedDoesNothing() {
    start(true, MEMORY);
    press("Space");
    press("3");
    press("3");
    int whilePending = requests.size();
    answerRequests();

    press("3");

    assertThat(List.of(whilePending, requests.size(), demoModel.mnemonics))
        .containsExactly(1, 0, 1);
  }

  @Test
  void aFailedMnemonicShowsItsErrorOnItsCardUntilRetried() {
    demoModel.failing = true;
    start(true, MEMORY, LISTS);
    press("Space");
    press("3");
    answerRequests();
    Panel failed = panel();
    press("Space");
    press("Space");
    Panel otherCard = panel();
    press("Left");
    Panel back = panel();

    demoModel.failing = false;
    ai.retry();
    Panel retrying = panel();
    answerRequests();

    assertThat(List.of(failed, otherCard, back, retrying, panel()))
        .extracting(
            Panel::error, Panel::errorCause, Panel::errorDetail, Panel::loading, Panel::mnemonic)
        .containsExactly(
            tuple("Mnemonic failed.", "The Model is down.", "", false, ""),
            tuple("", "", "", false, ""),
            tuple("Mnemonic failed.", "The Model is down.", "", false, ""),
            tuple("", "", "", true, ""),
            tuple("", "", "", false, "Mnemonic of What is the heap?"));
  }

  @Test
  void aFailureWithAReasonShowsItsTranslationUnderTheLineAndTheRealCauseInTheTooltip() {
    demoModel.failure =
        new ModelException(
            "java.net.ConnectException",
            Reason.NOT_REACHABLE,
            new ModelConfig(ModelConfig.Provider.OLLAMA, "", "qwen3.5:9b", Duration.ofMinutes(2)));
    start(true, MEMORY);
    press("Space");
    press("3");
    answerRequests();
    Panel english = panel();

    shell.selectLanguage(Language.POLISH);

    assertThat(List.of(english, panel()))
        .extracting(Panel::error, Panel::errorCause, Panel::errorDetail)
        .containsExactly(
            tuple(
                "Mnemonic failed.",
                "Ollama is not reachable at http://localhost:11434/v1.",
                "java.net.ConnectException"),
            tuple(
                "Mnemotechnika się nie udała.",
                "Ollama nie odpowiada pod adresem http://localhost:11434/v1.",
                "java.net.ConnectException"));
  }

  @Test
  void eachReasonNamesTheModelConnectionItFailedOn() {
    ModelConfig connection =
        new ModelConfig(
            ModelConfig.Provider.OPENAI_COMPATIBLE,
            "http://gpu:8000/v1",
            "qwen3:8b",
            Duration.ofSeconds(90));
    List<Panel> failures = new ArrayList<>();
    for (Reason reason : List.of(Reason.KEY_REJECTED, Reason.NO_SUCH_MODEL, Reason.TIMED_OUT)) {
      demoModel.failure = new ModelException("HTTP error", reason, connection);
      start(true, MEMORY);
      press("Space");
      press("3");
      answerRequests();
      failures.add(panel());
    }

    shell.selectLanguage(Language.POLISH);

    assertThat(failures)
        .extracting(Panel::errorCause)
        .containsExactly(
            "The OpenAI-compatible server rejected the API key.",
            "The OpenAI-compatible server has no Model named qwen3:8b.",
            "The OpenAI-compatible server did not answer within 90 s.");
    assertThat(List.of(panel()))
        .extracting(Panel::errorCause)
        .containsExactly("Serwer zgodny z OpenAI nie odpowiedział w ciągu 90 s.");
  }

  @Test
  void aFailureWithoutAReasonShowsItsRealCauseInBothLanguagesWithNoTooltip() {
    demoModel.failure = new ModelException("HTTP 429:\n  Rate limit reached");
    start(true, MEMORY);
    press("Space");
    press("3");
    answerRequests();
    Panel english = panel();

    shell.selectLanguage(Language.POLISH);

    assertThat(List.of(english, panel()))
        .extracting(Panel::error, Panel::errorCause, Panel::errorDetail)
        .containsExactly(
            tuple("Mnemonic failed.", "HTTP 429: Rate limit reached", ""),
            tuple("Mnemotechnika się nie udała.", "HTTP 429: Rate limit reached", ""));
  }

  @Test
  void cancellingARealCallInterruptsItAndReturnsItsThread() throws InterruptedException {
    threaded = true;
    demoModel.blocking = true;
    start(true, MEMORY);
    press("Space");
    press("3");
    assertThat(demoModel.called.await(2, TimeUnit.SECONDS)).isTrue();

    press("X");

    assertThat(threadReturned.await(2, TimeUnit.SECONDS)).isTrue();
    assertThat(demoModel.interrupted).isTrue();
    assertThat(List.of(panel()))
        .extracting(Panel::loading, Panel::error, Panel::mnemonic)
        .containsExactly(tuple(false, "", ""));
  }

  @Test
  void theCondensedTabAppearsAndOpensWhenItsReplyLandsAndWaitsForTheWholeAnswer() {
    startWithHints(MEMORY);
    press("Space");
    Tabs hint = tabs();
    press("Space");
    press("4");
    Tabs asking = tabs();

    answerRequests();
    Tabs landed = tabs();
    press("Space");
    summary.again();
    press("Space");
    Tabs againHint = tabs();
    press("Space");

    assertThat(List.of(hint, asking, landed, againHint, tabs()))
        .extracting(Tabs::tabs, Tabs::selected, Tabs::reply)
        .containsExactly(
            tuple(List.of(), AnswerTab.ANSWER, ""),
            tuple(List.of(), AnswerTab.ANSWER, ""),
            tuple(
                List.of(AnswerTab.ANSWER, AnswerTab.CONDENSED),
                AnswerTab.CONDENSED,
                "Condensed What is the heap?"),
            tuple(List.of(), AnswerTab.ANSWER, ""),
            tuple(
                List.of(AnswerTab.ANSWER, AnswerTab.CONDENSED),
                AnswerTab.CONDENSED,
                "Condensed What is the heap?"));
    assertThat(ai.landings(AiAction.CONDENSE).get()).isEqualTo(1);
  }

  @Test
  void aCondensedAnswerLandingWhileAnotherCardIsShownLeavesItsCardOnTheAnswerTab() {
    start(true, MEMORY, LISTS);
    press("Space");
    press("4");
    press("Space");
    press("Space");

    answerRequests();
    Tabs otherCard = tabs();
    press("Left");

    assertThat(List.of(otherCard, tabs()))
        .extracting(Tabs::tabs, Tabs::selected, Tabs::reply)
        .containsExactly(
            tuple(List.of(), AnswerTab.ANSWER, ""),
            tuple(List.of(AnswerTab.ANSWER, AnswerTab.CONDENSED), AnswerTab.ANSWER, ""));
    assertThat(ai.landings(AiAction.CONDENSE).get()).isZero();
  }

  @Test
  void eachCardKeepsTheTabItWasLeftOnWhenShownAgain() {
    start(true, MEMORY, LISTS);
    press("Space");
    press("4");
    answerRequests();
    ai.select(AnswerTab.ANSWER);
    press("Space");
    press("Space");
    press("4");
    answerRequests();
    Tabs lists = tabs();

    press("Left");

    assertThat(List.of(lists, tabs()))
        .extracting(Tabs::selected, Tabs::reply)
        .containsExactly(
            tuple(AnswerTab.CONDENSED, "Condensed What is a list?"), tuple(AnswerTab.ANSWER, ""));
  }

  @Test
  void aSecondCondenseSwitchesToItsTabWithoutAskingAgain() {
    start(true, MEMORY);
    press("Space");
    press("4");
    answerRequests();
    ai.select(AnswerTab.ANSWER);
    Tabs onAnswer = tabs();

    press("4");

    assertThat(List.of(onAnswer, tabs()))
        .extracting(Tabs::selected)
        .containsExactly(AnswerTab.ANSWER, AnswerTab.CONDENSED);
    assertThat(List.of(requests.size(), demoModel.condenses)).containsExactly(0, 1);
  }

  @Test
  void theTranslationTargetIsEnglishWhicheverLanguageTheUiIsIn() {
    start(true, MEMORY);
    press("Space");
    boolean englishUi = ai.translationIntoPolish().get();
    press("Ctrl+L");
    boolean polishUi = ai.translationIntoPolish().get();

    press("2");
    answerRequests();

    assertThat(List.of(englishUi, polishUi)).containsExactly(false, false);
    assertThat(demoModel.translations).extracting(Locale::getLanguage).containsExactly("en");
  }

  @Test
  void shiftTwoSwitchesTheTargetWithoutTranslatingAndTwoAsksInIt() {
    start(true, MEMORY);
    press("Space");

    press("Shift+2");
    boolean switched = ai.translationIntoPolish().get();
    int asked = requests.size();
    press("Ctrl+L");
    boolean afterUiChange = ai.translationIntoPolish().get();
    press("2");
    answerRequests();

    assertThat(List.of(switched, afterUiChange)).containsExactly(true, true);
    assertThat(asked).isZero();
    assertThat(demoModel.translations).extracting(Locale::getLanguage).containsExactly("pl");
  }

  @Test
  void theTranslationTabAppearsAndOpensInTheTargetLanguage() {
    start(true, MEMORY);
    press("Space");
    press("4");
    answerRequests();
    press("2");
    Tabs asking = tabs();

    answerRequests();

    assertThat(List.of(asking, tabs()))
        .extracting(Tabs::tabs, Tabs::selected, Tabs::reply)
        .containsExactly(
            tuple(
                List.of(AnswerTab.ANSWER, AnswerTab.CONDENSED),
                AnswerTab.CONDENSED,
                "Condensed What is the heap?"),
            tuple(
                List.of(AnswerTab.ANSWER, AnswerTab.CONDENSED, AnswerTab.TRANSLATION),
                AnswerTab.TRANSLATION,
                "What is the heap? in en"));
    assertThat(ai.landings(AiAction.TRANSLATE).get()).isEqualTo(1);
  }

  @Test
  void aSecondTargetAsksAgainWhileTheFirstTranslationStaysKept() {
    start(true, MEMORY);
    press("Space");
    press("2");
    answerRequests();
    press("Shift+2");
    Tabs polish = tabs();
    String polishStatus = ai.actionStatus(AiAction.TRANSLATE).get();
    press("2");
    answerRequests();
    Tabs polishLanded = tabs();
    press("Shift+2");
    Tabs englishAgain = tabs();
    ai.select(AnswerTab.ANSWER);

    press("2");

    assertThat(List.of(polish, polishLanded, englishAgain, tabs()))
        .extracting(Tabs::tabs, Tabs::selected, Tabs::reply)
        .containsExactly(
            tuple(List.of(), AnswerTab.ANSWER, ""),
            tuple(
                List.of(AnswerTab.ANSWER, AnswerTab.TRANSLATION),
                AnswerTab.TRANSLATION,
                "What is the heap? in pl"),
            tuple(
                List.of(AnswerTab.ANSWER, AnswerTab.TRANSLATION),
                AnswerTab.TRANSLATION,
                "What is the heap? in en"),
            tuple(
                List.of(AnswerTab.ANSWER, AnswerTab.TRANSLATION),
                AnswerTab.TRANSLATION,
                "What is the heap? in en"));
    assertThat(polishStatus).isEmpty();
    assertThat(demoModel.translations).extracting(Locale::getLanguage).containsExactly("en", "pl");
  }

  @Test
  void tMovesToTheNextTabOfTheShownCardAndRoundAgainButTypesWhileTyping() {
    start(true, MEMORY);
    press("Space");
    press("T");
    Tabs alone = tabs();
    press("4");
    answerRequests();
    press("2");
    answerRequests();
    List<Tabs> visited = new ArrayList<>();
    for (int press = 0; press < 3; press++) {
      press("T");
      visited.add(tabs());
    }

    boolean handledWhileTyping = shell.press("T", true);

    assertThat(alone.selected()).isEqualTo(AnswerTab.ANSWER);
    assertThat(visited)
        .extracting(Tabs::selected)
        .containsExactly(AnswerTab.ANSWER, AnswerTab.CONDENSED, AnswerTab.TRANSLATION);
    assertThat(List.of(handledWhileTyping, requests.isEmpty())).containsExactly(false, true);
    assertThat(tabs().selected()).isEqualTo(AnswerTab.TRANSLATION);
  }

  @Test
  void aTranslationLandingAfterTheTargetSwitchedLeavesTheCardOnItsTab() {
    start(true, MEMORY);
    press("Space");
    press("2");
    press("Shift+2");

    answerRequests();
    Tabs landed = tabs();
    press("Shift+2");

    assertThat(List.of(landed, tabs()))
        .extracting(Tabs::tabs, Tabs::selected, Tabs::reply)
        .containsExactly(
            tuple(List.of(), AnswerTab.ANSWER, ""),
            tuple(List.of(AnswerTab.ANSWER, AnswerTab.TRANSLATION), AnswerTab.ANSWER, ""));
    assertThat(ai.landings(AiAction.TRANSLATE).get()).isZero();
  }

  @Test
  void oneOpensTheChatOnTheShownCardFocusesItsFieldAndGlidesToIt() {
    start(true, MEMORY, LISTS);
    press("Space");
    Chat closed = chat();

    press("1");
    Chat opened = chat();
    press("Esc");
    press("Space");
    press("Space");

    assertThat(List.of(closed, opened, chat()))
        .extracting(Chat::shown, Chat::focused, Chat::followUps)
        .containsExactly(
            tuple(false, false, List.of()),
            tuple(true, true, List.of()),
            tuple(false, false, List.of()));
    assertThat(ai.landings(AiAction.ASK).get()).isEqualTo(1);
  }

  @Test
  void sendingShowsTheQuestionAtOnceAndTheReplyWhenItArrives() {
    start(true, MEMORY);
    press("Space");
    press("1");

    type("Why the heap?");
    Chat asking = chat();
    answerRequests();

    assertThat(List.of(asking, chat()))
        .extracting(Chat::followUps, Chat::loading, Chat::draft)
        .containsExactly(
            tuple(List.of(new FollowUpRow("Why the heap?", "", "")), true, ""),
            tuple(
                List.of(new FollowUpRow("Why the heap?", "Reply to Why the heap?", "")),
                false,
                ""));
    assertThat(ai.landings(AiAction.ASK).get()).isEqualTo(2);
  }

  @Test
  void theModelReceivesTheEarlierFollowUpsOnThatCard() {
    start(true, MEMORY, LISTS);
    press("Space");
    press("1");
    type("Why?");
    answerRequests();
    type("And then?");
    answerRequests();

    assertThat(demoModel.followUps)
        .extracting(Asked::question, Asked::earlier)
        .containsExactly(
            tuple("Why?", List.of()),
            tuple("And then?", List.of(new FollowUp("Why?", "Reply to Why?"))));
  }

  @Test
  void anEmptyFieldSendsNothing() {
    start(true, MEMORY);
    press("Space");
    press("1");
    boolean disabled = ai.sendDisabled().get();

    type("   ");

    assertThat(List.of(disabled, ai.sendDisabled().get(), requests.isEmpty(), chat().followUps()))
        .containsExactly(true, true, true, List.of());
  }

  @Test
  void sendingIsDisabledUntilTheReplyArrives() {
    start(true, MEMORY);
    press("Space");
    press("1");
    type("Why?");
    ai.draft().set("And then?");
    boolean pendingDisabled = ai.sendDisabled().get();
    typing("Enter");
    Chat pending = chat();

    answerRequests();

    assertThat(List.of(pendingDisabled, ai.sendDisabled().get())).containsExactly(true, false);
    assertThat(pending.followUps()).extracting(FollowUpRow::question).containsExactly("Why?");
  }

  @Test
  void theChatStaysWithItsCardAcrossGoingBackAndAgain() {
    start(true, MEMORY, LISTS);
    press("Space");
    press("1");
    type("Why?");
    press("Esc");
    press("Space");
    press("Space");
    answerRequests();
    Chat otherCard = chat();
    press("Left");
    Chat back = chat();
    press("Space");
    press("Space");
    press("Space");

    summary.again();
    press("Space");

    assertThat(List.of(otherCard, back, chat()))
        .extracting(Chat::shown, chat -> chat.followUps().size())
        .containsExactly(tuple(false, 0), tuple(true, 1), tuple(true, 1));
    assertThat(ai.landings(AiAction.ASK).get()).isEqualTo(1);
  }

  @Test
  void eachCardKeepsItsOwnUnsentFollowUp() {
    start(true, MEMORY, LISTS);
    press("Space");
    press("1");
    ai.draft().set("Why the heap?");
    typing("Esc");
    press("Space");
    press("Space");
    Chat otherCard = chat();
    press("1");
    ai.draft().set("Why a list?");
    typing("Esc");
    press("Left");
    Chat back = chat();

    press("Space");

    assertThat(List.of(otherCard, back, chat()))
        .extracting(Chat::draft)
        .containsExactly("", "Why the heap?", "Why a list?");
    assertThat(requests).isEmpty();
  }

  @Test
  void aFailedFollowUpShowsItsErrorUntilARetryGetsTheReply() {
    start(true, MEMORY);
    press("Space");
    press("1");
    demoModel.failing = true;
    type("Why?");
    answerRequests();
    Chat failed = chat();
    demoModel.failing = false;

    ai.retryFollowUp(0);
    Chat retrying = chat();
    answerRequests();

    assertThat(List.of(failed, retrying, chat()))
        .extracting(Chat::followUps, Chat::error)
        .containsExactly(
            tuple(List.of(new FollowUpRow("Why?", "", "The Model is down.")), "Ask failed."),
            tuple(List.of(new FollowUpRow("Why?", "", "")), "Ask failed."),
            tuple(List.of(new FollowUpRow("Why?", "Reply to Why?", "")), "Ask failed."));
    assertThat(failed.followUps()).extracting(FollowUpRow::failed).containsExactly(true);
    assertThat(ai.errorShown().get()).isFalse();
  }

  @Test
  void whileTypingDigitsAndArrowsReachTheFieldAndEscLeavesItBeforeEndingTheRound() {
    start(true, MEMORY, LISTS);
    press("Space");
    press("1");
    ai.draft().set("Why");

    List<Boolean> handled =
        List.of(
            shell.press("2", true),
            shell.press("Space", true),
            shell.press("Left", true),
            shell.press("Right", true));
    boolean typingEsc = shell.press("Esc", true);
    Chat left = chat();
    boolean confirmingAfterTypingEsc = round.confirming().get();
    press("Esc");

    assertThat(handled).containsExactly(false, false, false, false);
    assertThat(List.of(typingEsc, left.focused(), confirmingAfterTypingEsc))
        .containsExactly(true, false, false);
    assertThat(List.of(round.confirming().get(), requests.isEmpty(), round.position().get()))
        .containsExactly(true, true, "Card 1 of 2");
  }

  @Test
  void inAnEmptyChatFieldSpaceAndArrowsMoveThroughTheRoundAndLeaveTheField() {
    start(true, MEMORY, LISTS);
    press("Space");
    press("1");
    boolean right = shell.press("Right", true);
    Chat afterRight = chat();
    String secondCard = round.position().get();
    press("Space");
    press("1");
    boolean left = shell.press("Left", true);
    String firstCard = round.position().get();
    press("1");

    boolean space = shell.press("Space", true);

    assertThat(List.of(right, left, space)).containsExactly(true, true, true);
    assertThat(List.of(secondCard, firstCard, round.position().get()))
        .containsExactly("Card 2 of 2", "Card 1 of 2", "Card 2 of 2");
    assertThat(List.of(afterRight.focused(), chat().focused())).containsExactly(false, false);
    assertThat(requests).isEmpty();
  }

  @Test
  void typingInTheChatGlidesBackToIt() {
    start(true, MEMORY);
    press("Space");
    press("1");
    int opened = ai.landings(AiAction.ASK).get();

    ai.typedInChat();

    assertThat(List.of(opened, ai.landings(AiAction.ASK).get())).containsExactly(1, 2);
  }

  @Test
  void theOverlayListsTheAiKeys() {
    start(true, MEMORY);
    shell.openOverlay();

    assertThat(shell.overlayHints().getValue())
        .extracting(ShortcutHint::keys, ShortcutHint::label)
        .contains(
            tuple(List.of("0"), "Collapse or expand the AI panel"),
            tuple(List.of("1"), "Ask"),
            tuple(List.of("2"), "Translate"),
            tuple(List.of("3"), "Mnemonic"),
            tuple(List.of("4"), "Condense"),
            tuple(List.of("Shift+2"), "Switch the language of the Translation"),
            tuple(List.of("T"), "Next tab"),
            tuple(List.of("X"), "Cancel the AI requests"),
            tuple(List.of("Enter"), "Send the Follow-up"));
  }

  @Test
  void fiveStartsAndStopsARecordingBeforeTheRevealInTheHintStepAndAfterItWithoutRevealing() {
    startWithHints(MEMORY);
    List<Voice> seen = new ArrayList<>();
    for (int step = 0; step < 3; step++) {
      press("5");
      seen.add(voice());
      press("5");
      seen.add(voice());
      answerRequests();
      press("Space");
    }

    assertThat(seen)
        .extracting(Voice::recording, Voice::status, Voice::shown)
        .containsExactly(
            tuple(true, "Recording… 0:00", false),
            tuple(false, "Working…", false),
            tuple(true, "Recording… 0:00", true),
            tuple(false, "Working…", true),
            tuple(true, "Recording… 0:00", true),
            tuple(false, "Working…", true));
    assertThat(demoModel.recordings).extracting(Recorded::card).containsOnly(MEMORY).hasSize(3);
  }

  @Test
  void withARealProviderFiveShowsTheNotImplementedToastInPlaceOfRecordingUntilDismissed() {
    sessionModel.realProvider = true;
    start(false, MEMORY);
    press("5");
    VoiceToast english = voiceToast();
    shell.selectLanguage(Language.POLISH);
    VoiceToast polish = voiceToast();
    ai.dismissVoiceAnswerToast();

    assertThat(List.of(english, polish, voiceToast()))
        .extracting(VoiceToast::shown, VoiceToast::text, VoiceToast::recording)
        .containsExactly(
            tuple(true, "Voice answer is not implemented yet.", false),
            tuple(true, "Odpowiedź głosowa nie jest jeszcze gotowa.", false),
            tuple(false, "Odpowiedź głosowa nie jest jeszcze gotowa.", false));
    assertThat(sessionModel.recordings).extracting(Recorded::card).isEmpty();
  }

  @Test
  void theDemoSessionRecordsWhatARealProviderWouldToast() {
    sessionModel.realProvider = true;
    start(true, MEMORY);
    press("5");
    VoiceToast recording = voiceToast();
    press("5");
    answerRequests();

    assertThat(List.of(recording))
        .extracting(VoiceToast::shown, VoiceToast::recording)
        .containsExactly(tuple(false, true));
    assertThat(demoModel.recordings).extracting(Recorded::card).containsExactly(MEMORY);
  }

  @Test
  void theStatusLineTicksWhileRecordingAndTheModelGetsTheRecordingWithItsLength() {
    start(true, MEMORY);
    press("5");
    now = now.plusSeconds(7);
    ai.tick();
    String seven = voice().status();
    now = now.plusSeconds(65);
    ai.tick();
    String seventyTwo = voice().status();

    press("5");
    answerRequests();

    assertThat(List.of(seven, seventyTwo)).containsExactly("Recording… 0:07", "Recording… 1:12");
    assertThat(demoModel.recordings)
        .extracting(Recorded::card, Recorded::length)
        .containsExactly(tuple(MEMORY, Duration.ofSeconds(72)));
  }

  @Test
  void theButtonRecordsThenThePanelLoadsThenTheButtonShowsTheScore() {
    start(true, MEMORY);
    press("Space");
    press("5");
    Voice recording = voice();
    press("5");
    Voice evaluating = voice();

    answerRequests();

    assertThat(List.of(recording, evaluating, voice()))
        .extracting(Voice::recording, Voice::loading, Voice::panelStatus, Voice::status)
        .containsExactly(
            tuple(true, false, "", "Recording… 0:00"),
            tuple(false, true, "Working…", "Working…"),
            tuple(false, false, "", "100 %"));
  }

  @Test
  void theEvaluationShowsBeforeTheRevealAndEveryLandingOnTheShownCardIsGlidedTo() {
    startWithHints(MEMORY);
    press("5");
    press("5");
    answerRequests();
    Voice question = voice();
    press("Space");
    Voice hint = voice();
    press("Space");
    Voice answer = voice();
    int landingsBeforeTheReveal = ai.landings(AiAction.VOICE_ANSWER).get();

    press("5");
    press("5");
    answerRequests();

    assertThat(List.of(question, hint, answer, voice()))
        .extracting(Voice::shown, Voice::row)
        .containsExactly(
            tuple(true, FIRST_EVALUATION),
            tuple(true, FIRST_EVALUATION),
            tuple(true, FIRST_EVALUATION),
            tuple(
                true,
                new EvaluationRow(
                    "Partly correct",
                    "warning",
                    "60 %",
                    "Feedback 2 on What is the heap?",
                    "Heard 2")));
    assertThat(List.of(landingsBeforeTheReveal, ai.landings(AiAction.VOICE_ANSWER).get()))
        .containsExactly(1, 2);
  }

  @Test
  void leavingTheCardWhileRecordingSendsTheRecordingForThatCard() {
    start(true, MEMORY, LISTS);
    press("5");
    now = now.plusSeconds(4);
    press("Space");
    press("Space");
    Voice otherCard = voice();

    answerRequests();
    press("Left");

    assertThat(demoModel.recordings)
        .extracting(Recorded::card, Recorded::length)
        .containsExactly(tuple(MEMORY, Duration.ofSeconds(4)));
    assertThat(List.of(otherCard, voice()))
        .extracting(Voice::recording, Voice::shown, Voice::status)
        .containsExactly(tuple(false, false, ""), tuple(false, true, "100 %"));
  }

  @Test
  void theEvaluationIsKeptPerCardAcrossLeftAndAgainAndANewRecordingReplacesIt() {
    start(true, MEMORY, LISTS);
    press("Space");
    press("5");
    press("5");
    answerRequests();
    press("Space");
    press("Space");
    Voice otherCard = voice();
    press("Left");
    Voice back = voice();
    press("Space");
    press("Space");
    press("Space");
    summary.again();
    press("Space");
    Voice again = voice();

    press("5");
    press("5");
    answerRequests();

    assertThat(List.of(otherCard, back, again, voice()))
        .extracting(Voice::shown, voice -> voice.row().verdict())
        .containsExactly(
            tuple(false, ""),
            tuple(true, "Correct"),
            tuple(true, "Correct"),
            tuple(true, "Partly correct"));
  }

  @Test
  void fiveCannotStartARecordingWhileTheCardsEvaluationIsPending() {
    start(true, MEMORY);
    press("Space");
    press("5");
    press("5");

    press("5");

    assertThat(List.of(voice().recording(), voice().disabled(), requests.size()))
        .containsExactly(false, true, 1);
  }

  @Test
  void withNoModelVoiceAnswerIsDisabledAndFiveRecordsNothing() {
    start(false, MEMORY);
    press("Space");

    press("5");

    assertThat(List.of(voice().disabled(), voice().recording(), requests.isEmpty()))
        .containsExactly(true, false, true);
  }

  @Test
  void fiveTypesInTheChatFieldAndDoesNotRecord() {
    start(true, MEMORY);
    press("Space");
    press("1");

    typing("5");

    assertThat(voice().recording()).isFalse();
  }

  @Test
  void aFailedEvaluationShowsItsErrorAndTheRetryResendsTheSameRecording() {
    demoModel.failing = true;
    start(true, MEMORY);
    press("Space");
    press("5");
    now = now.plusSeconds(3);
    press("5");
    answerRequests();
    Panel failed = panel();

    demoModel.failing = false;
    ai.retry();
    answerRequests();

    assertThat(List.of(failed, panel()))
        .extracting(Panel::error, Panel::loading)
        .containsExactly(tuple("Voice answer failed.", false), tuple("", false));
    assertThat(demoModel.recordings)
        .extracting(Recorded::length)
        .containsExactly(Duration.ofSeconds(3), Duration.ofSeconds(3));
    assertThat(voice().row().verdict()).isEqualTo("Partly correct");
  }

  @Test
  void theCancelButtonShowsOnlyWhileTheShownCardHasAPendingRequestOrARecording() {
    start(true, MEMORY, LISTS);
    press("Space");
    boolean idle = ai.cancelShown().get();
    press("3");
    boolean pending = ai.cancelShown().get();
    press("Space");
    boolean otherCard = ai.cancelShown().get();
    press("5");
    boolean recording = ai.cancelShown().get();
    press("5");
    answerRequests();

    assertThat(List.of(idle, pending, otherCard, recording, ai.cancelShown().get()))
        .containsExactly(false, true, false, true, false);
  }

  @Test
  void xCancelsEveryPendingRequestOfTheShownCardAndItsActionsAreUsableAgain() {
    start(true, MEMORY);
    press("Space");
    press("1");
    type("Why?");
    press("2");
    press("3");
    press("4");
    Panel asking = panel();

    press("X");
    Panel cancelled = panel();
    answerRequests();

    assertThat(List.of(asking, cancelled, panel()))
        .extracting(
            Panel::loading,
            Panel::status,
            Panel::mnemonicStatus,
            Panel::mnemonicDisabled,
            Panel::condenseDisabled,
            Panel::mnemonic,
            Panel::error)
        .containsExactly(
            tuple(true, "Working…", "Working…", true, true, "", ""),
            tuple(false, "", "", false, false, "", ""),
            tuple(false, "", "", false, false, "", ""));
    assertThat(List.of(ai.cancelShown().get(), ai.sendDisabled().get(), tabs().tabs().isEmpty()))
        .containsExactly(false, false, true);
    assertThat(ai.landings(AiAction.MNEMONIC).get()).isZero();
  }

  @Test
  void aRequestOnAnotherCardStillLandsAfterACancel() {
    start(true, MEMORY, LISTS);
    press("Space");
    press("3");
    press("Space");
    press("Space");
    press("3");

    press("X");
    answerRequests();
    String otherCard = panel().mnemonic();
    press("Left");

    assertThat(List.of(otherCard, panel().mnemonic()))
        .containsExactly("", "Mnemonic of What is the heap?");
  }

  @Test
  void xDiscardsARunningRecordingWithoutAModelCall() {
    start(true, MEMORY);
    press("Space");
    press("5");
    now = now.plusSeconds(3);

    press("X");
    answerRequests();

    assertThat(List.of(voice()))
        .extracting(Voice::recording, Voice::loading, Voice::status, Voice::disabled, Voice::shown)
        .containsExactly(tuple(false, false, "", false, false));
    assertThat(demoModel.recordings).extracting(Recorded::length).isEmpty();
  }

  @Test
  void aReplyOrAFailureArrivingAfterACancelLandsNowhere() {
    start(true, MEMORY);
    press("Space");
    holdingReplies = true;
    press("3");
    answerRequests();
    press("X");
    releaseReplies();
    Panel lateReply = panel();
    demoModel.failing = true;
    press("3");
    answerRequests();
    press("X");
    releaseReplies();

    assertThat(List.of(lateReply, panel()))
        .extracting(Panel::loading, Panel::mnemonicStatus, Panel::mnemonic, Panel::error)
        .containsExactly(tuple(false, "", "", ""), tuple(false, "", "", ""));
    assertThat(List.of(demoModel.mnemonics, ai.landings(AiAction.MNEMONIC).get()))
        .containsExactly(2, 0);
  }

  @Test
  void aCancelledFollowUpLeavesTheChatAndItsQuestionGoesBackIntoAnEmptyField() {
    start(true, MEMORY);
    press("Space");
    press("1");
    type("Why?");
    press("X");
    Chat emptyField = chat();
    typing("Enter");
    ai.draft().set("And how?");

    press("X");
    answerRequests();

    assertThat(List.of(emptyField, chat()))
        .extracting(chat -> chat.followUps().size(), Chat::loading, Chat::draft)
        .containsExactly(tuple(0, false, "Why?"), tuple(0, false, "And how?"));
  }

  @Test
  void aCancelledRetryLeavesTheFollowUpFailedAsBefore() {
    demoModel.failing = true;
    start(true, MEMORY);
    press("Space");
    press("1");
    type("Why?");
    answerRequests();
    demoModel.failing = false;
    ai.retryFollowUp(0);

    press("X");
    answerRequests();

    assertThat(chat().followUps())
        .extracting(FollowUpRow::question, FollowUpRow::reply, FollowUpRow::error)
        .containsExactly(tuple("Why?", "", "The Model is down."));
  }

  @Test
  void aCancelledEvaluationKeepsTheEarlierOne() {
    start(true, MEMORY);
    press("Space");
    press("5");
    press("5");
    answerRequests();
    press("5");
    press("5");

    press("X");
    answerRequests();

    assertThat(List.of(voice()))
        .extracting(Voice::loading, Voice::status, Voice::shown, voice -> voice.row().verdict())
        .containsExactly(tuple(false, "100 %", true, "Correct"));
    assertThat(demoModel.recordings).extracting(Recorded::card).containsExactly(MEMORY);
  }

  @Test
  void xDoesNothingWithNothingToCancelAndTypesInTheChatField() {
    start(true, MEMORY);
    press("Space");
    boolean idle = shell.press("X", false);
    press("3");
    press("1");

    boolean typed = shell.press("X", true);

    assertThat(List.of(idle, typed, ai.loading().get())).containsExactly(false, false, true);
  }

  private void inBackground(Runnable task) {
    if (!threaded) {
      requests.add(task);
      return;
    }
    Thread.ofVirtual()
        .start(() -> {
          task.run();
          threadReturned.countDown();
        });
  }

  private void onUiThread(Runnable task) {
    if (threaded) {
      return;
    }
    if (holdingReplies) {
      heldReplies.add(task);
    } else {
      task.run();
    }
  }

  private void releaseReplies() {
    List<Runnable> waiting = List.copyOf(heldReplies);
    heldReplies.clear();
    waiting.forEach(Runnable::run);
  }

  private void start(boolean demo, Card... cards) {
    shell.open(Screen.SESSION_SETUP);
    round.start(() -> new Round(Mode.REVIEW, List.of(cards)), false, 4, demo);
  }

  private void startWithHints(Card... cards) {
    shell.open(Screen.SESSION_SETUP);
    round.start(() -> new Round(Mode.REVIEW, List.of(cards)), true, 2, true);
  }

  private void press(String keys) {
    shell.press(keys, false);
  }

  private void type(String question) {
    ai.draft().set(question);
    typing("Enter");
  }

  private void typing(String keys) {
    shell.press(keys, true);
  }

  private void answerRequests() {
    List<Runnable> waiting = List.copyOf(requests);
    requests.clear();
    waiting.forEach(Runnable::run);
  }

  private Panel panel() {
    return new Panel(
        ai.expanded().get(),
        ai.status().get(),
        ai.disconnectedMessageShown().get(),
        ai.loading().get(),
        ai.disabled(AiAction.ASK).get(),
        ai.disabled(AiAction.MNEMONIC).get(),
        ai.disabled(AiAction.CONDENSE).get(),
        ai.actionStatus(AiAction.MNEMONIC).get(),
        ai.mnemonicShown().get() ? ai.mnemonic().get() : "",
        ai.errorShown().get() ? ai.errorText().get() : "",
        ai.errorCause().get(),
        ai.errorDetail().get());
  }

  private Chat chat() {
    return new Chat(
        ai.chatShown().get(),
        ai.chatFocused().get(),
        ai.followUps().get(),
        ai.loading().get(),
        ai.draft().get(),
        ai.followUpFailedText().get());
  }

  private Voice voice() {
    return new Voice(
        ai.recording().get(),
        ai.loading().get(),
        ai.status().get(),
        ai.actionStatus(AiAction.VOICE_ANSWER).get(),
        ai.disabled(AiAction.VOICE_ANSWER).get(),
        ai.evaluationShown().get(),
        ai.evaluation().get());
  }

  private record Voice(
      boolean recording,
      boolean loading,
      String panelStatus,
      String status,
      boolean disabled,
      boolean shown,
      EvaluationRow row) {}

  private VoiceToast voiceToast() {
    return new VoiceToast(
        ai.voiceAnswerToastShown().get(), ai.voiceAnswerToastText().get(), ai.recording().get());
  }

  private record VoiceToast(boolean shown, String text, boolean recording) {}

  private record Recorded(Card card, Duration length) {}

  private record Chat(
      boolean shown,
      boolean focused,
      List<FollowUpRow> followUps,
      boolean loading,
      String draft,
      String error) {}

  private record Asked(String question, List<FollowUp> earlier) {}

  private Tabs tabs() {
    return new Tabs(ai.tabs().get(), ai.selectedTab().get(), ai.tabReply().get());
  }

  private record Tabs(List<AnswerTab> tabs, AnswerTab selected, String reply) {}

  private record Panel(
      boolean expanded,
      String status,
      boolean message,
      boolean loading,
      boolean askDisabled,
      boolean mnemonicDisabled,
      boolean condenseDisabled,
      String mnemonicStatus,
      String mnemonic,
      String error,
      String errorCause,
      String errorDetail) {}

  private static final class StubModel implements Model {

    private final boolean connected;
    private boolean realProvider;
    private boolean failing;
    private @Nullable ModelException failure;
    private boolean blocking;
    private volatile boolean interrupted;
    private final CountDownLatch called = new CountDownLatch(1);
    private int mnemonics;
    private int condenses;
    private final List<Locale> translations = new ArrayList<>();
    private final List<Asked> followUps = new ArrayList<>();
    private static final List<Verdict> VERDICTS =
        List.of(Verdict.CORRECT, Verdict.PARTLY_CORRECT, Verdict.INCORRECT);

    private final List<Recorded> recordings = new ArrayList<>();

    private StubModel(boolean connected) {
      this.connected = connected;
    }

    @Override
    public boolean connected() {
      return connected || realProvider;
    }

    @Override
    public boolean evaluatesVoiceAnswers() {
      return !realProvider;
    }

    @Override
    public String mnemonic(Card card) throws ModelException {
      mnemonics++;
      if (blocking) {
        called.countDown();
        try {
          new CountDownLatch(1).await();
        } catch (InterruptedException e) {
          interrupted = true;
          Thread.currentThread().interrupt();
          throw new ModelException("Cancelled");
        }
      }
      if (failing) {
        throw new ModelException("The Model is down.");
      }
      if (failure != null) {
        throw failure;
      }
      return "Mnemonic of " + card.question();
    }

    @Override
    public String condense(Card card) {
      condenses++;
      return "Condensed " + card.question();
    }

    @Override
    public String translate(Card card, Locale target) {
      translations.add(target);
      return card.question() + " in " + target.getLanguage();
    }

    @Override
    public String followUp(Card card, List<FollowUp> earlier, String question)
        throws ModelException {
      followUps.add(new Asked(question, earlier));
      if (failing) {
        throw new ModelException("The Model is down.");
      }
      return "Reply to " + question;
    }

    @Override
    public VoiceEvaluation evaluateVoiceAnswer(Card card, Recording recording)
        throws ModelException {
      recordings.add(new Recorded(card, recording.length()));
      if (failing) {
        throw new ModelException("The Model is down.");
      }
      int count = recordings.size();
      return new VoiceEvaluation(
          VERDICTS.get((count - 1) % VERDICTS.size()),
          140 - 40 * count,
          "Feedback " + count + " on " + card.question(),
          "Heard " + count);
    }
  }
}
