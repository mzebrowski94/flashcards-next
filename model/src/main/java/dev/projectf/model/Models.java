package dev.projectf.model;

import dev.projectf.core.model.CredentialStore;
import dev.projectf.core.model.MissingKeyException;
import dev.projectf.core.model.Model;
import dev.projectf.core.model.ModelCatalog;
import dev.projectf.core.model.ModelConfig;
import dev.projectf.core.model.ModelException;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import org.jspecify.annotations.Nullable;

public final class Models {

  private final CredentialStore store;
  private final Function<String, @Nullable String> environment;

  public Models(CredentialStore store, Function<String, @Nullable String> environment) {
    this.store = store;
    this.environment = environment;
  }

  public Model of(ModelConfig config) throws MissingKeyException {
    return switch (config.provider()) {
      case NONE -> Model.none();
      case OLLAMA -> new ProviderModel(ChatModels.ollama(config), config);
      case ANTHROPIC ->
          new ProviderModel(
              ChatModels.anthropic(
                  config,
                  key(ModelConfig.Provider.ANTHROPIC)
                      .orElseThrow(() -> new MissingKeyException(ModelConfig.Provider.ANTHROPIC))),
              config);
      case OPENAI_COMPATIBLE ->
          new ProviderModel(
              ChatModels.openAiCompatible(
                  config, key(ModelConfig.Provider.OPENAI_COMPATIBLE).orElse(null)),
              config);
      case MOCK -> Model.mock();
    };
  }

  public ModelCatalog catalog(ModelConfig config, @Nullable String typedKey) {
    Optional<String> key =
        Optional.ofNullable(typedKey)
            .filter(typed -> !typed.isBlank())
            .or(() -> key(config.provider()));
    return switch (config.provider()) {
      case NONE, MOCK -> List::of;
      case OLLAMA -> ProviderModel.catalog(ChatModels.openAiCatalog(config, null), config);
      case OPENAI_COMPATIBLE ->
          ProviderModel.catalog(ChatModels.openAiCatalog(config, key.orElse(null)), config);
      case ANTHROPIC ->
          key.map(found ->
                  ProviderModel.catalog(ChatModels.anthropicCatalog(config, found), config))
              .orElseGet(() ->
                  () -> {
                    throw new ModelException(
                        "No key stored and "
                            + ModelConfig.Provider.ANTHROPIC.keyVariable()
                            + " is not set");
                  });
    };
  }

  private Optional<String> key(ModelConfig.Provider provider) {
    return store
        .read(provider)
        .filter(key -> !key.isBlank())
        .or(() -> Optional.ofNullable(environment.apply(provider.keyVariable())))
        .filter(key -> !key.isBlank());
  }
}
