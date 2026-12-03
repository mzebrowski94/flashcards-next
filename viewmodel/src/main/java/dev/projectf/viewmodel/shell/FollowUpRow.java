package dev.projectf.viewmodel.shell;

public record FollowUpRow(String question, String reply, String error) {

  public boolean pending() {
    return reply.isEmpty() && error.isEmpty();
  }

  public boolean failed() {
    return !error.isEmpty();
  }
}
