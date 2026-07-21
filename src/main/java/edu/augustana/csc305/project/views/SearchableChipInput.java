package edu.augustana.csc305.project.views;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * A reusable searchable chip input component for selecting items.
 * 
 * @param <T> The type of items to select from
 */
public class SearchableChipInput<T> extends VBox {

    private final List<T> availableItems;
    private final List<T> selectedItems;
    private final Function<T, String> displayFunction;
    private final FlowPane chipPane;
    private final TextField searchField;
    private final ListView<T> suggestionsView;

    // Optional callback for when selection changes
    private Runnable onSelectionChanged;

    /**
     * Creates a new SearchableChipInput component.
     * 
     * @param placeholder     Placeholder text for the search input
     * @param availableItems  List of all available items to select from
     * @param displayFunction Function to convert an item to its display string
     */
    public SearchableChipInput(String placeholder,
            List<T> availableItems,
            Function<T, String> displayFunction) {
        super(0);

        this.availableItems = availableItems;
        this.selectedItems = new ArrayList<>();
        this.displayFunction = displayFunction;

        // Main container with chips and input field
        VBox inputContainer = new VBox(0);
        inputContainer.setStyle(
                "-fx-background-color: rgba(255, 255, 255, 0.05);" +
                        "-fx-border-color: rgba(255, 255, 255, 0.2);" +
                        "-fx-border-radius: 8;" +
                        "-fx-background-radius: 8;");

        // Chips area
        chipPane = new FlowPane();
        chipPane.setHgap(8);
        chipPane.setVgap(8);
        chipPane.setPadding(new Insets(10, 10, 5, 10));
        chipPane.setPrefWrapLength(400);

        // Search input field
        searchField = new TextField();
        searchField.setPromptText(placeholder);
        searchField.setStyle(
                "-fx-background-color: " + Screens.BLUE_DARK + ";" +
                        "-fx-text-fill: white;" +
                        "-fx-prompt-text-fill: rgba(255, 255, 255, 0.5);" +
                        "-fx-border-width: 0;" +
                        "-fx-padding: 5 10;");

        // Suggestions popup
        suggestionsView = new ListView<>();
        suggestionsView.setVisible(false);
        suggestionsView.setManaged(false); // Add this initially
        suggestionsView.setPrefHeight(150);
        suggestionsView.setStyle(
                "-fx-background-color: #1a2332;" +
                        "-fx-border-color: #f4c430;" +
                        "-fx-border-width: 1;");
        suggestionsView.setCellFactory(lv -> new ListCell<T>() {
            @Override
            protected void updateItem(T item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(displayFunction.apply(item));
                    setStyle("-fx-text-fill: white;");
                }
            }
        });

        inputContainer.getChildren().addAll(chipPane, searchField);
        this.getChildren().addAll(inputContainer, suggestionsView);

        setupEventHandlers();
    }

    private void setupEventHandlers() {
        // Search functionality
        searchField.textProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal == null || newVal.trim().isEmpty()) {
                suggestionsView.setVisible(false);
                suggestionsView.setManaged(false);
                return;
            }

            String query = newVal.toLowerCase().trim();
            List<T> filtered = new ArrayList<>();

            for (T item : availableItems) {
                if (!selectedItems.contains(item) &&
                        displayFunction.apply(item).toLowerCase().contains(query)) {
                    filtered.add(item);
                }
            }

            if (!filtered.isEmpty()) {
                suggestionsView.getItems().clear();
                suggestionsView.getItems().addAll(filtered);
                suggestionsView.setVisible(true);
                suggestionsView.setManaged(true); // Add this
            } else {
                suggestionsView.setVisible(false);
                suggestionsView.setManaged(false);
            }
        });

        // Handle selection from suggestions
        suggestionsView.setOnMouseClicked(e -> {
            T selected = suggestionsView.getSelectionModel().getSelectedItem();
            if (selected != null) {
                addItem(selected);
            }
        });

        // Handle Enter key
        searchField.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER) {
                if (!suggestionsView.getItems().isEmpty()) {
                    T selected = suggestionsView.getItems().get(0);
                    addItem(selected);
                }
            } else if (e.getCode() == KeyCode.DOWN) {
                if (!suggestionsView.getItems().isEmpty()) {
                    suggestionsView.requestFocus();
                    suggestionsView.getSelectionModel().selectFirst();
                }
            }
        });
    }

    /**
     * Adds an item to the selected items and updates the UI.
     */
    private void addItem(T item) {
        if (!selectedItems.contains(item)) {
            selectedItems.add(item);
            updateChips();
            searchField.clear();
            suggestionsView.setVisible(false);
            suggestionsView.setManaged(false);

            if (onSelectionChanged != null) {
                onSelectionChanged.run();
            }
        }
    }

    /**
     * Removes an item from the selected items and updates the UI.
     */
    private void removeItem(T item) {
        selectedItems.remove(item);
        updateChips();

        if (onSelectionChanged != null) {
            onSelectionChanged.run();
        }
    }

    /**
     * Updates the chip display with currently selected items.
     */
    private void updateChips() {
        chipPane.getChildren().clear();
        for (T item : selectedItems) {
            chipPane.getChildren().add(createChip(displayFunction.apply(item), () -> removeItem(item)));
        }
    }

    /**
     * Creates a chip UI element.
     */
    private HBox createChip(String text, Runnable onRemove) {
        HBox chip = new HBox(8);
        chip.setAlignment(Pos.CENTER);
        chip.setPadding(new Insets(6, 12, 6, 12));
        chip.setStyle(
                "-fx-background-color: #f4c430;" +
                        "-fx-background-radius: 16;" +
                        "-fx-border-radius: 16;");

        Label label = new Label(text);
        label.setStyle(
                "-fx-text-fill: #0f1419;" +
                        "-fx-font-size: 13px;" +
                        "-fx-font-weight: 500;");

        Button removeBtn = new Button("×");
        removeBtn.setStyle(
                "-fx-background-color: transparent;" +
                        "-fx-text-fill: #0f1419;" +
                        "-fx-font-size: 18px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-padding: 0;" +
                        "-fx-cursor: hand;" +
                        "-fx-min-width: 20;" +
                        "-fx-pref-width: 20;");
        removeBtn.setOnAction(e -> onRemove.run());

        chip.getChildren().addAll(label, removeBtn);
        return chip;
    }

    // Public API methods

    /**
     * Gets the list of selected items.
     * 
     * @return List of selected items
     */
    public List<T> getSelectedItems() {
        return new ArrayList<>(selectedItems);
    }

    /**
     * Sets the selected items.
     * 
     * @param items Items to select
     */
    public void setSelectedItems(List<T> items) {
        selectedItems.clear();
        selectedItems.addAll(items);
        updateChips();
    }

    /**
     * Clears all selected items.
     */
    public void clearSelection() {
        selectedItems.clear();
        updateChips();
    }

    /**
     * Sets a callback to be invoked when the selection changes.
     * 
     * @param callback The callback to invoke
     */
    public void setOnSelectionChanged(Runnable callback) {
        this.onSelectionChanged = callback;
    }

  
}