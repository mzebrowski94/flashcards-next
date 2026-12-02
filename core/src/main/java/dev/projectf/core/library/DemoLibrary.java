package dev.projectf.core.library;

import java.nio.file.Path;

/// The demo Library bundled with the app, which a Demo session opens like any Library folder.
public interface DemoLibrary {

  /// The demo Library read from the app's own resources.
  static DemoLibrary bundled() {
    return new BundledDemoLibrary();
  }

  /// Copies the demo Library into a fresh temporary folder, deleted when the app exits.
  ///
  /// @return the folder to scan
  /// @throws java.io.UncheckedIOException when the folder cannot be written
  Path copy();
}
