package dev.projectf.core.model;

public record VoiceEvaluation(Verdict verdict, int score, String feedback, String transcript) {}
