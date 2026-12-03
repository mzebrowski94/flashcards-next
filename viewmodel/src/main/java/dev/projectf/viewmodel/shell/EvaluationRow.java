package dev.projectf.viewmodel.shell;

public record EvaluationRow(
    String verdict, String tone, String score, String feedback, String transcript) {

  static final EvaluationRow NONE = new EvaluationRow("", "", "", "", "");
}
