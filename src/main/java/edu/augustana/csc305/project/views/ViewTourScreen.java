package edu.augustana.csc305.project.views;

import java.util.List;
import edu.augustana.csc305.project.controller.TournamentDB;
import edu.augustana.csc305.project.models.TournamentType;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.effect.DropShadow;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import edu.augustana.csc305.project.controller.TournamentDB.TournamentPreview;

public class ViewTourScreen extends BorderPane implements Refreshable {

    private final Screens.NavBar navBar = new Screens.NavBar();

    private final TableView<TournamentPreview> tableView = new TableView<>();
    private final ObservableList<TournamentPreview> baseData = FXCollections.observableArrayList();
    private final FilteredList<TournamentPreview> filtered = new FilteredList<>(baseData, t -> true);
    private final SortedList<TournamentPreview> sorted = new SortedList<>(filtered);

    private TextField searchField;
    private ComboBox<String> formatFilter;
    private Button refreshBtn;

    public ViewTourScreen() {
        StackPane centerWrapper = new StackPane(buildContent());
        centerWrapper.setAlignment(Pos.TOP_CENTER);

        ScrollPane scrollPane = new ScrollPane(centerWrapper);
        scrollPane.setFitToWidth(true);
        scrollPane.setFitToHeight(false);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setStyle("-fx-background-color: " + Screens.BLUE_BG + ";");

        setTop(navBar);
        setCenter(scrollPane);

        loadData();
    }

    @Override
    public void refresh() {
        loadData();
    }

    private VBox buildContent() {
        VBox root = new VBox(16);
        root.setPadding(new Insets(32));
        root.setAlignment(Pos.TOP_CENTER);
        root.setMaxWidth(1100);

        Label title = new Label("Tournaments");
        title.getStyleClass().add("title-1");

        HBox filters = buildFilters();
        configureTable();

        root.getChildren().addAll(title, filters, tableView);
        VBox.setVgrow(tableView, Priority.ALWAYS);

        return root;
    }

    private HBox buildFilters() {
        HBox row = new HBox(10);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("form-section");
        row.setPadding(new Insets(12));

        searchField = new TextField();
        searchField.setPromptText("Search by tournament or team name...");
        searchField.getStyleClass().add("text-field");
        searchField.setMinWidth(320);

        formatFilter = new ComboBox<>();
        formatFilter.getItems().add("All Formats");
        formatFilter.getItems().add(TournamentType.KNOCKOUT.toString());
        formatFilter.getItems().add(TournamentType.ROUND_ROBIN.toString());
        formatFilter.getSelectionModel().selectFirst();
        formatFilter.setMinWidth(180);

        refreshBtn = new Button("Refresh");
        Screens.applyYellowButton(refreshBtn);
        refreshBtn.setOnAction(e -> refresh());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        row.getChildren().addAll(searchField, formatFilter, spacer, refreshBtn);

        searchField.textProperty().addListener((obs, old, v) -> applyFilters());
        searchField.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ESCAPE) searchField.clear();
        });

        formatFilter.valueProperty().addListener((obs, old, v) -> applyFilters());

        return row;
    }

    private void configureTable() {
        tableView.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        tableView.getStyleClass().add("table-view");
        tableView.setPlaceholder(new Label("No tournaments found"));

        // ========== NAME COLUMN ==========
        TableColumn<TournamentPreview, String> nameCol = new TableColumn<>("Tournament Name");
        nameCol.setCellValueFactory(cd -> new ReadOnlyStringWrapper(safe(cd.getValue().name)));

        // ========== TEAMS COLUMN ==========
        TableColumn<TournamentPreview, String> teamsCol = new TableColumn<>("Teams");
        teamsCol.setCellValueFactory(cd -> 
            new ReadOnlyStringWrapper(String.valueOf(cd.getValue().teams))
        );
        teamsCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setTooltip(null);
                } else {
                    setText(item);
                }
            }
        });

        // ========== FORMAT COLUMN ==========
        TableColumn<TournamentPreview, String> typeCol = new TableColumn<>("Format");
        typeCol.setCellValueFactory(cd -> {
            TournamentType tt = cd.getValue().type;
            return new ReadOnlyStringWrapper(tt == null ? "—" : tt.toString());
        });

        tableView.getColumns().setAll(nameCol, teamsCol, typeCol);

        // ========== ROW HOVER + CLICK ==========
        tableView.setRowFactory(tv -> {
            TableRow<TournamentPreview> row = new TableRow<>();

            DropShadow hoverShadow = new DropShadow(16, Color.rgb(0, 0, 0, 0.35));
            hoverShadow.setOffsetY(2);

            row.hoverProperty().addListener((obs, old, isHover) -> {
                if (!row.isEmpty()) {
                    row.setCursor(isHover ? Cursor.HAND : Cursor.DEFAULT);
                    row.setEffect(isHover ? hoverShadow : null);
                    row.setStyle(isHover
                            ? "-fx-background-color: rgba(255,255,255,0.06); -fx-background-insets: 0;"
                            : "");
                } else {
                    row.setCursor(Cursor.DEFAULT);
                    row.setEffect(null);
                    row.setStyle("");
                }
            });

            row.setOnMouseClicked(evt -> {
                if (evt.getClickCount() == 1 && !row.isEmpty()) {
                    SingleTournament.showTournamentDetails(row.getItem());
                }
            });

            return row;
        });

        sorted.comparatorProperty().bind(tableView.comparatorProperty());
        tableView.setItems(sorted);
    }

    private void loadData() {
        baseData.clear();

        List<TournamentPreview> previews = TournamentDB.getNonLeagueTournaments();
        if (previews != null) {
            baseData.addAll(previews);
        }

        applyFilters();
    }

    private void applyFilters() {
        final String format = formatFilter.getValue();

        filtered.setPredicate(p -> {
            if (p == null) return false;

            // --- search ---
            

            // --- format filter ---
            boolean matchesFormat;
            if (format.equals("All Formats")) {
                matchesFormat = true;
            } else {
                matchesFormat = (p.type != null && p.type.toString().equals(format));
            }

            return matchesFormat;
        });
    }

    private static String safe(String s) {
        return s == null ? "" : s;
    }

   
}
