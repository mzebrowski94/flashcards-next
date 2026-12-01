package dev.projectf.ui.shell;

import atlantafx.base.theme.Styles;
import dev.projectf.viewmodel.shell.ColourMode;
import dev.projectf.viewmodel.shell.Language;
import dev.projectf.viewmodel.shell.Screen;
import dev.projectf.viewmodel.shell.ShellViewModel;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import javafx.beans.binding.Bindings;
import javafx.beans.value.ObservableStringValue;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.effect.ColorAdjust;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.javafx.FontIcon;
import org.kordamp.ikonli.material2.Material2OutlinedAL;
import org.kordamp.ikonli.material2.Material2OutlinedMZ;

public final class ShellView {

  private static final double INACTIVE_FLAG_SATURATION = -0.8;

  private final BorderPane root = new BorderPane();

  public ShellView(ShellViewModel viewModel) {
    root.setTop(topBar(viewModel));
    Map<Screen, Node> screens = new EnumMap<>(Screen.class);
    for (Screen screen : Screen.values()) {
      screens.put(screen, placeholder());
    }
    root.centerProperty()
        .bind(
            Bindings.createObjectBinding(
                () -> Objects.requireNonNull(screens.get(viewModel.screenProperty().get())),
                viewModel.screenProperty()));
  }

  public Parent root() {
    return root;
  }

  private static Node topBar(ShellViewModel viewModel) {
    Button back = new Button(null, icon(Material2OutlinedAL.ARROW_BACK, "icon-22"));
    back.setId("back");
    back.getStyleClass().addAll(Styles.BUTTON_ICON, Styles.FLAT);
    back.visibleProperty().bind(viewModel.backVisible());
    back.managedProperty().bind(back.visibleProperty());
    back.setTooltip(tooltip(viewModel.backText()));
    back.setOnAction(event -> viewModel.back());
    Label appName = new Label();
    appName.setId("app-name");
    appName.getStyleClass().add("app-name");
    appName.textProperty().bind(viewModel.appName());
    HBox left = new HBox(8, back, appName);
    left.setAlignment(Pos.CENTER_LEFT);

    Button help = new Button(null, icon(Material2OutlinedAL.HELP_OUTLINE, "icon-22"));
    help.setId("help");
    help.getStyleClass().addAll(Styles.BUTTON_ICON, Styles.FLAT);
    help.setTooltip(tooltip(viewModel.helpText()));
    HBox right =
        new HBox(
            10,
            help,
            divider(),
            modeToggle(viewModel, ColourMode.LIGHT),
            modeToggle(viewModel, ColourMode.DARK),
            divider(),
            languageToggle(viewModel, Language.POLISH),
            languageToggle(viewModel, Language.ENGLISH));
    right.setAlignment(Pos.CENTER_RIGHT);

    Region spacer = new Region();
    HBox.setHgrow(spacer, Priority.ALWAYS);
    HBox row = new HBox(left, spacer, right);
    row.setAlignment(Pos.CENTER);
    Label title = new Label();
    title.setId("screen-title");
    title.getStyleClass().add("screen-title");
    title.textProperty().bind(viewModel.screenTitle());
    title.setMouseTransparent(true);
    StackPane bar = new StackPane(row, title);
    bar.getStyleClass().add("top-bar");
    return bar;
  }

  private static Node modeToggle(ShellViewModel viewModel, ColourMode mode) {
    boolean dark = mode == ColourMode.DARK;
    ChoiceToggle toggle =
        new ChoiceToggle(
            dark
                ? icon(Material2OutlinedAL.BEDTIME, "icon-18")
                : icon(Material2OutlinedMZ.WB_SUNNY, "icon-18"),
            viewModel.colourModeProperty().isEqualTo(mode),
            dark ? viewModel.darkModeText() : viewModel.lightModeText(),
            () -> viewModel.selectColourMode(mode));
    toggle.setId(dark ? "dark-mode" : "light-mode");
    toggle.getStyleClass().add("mode-toggle");
    return toggle;
  }

  private static Node languageToggle(ShellViewModel viewModel, Language language) {
    boolean polish = language == Language.POLISH;
    Node flag = polish ? Flags.polish() : Flags.unitedKingdom();
    ChoiceToggle toggle =
        new ChoiceToggle(
            flag,
            viewModel.languageProperty().isEqualTo(language),
            polish ? viewModel.polishText() : viewModel.englishText(),
            () -> viewModel.selectLanguage(language));
    ColorAdjust desaturate = new ColorAdjust();
    desaturate
        .saturationProperty()
        .bind(
            Bindings.when(toggle.selectedProperty()).then(0.0).otherwise(INACTIVE_FLAG_SATURATION));
    flag.setEffect(desaturate);
    toggle.setId(polish ? "polish" : "english");
    toggle.getStyleClass().add("flag-toggle");
    return toggle;
  }

  private static Node placeholder() {
    StackPane placeholder = new StackPane();
    placeholder.getStyleClass().add("content");
    return placeholder;
  }

  private static Node divider() {
    Region divider = new Region();
    divider.getStyleClass().add("bar-divider");
    return divider;
  }

  private static FontIcon icon(Ikon ikon, String sizeClass) {
    FontIcon icon = new FontIcon(ikon);
    icon.getStyleClass().add(sizeClass);
    return icon;
  }

  private static Tooltip tooltip(ObservableStringValue text) {
    Tooltip tooltip = new Tooltip();
    tooltip.textProperty().bind(text);
    return tooltip;
  }
}
