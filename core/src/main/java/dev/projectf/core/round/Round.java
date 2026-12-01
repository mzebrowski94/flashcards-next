package dev.projectf.core.round;

import dev.projectf.core.library.Card;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.random.RandomGenerator;

public record Round(Mode mode, List<Card> cards) {

  public Round {
    cards = List.copyOf(cards);
  }

  public static Round review(List<Card> cards, boolean shuffled, RandomGenerator random) {
    List<Card> order = new ArrayList<>(cards);
    if (shuffled) {
      Collections.shuffle(order, random);
    }
    return new Round(Mode.REVIEW, order);
  }

  public static Round quiz(List<Card> cards, int count, RandomGenerator random) {
    List<Card> pool = new ArrayList<>(cards);
    Collections.shuffle(pool, random);
    return new Round(Mode.QUIZ, pool.subList(0, Math.min(count, pool.size())));
  }
}
