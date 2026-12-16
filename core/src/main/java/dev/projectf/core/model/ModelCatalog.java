package dev.projectf.core.model;

import java.util.List;

/// The names of the Models a Provider offers; asking spends no tokens.
public interface ModelCatalog {

  List<String> models() throws ModelException;
}
