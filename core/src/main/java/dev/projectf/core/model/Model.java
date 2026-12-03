package dev.projectf.core.model;

import dev.projectf.core.library.Card;
import java.time.Duration;
import java.util.List;
import java.util.Locale;

/// The language model the app talks to, one blocking method per AI action.
///
/// Every method blocks until the Model replies, so callers run it off the UI thread. Calls for
/// different Cards and AI actions may run at the same time. Every reply is Markdown text.
public interface Model {

  /// The Model of an app with no Model connection: not connected, and every call fails.
  static Model none() {
    return new NoModel();
  }

  /// The mock Model, which answers every call after 1.5 seconds with a canned or templated reply.
  static Model mock() {
    return mock(Duration.ofMillis(1500));
  }

  /// The mock Model, which answers every call after the given delay.
  ///
  /// It has canned replies for the Cards of the demo Library, matched by Deck and question, and a
  /// templated reply naming the AI action for any other Card. A Follow-up whose question contains
  /// "fail" fails. A Voice answer gets the demo Card's canned Evaluation, or a Partly correct one
  /// at 50 % for any other Card.
  static Model mock(Duration delay) {
    return new MockModel(delay);
  }

  /// The Model the configuration names: the mock Model for `mock`, no Model for `none`.
  static Model of(ModelConfig config) {
    return switch (config.provider()) {
      case NONE -> none();
      case MOCK -> mock();
    };
  }

  /// Whether a Model is connected; when not, every call fails.
  boolean connected();

  /// The Card's answer shortened to its key points: the Condensed answer.
  ///
  /// @param card the Card, with its question, Markdown answer, Deck and Category path
  /// @return the Condensed answer in Markdown
  /// @throws ModelException when the Model cannot reply
  String condense(Card card) throws ModelException;

  /// The Card's answer in the target language: the Translation.
  ///
  /// @param card the Card, with its question, Markdown answer, Deck and Category path
  /// @param target the language to translate the answer into, Polish or English
  /// @return the Translation in Markdown
  /// @throws ModelException when the Model cannot reply
  String translate(Card card, Locale target) throws ModelException;

  /// A short memory aid for the Card: the Mnemonic.
  ///
  /// @param card the Card, with its question, Markdown answer, Deck and Category path
  /// @return the Mnemonic, a few lines of Markdown
  /// @throws ModelException when the Model cannot reply
  String mnemonic(Card card) throws ModelException;

  /// The Model's reply to a new Follow-up question about the Card.
  ///
  /// @param card the Card, with its question, Markdown answer, Deck and Category path
  /// @param earlier the Follow-ups already asked on this Card, oldest first; empty for the first
  /// @param question the user's new question
  /// @return the reply in Markdown
  /// @throws ModelException when the Model cannot reply
  String followUp(Card card, List<FollowUp> earlier, String question) throws ModelException;

  /// The Model's Evaluation of the user's spoken answer to the Card's question.
  ///
  /// @param card the Card, with its question, Markdown answer, Deck and Category path
  /// @param recording the Voice answer as recorded
  /// @return the verdict, score, feedback and transcript
  /// @throws ModelException when the Model cannot reply
  VoiceEvaluation evaluateVoiceAnswer(Card card, Recording recording) throws ModelException;
}
