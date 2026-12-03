package dev.projectf.core.model;

record CannedReplies(
    String deck,
    String question,
    String condensed,
    String mnemonic,
    String polish,
    VoiceEvaluation evaluation) {}
