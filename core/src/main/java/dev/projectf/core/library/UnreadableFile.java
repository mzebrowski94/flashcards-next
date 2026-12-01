package dev.projectf.core.library;

import java.nio.file.Path;

public record UnreadableFile(Path path, String reason) {}
