package dev.projectf.viewmodel.shell;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import dev.projectf.core.library.Card;
import dev.projectf.core.model.FollowUp;
import dev.projectf.core.model.Model;
import dev.projectf.core.model.ModelException;
import dev.projectf.core.round.Mode;
import dev.projectf.core.round.Round;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.junit.jupiter.api.Test;

final class AiPanelViewModelTest {

  private static final Card MEMORY =
      new Card("What is the heap?", "Shared memory", "Memory", List.of("Java", "JVM"));
  private static final Card LISTS =
      new Card("What is a list?", "An ordered collection", "Collections", List.of("Java"));

  private final ShellViewModel shell =
      new ShellViewModel(Locale.ENGLISH, () -> ColourMode.LIGHT, () -> {});
  private final RoundSummaryViewModel summary =
      new RoundSummaryViewModel(shell, () -> Instant.EPOCH);
  private final List<Runnable> requests = new ArrayList<>();
  private final StubModel sessionModel = new StubModel(false);
  private final StubModel demoModel = new StubModel(true);
  private final AiPanelViewModel ai =
      new AiPanelViewModel(shell, sessionModel, demoModel, Runnable::run, requests::add);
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
        .extracting(Panel::error, Panel::errorDetail, Panel::loading, Panel::mnemonic)
        .containsExactly(
            tuple("Mnemonic failed: the Model did not answer.", "The Model is down.", false, ""),
            tuple("", "", false, ""),
            tuple("Mnemonic failed: the Model did not answer.", "The Model is down.", false, ""),
            tuple("", "", true, ""),
            tuple("", "", false, "Mnemonic of What is the heap?"));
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
  void theTranslationTargetIsTheLanguageTheUiIsNotIn() {
    start(true, MEMORY);
    press("Space");
    boolean englishUi = ai.translationIntoPolish().get();
    press("Ctrl+L");
    boolean polishUi = ai.translationIntoPolish().get();

    press("2");
    answerRequests();

    assertThat(List.of(englishUi, polishUi)).containsExactly(true, false);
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

    assertThat(List.of(switched, afterUiChange)).containsExactly(false, false);
    assertThat(asked).isZero();
    assertThat(demoModel.translations).extracting(Locale::getLanguage).containsExactly("en");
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
                "What is the heap? in pl"));
    assertThat(ai.landings(AiAction.TRANSLATE).get()).isEqualTo(1);
  }

  @Test
  void aSecondTargetAsksAgainWhileTheFirstTranslationStaysKept() {
    start(true, MEMORY);
    press("Space");
    press("2");
    answerRequests();
    press("Shift+2");
    Tabs english = tabs();
    String englishStatus = ai.actionStatus(AiAction.TRANSLATE).get();
    press("2");
    answerRequests();
    Tabs englishLanded = tabs();
    press("Shift+2");
    Tabs polishAgain = tabs();
    ai.select(AnswerTab.ANSWER);

    press("2");

    assertThat(List.of(english, englishLanded, polishAgain, tabs()))
        .extracting(Tabs::tabs, Tabs::selected, Tabs::reply)
        .containsExactly(
            tuple(List.of(), AnswerTab.ANSWER, ""),
            tuple(
                List.of(AnswerTab.ANSWER, AnswerTab.TRANSLATION),
                AnswerTab.TRANSLATION,
                "What is the heap? in en"),
            tuple(
                List.of(AnswerTab.ANSWER, AnswerTab.TRANSLATION),
                AnswerTab.TRANSLATION,
                "What is the heap? in pl"),
            tuple(
                List.of(AnswerTab.ANSWER, AnswerTab.TRANSLATION),
                AnswerTab.TRANSLATION,
                "What is the heap? in pl"));
    assertThat(englishStatus).isEmpty();
    assertThat(demoModel.translations).extracting(Locale::getLanguage).containsExactly("pl", "en");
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
            tuple(List.of("Shift+2"), "Switch the language of the Translation"));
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
        ai.errorDetail().get());
  }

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
      String errorDetail) {}

  private static final class StubModel implements Model {

    private final boolean connected;
    private boolean failing;
    private int mnemonics;
    private int condenses;
    private final List<Locale> translations = new ArrayList<>();

    private StubModel(boolean connected) {
      this.connected = connected;
    }

    @Override
    public boolean connected() {
      return connected;
    }

    @Override
    public String mnemonic(Card card) throws ModelException {
      mnemonics++;
      if (failing) {
        throw new ModelException("The Model is down.");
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
    public String followUp(Card card, List<FollowUp> earlier, String question) {
      throw new UnsupportedOperationException();
    }
  }
}
