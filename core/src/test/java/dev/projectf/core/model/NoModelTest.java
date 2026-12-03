package dev.projectf.core.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.projectf.core.library.Card;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import org.junit.jupiter.api.Test;

final class NoModelTest {

  private final Model model = Model.none();
  private final Card card = new Card("What is Java?", "A language.", "Java", List.of());

  @Test
  void isNotConnected() {
    assertThat(model.connected()).isFalse();
  }

  @Test
  void failsEveryAiActionSayingNoModelIsConnected() {
    assertThatThrownBy(() -> model.condense(card))
        .isInstanceOf(ModelException.class)
        .hasMessage("No Model is connected.");
    assertThatThrownBy(() -> model.translate(card, Locale.ENGLISH))
        .isInstanceOf(ModelException.class)
        .hasMessage("No Model is connected.");
    assertThatThrownBy(() -> model.mnemonic(card))
        .isInstanceOf(ModelException.class)
        .hasMessage("No Model is connected.");
    assertThatThrownBy(() -> model.followUp(card, List.of(), "Why?"))
        .isInstanceOf(ModelException.class)
        .hasMessage("No Model is connected.");
    assertThatThrownBy(() -> model.evaluateVoiceAnswer(card, new Recording(Duration.ofSeconds(2))))
        .isInstanceOf(ModelException.class)
        .hasMessage("No Model is connected.");
  }
}
