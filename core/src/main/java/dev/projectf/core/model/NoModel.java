package dev.projectf.core.model;

import dev.projectf.core.library.Card;
import java.util.List;
import java.util.Locale;

final class NoModel implements Model {

  private static final String NOT_CONNECTED = "No Model is connected.";

  @Override
  public boolean connected() {
    return false;
  }

  @Override
  public String condense(Card card) throws ModelException {
    throw new ModelException(NOT_CONNECTED);
  }

  @Override
  public String translate(Card card, Locale target) throws ModelException {
    throw new ModelException(NOT_CONNECTED);
  }

  @Override
  public String mnemonic(Card card) throws ModelException {
    throw new ModelException(NOT_CONNECTED);
  }

  @Override
  public String followUp(Card card, List<FollowUp> earlier, String question) throws ModelException {
    throw new ModelException(NOT_CONNECTED);
  }

  @Override
  public VoiceEvaluation evaluateVoiceAnswer(Card card, Recording recording) throws ModelException {
    throw new ModelException(NOT_CONNECTED);
  }
}
