package dev.projectf.viewmodel.shell;

import java.util.List;
import javafx.beans.value.ObservableBooleanValue;
import javafx.beans.value.ObservableObjectValue;
import javafx.beans.value.ObservableStringValue;

public record ProviderRow(
    String key,
    ObservableStringValue name,
    ObservableObjectValue<List<String>> captions,
    ObservableBooleanValue inUse,
    ObservableBooleanValue chosen,
    Runnable choose) {}
