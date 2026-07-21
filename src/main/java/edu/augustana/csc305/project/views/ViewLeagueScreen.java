package edu.augustana.csc305.project.views;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.Collectors;

import edu.augustana.csc305.project.controller.LeagueDB;
import edu.augustana.csc305.project.controller.LeagueDB.LeaguePreview;
import edu.augustana.csc305.project.controller.TournamentDB.TournamentPreview;
import edu.augustana.csc305.project.models.TournamentType;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.control.SplitPane;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.effect.DropShadow;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;

public class ViewLeagueScreen extends BorderPane {

    private final Screens.NavBar navBar = new Screens.NavBar();

    // Mode: league list (no context)
    private final TableView<LeaguePreview> leagueTable = new TableView<>();
    private final ObservableList<LeaguePreview> leagueBase = FXCollections.observableArrayList();
    private final FilteredList<LeaguePreview> leagueFiltered = new FilteredList<>(leagueBase, lp -> true);
    private final SortedList<LeaguePreview> leagueSorted = new SortedList<>(leagueFiltered);

    // Mode: tournaments inside a specific league
    private final TableView<TournamentPreview> tourTable = new TableView<>();
    private final ObservableList<TournamentPreview> tourBase = FXCollections.observableArrayList();
    private final FilteredList<TournamentPreview> tourFiltered = new FilteredList<>(tourBase, tp -> true);
    private final SortedList<TournamentPreview> tourSorted = new SortedList<>(tourFiltered);

    private TextField searchField;
    private ComboBox<String> formatFilter;
    private Button refreshBtn;

    // null → show all leagues; non-null → show tournaments for that league
    private final LeaguePreview leagueContext;

    private Label titleLabel;

    public ViewLeagueScreen() {
        this(null);
    }

    public ViewLeagueScreen(LeaguePreview leagueContext) {
        this.leagueContext = leagueContext;

        getStyleClass().add("dashboard-container");
        setTop(navBar);

        StackPane centerWrapper = new StackPane(buildContent());
        centerWrapper.setAlignment(Pos.TOP_CENTER);

        ScrollPane scrollPane = new ScrollPane(centerWrapper);
        scrollPane.setFitToWidth(true);
        scrollPane.setFitToHeight(false);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setStyle("-fx-background-color: " + Screens.BLUE_BG + ";");

        setCenter(scrollPane);

        // initial data load
        if (leagueContext == null) {
            loadLeagueData();
        } else {
            loadTournamentData();
        }
    }

    // Build outer content depending on mode
    private VBox buildContent() {
        VBox root = new VBox(16);
        root.setPadding(new Insets(32));
        root.setAlignment(Pos.TOP_CENTER);
        root.setMaxWidth(1100);

        titleLabel = new Label(leagueContext == null ? "Leagues"
                : ("League: " + safe(leagueContext.name)));
        titleLabel.getStyleClass().add("title-1");

        if (leagueContext == null) {
            // MODE 1: League list
            HBox filters = buildLeagueFilters();
            configureLeagueTable();

            root.getChildren().addAll(titleLabel, filters, leagueTable);
            VBox.setVgrow(leagueTable, Priority.ALWAYS);
        } else {
            // MODE 2: Tournaments inside a specific league
            SplitPane split = new SplitPane();
            split.setDividerPositions(0.3);

            VBox left = buildLeagueDetailsPane();
            VBox right = new VBox(8);
            right.setPadding(new Insets(8));

            HBox filters = buildTournamentFilters();
            configureTournamentTable();

            right.getChildren().addAll(filters, tourTable);
            VBox.setVgrow(tourTable, Priority.ALWAYS);

            split.getItems().addAll(left, right);

            root.getChildren().addAll(titleLabel, split);
        }

        return root;
    }

    // Left pane when in league-specific mode
    private VBox buildLeagueDetailsPane() {
        VBox left = new VBox(12);
        left.setPadding(new Insets(12));
        left.setAlignment(Pos.TOP_LEFT);

        Label nameLabel = new Label(safe(leagueContext.name));
        nameLabel.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: white;");

        String metaText = String.format(
                "Type: %s\nTeams: %d\nDates: %s - %s",
                safe(leagueContext.type),
                leagueContext.teamCount,
                safe(leagueContext.startDate),
                safe(leagueContext.endDate)
        );
        Label metaLabel = new Label(metaText);
        metaLabel.setStyle("-fx-text-fill: #cccccc;");

        left.getChildren().addAll(nameLabel, new Separator(), metaLabel);
        return left;
    }

    // Filters for league list mode
    private HBox buildLeagueFilters() {
        HBox row = new HBox(10);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("form-section");
        row.setPadding(new Insets(12));

        searchField = new TextField();
        searchField.setPromptText("Search leagues by name...");
        searchField.getStyleClass().add("text-field");
        searchField.setMinWidth(320);

        formatFilter = new ComboBox<>();
        formatFilter.getStyleClass().add("combo-box");
        formatFilter.setMinWidth(180);

        refreshBtn = new Button("Refresh");
        Screens.applyYellowButton(refreshBtn);
        refreshBtn.getStyleClass().addAll("secondary", "medium");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        row.getChildren().addAll(searchField, formatFilter, spacer, refreshBtn);

        // Populate type filter based on available league types
        formatFilter.getItems().clear();
        formatFilter.getItems().add("All Types");
        // The actual type list will be filled after data load, but we still bind listeners now

        formatFilter.getSelectionModel().selectFirst();

        // Listeners
        searchField.textProperty().addListener((obs, oldVal, newVal) -> applyLeagueFilters());
        searchField.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ESCAPE) {
                searchField.clear();
            }
        });

        formatFilter.valueProperty().addListener((obs, oldVal, newVal) -> applyLeagueFilters());

        refreshBtn.setOnAction(e -> loadLeagueData());

        return row;
    }

    // Filters for tournament list inside a league
    private HBox buildTournamentFilters() {
        HBox row = new HBox(10);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("form-section");
        row.setPadding(new Insets(12));

        searchField = new TextField();
        searchField.setPromptText("Search by tournament or team name...");
        searchField.getStyleClass().add("text-field");
        searchField.setMinWidth(320);

        formatFilter = new ComboBox<>();
        formatFilter.getStyleClass().add("combo-box");
        formatFilter.setMinWidth(180);

        refreshBtn = new Button("Refresh");
        Screens.applyYellowButton(refreshBtn);
        refreshBtn.getStyleClass().addAll("secondary", "medium");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        row.getChildren().addAll(searchField, formatFilter, spacer, refreshBtn);

        // Format options
        formatFilter.getItems().clear();
        formatFilter.getItems().add("All Formats");
        formatFilter.getItems().add(TournamentType.KNOCKOUT.toString());
        formatFilter.getItems().add(TournamentType.ROUND_ROBIN.toString());
        formatFilter.getSelectionModel().selectFirst();

        // Listeners
        searchField.textProperty().addListener((obs, oldVal, newVal) -> applyTournamentFilters());
        searchField.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ESCAPE) {
                searchField.clear();
            }
        });

        formatFilter.valueProperty().addListener((obs, oldVal, newVal) -> applyTournamentFilters());

        refreshBtn.setOnAction(e -> loadTournamentData());

        return row;
    }

    // League table wiring (mode 1)
    private void configureLeagueTable() {
        leagueTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        leagueTable.getStyleClass().add("table-view");
        leagueTable.setPlaceholder(new Label("No leagues found"));

        TableColumn<LeaguePreview, String> nameCol = new TableColumn<>("League Name");
        nameCol.setCellValueFactory(cd -> new ReadOnlyStringWrapper(safe(cd.getValue().name)));

        TableColumn<LeaguePreview, String> typeCol = new TableColumn<>("Type");
        typeCol.setCellValueFactory(cd -> new ReadOnlyStringWrapper(safe(cd.getValue().type)));

        TableColumn<LeaguePreview, String> teamsCol = new TableColumn<>("Teams");
        teamsCol.setCellValueFactory(cd -> new ReadOnlyStringWrapper(String.valueOf(cd.getValue().teamCount)));

        TableColumn<LeaguePreview, String> datesCol = new TableColumn<>("Dates");
        datesCol.setCellValueFactory(cd -> new ReadOnlyStringWrapper(
                safe(cd.getValue().startDate) + " - " + safe(cd.getValue().endDate)
        ));

        leagueTable.getColumns().setAll(nameCol, typeCol, teamsCol, datesCol);

        leagueTable.setRowFactory(tv -> {
            TableRow<LeaguePreview> row = new TableRow<>();

            DropShadow hoverShadow = new DropShadow(16, Color.rgb(0, 0, 0, 0.35));
            hoverShadow.setOffsetY(2);

            row.hoverProperty().addListener((obs, was, isHover) -> {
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
                if (!row.isEmpty() && evt.getClickCount() == 1) {
                    LeaguePreview lp = row.getItem();
                    // Open the same screen but scoped to this league
                    Screens.switchScene(new Scene(new ViewLeagueScreen(lp)));
                }
            });

            return row;
        });

        leagueSorted.comparatorProperty().bind(leagueTable.comparatorProperty());
        leagueTable.setItems(leagueSorted);
    }

    // Tournament table wiring (mode 2)
    private void configureTournamentTable() {
        tourTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        tourTable.getStyleClass().add("table-view");
        tourTable.setPlaceholder(new Label("No tournaments found"));

        TableColumn<TournamentPreview, String> nameCol = new TableColumn<>("Tournament Name");
        nameCol.setCellValueFactory(cd -> new ReadOnlyStringWrapper(safe(cd.getValue().name)));

        TableColumn<TournamentPreview, String> teamsCol = new TableColumn<>("Teams Involved");
        teamsCol.setCellValueFactory(cd ->
                new ReadOnlyStringWrapper(String.valueOf(cd.getValue().teams)));

        teamsCol.setCellFactory(col -> new TableCell<>() {
            private final Label lbl = new Label();

            @Override
            protected void updateItem(String text, boolean empty) {
                super.updateItem(text, empty);
                if (empty || text == null) {
                    setGraphic(null);
                    return;
                }
                lbl.setText(text);

                TournamentPreview tp = getTableView().getItems().get(getIndex());
                lbl.setTooltip(new Tooltip(String.valueOf(tp.teams)));

                lbl.setWrapText(true);
                setGraphic(lbl);
            }
        });

        TableColumn<TournamentPreview, String> typeCol = new TableColumn<>("Format");
        typeCol.setCellValueFactory(cd -> {
            TournamentType tt = cd.getValue().type;
            return new ReadOnlyStringWrapper(tt == null ? "—" : tt.toString());
        });

        tourTable.getColumns().setAll(nameCol, teamsCol, typeCol);

        tourTable.setRowFactory(tv -> {
            TableRow<TournamentPreview> row = new TableRow<>();

            DropShadow hoverShadow = new DropShadow(16, Color.rgb(0, 0, 0, 0.35));
            hoverShadow.setOffsetY(2);

            row.hoverProperty().addListener((obs, was, isHover) -> {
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
                if (!row.isEmpty() && evt.getClickCount() == 1) {
                    TournamentPreview tp = row.getItem();
                    // Open full tournament details using ID
                    SingleTournament.showTournamentDetails(tp);
                }
            });

            return row;
        });

        tourSorted.comparatorProperty().bind(tourTable.comparatorProperty());
        tourTable.setItems(tourSorted);
    }

    // Data load for league list
    private void loadLeagueData() {
        leagueBase.clear();
        List<LeaguePreview> previews = LeagueDB.getLeaguePreviews();
        if (previews != null) {
            leagueBase.addAll(previews);
        }

        // Fill type dropdown based on data
        if (formatFilter != null) {
            formatFilter.getItems().clear();
            formatFilter.getItems().add("All Types");
            leagueBase.stream()
                    .map(lp -> safe(lp.type))
                    .filter(s -> !s.isEmpty())
                    .distinct()
                    .sorted()
                    .forEach(formatFilter.getItems()::add);
            formatFilter.getSelectionModel().selectFirst();
        }

        applyLeagueFilters();
    }

    // Data load for tournaments in a league
    private void loadTournamentData() {
        tourBase.clear();
        if (leagueContext == null) return;

        List<TournamentPreview> previews = LeagueDB.getLeagueTournamentPreviews(leagueContext.leagueId);
        if (previews != null) {
            tourBase.addAll(previews);
        }

        applyTournamentFilters();
    }

    // Filtering for league list
    private void applyLeagueFilters() {
        if (searchField == null || formatFilter == null) return;

        final String q = safe(searchField.getText()).trim().toLowerCase(Locale.ROOT);
        final String type = formatFilter.getValue();

        leagueFiltered.setPredicate(lp -> {
            if (lp == null) return false;

            boolean matchesQuery;
            if (q.isEmpty()) {
                matchesQuery = true;
            } else {
                String name = safe(lp.name).toLowerCase(Locale.ROOT);
                matchesQuery = name.contains(q);
            }

            boolean matchesType;
            if (type == null || "All Types".equals(type)) {
                matchesType = true;
            } else {
                matchesType = type.equals(safe(lp.type));
            }

            return matchesQuery && matchesType;
        });
    }

    // Filtering for tournament list inside league
    private void applyTournamentFilters() {
        if (searchField == null || formatFilter == null) return;

        final String q = safe(searchField.getText()).trim().toLowerCase(Locale.ROOT);
        final String format = formatFilter.getValue();

        tourFiltered.setPredicate(tp -> {
            if (tp == null) return false;

            boolean matchesQuery;
            if (q.isEmpty()) {
                matchesQuery = true;
            } 

            boolean matchesFormat;
            if (format == null || "All Formats".equals(format)) {
                matchesFormat = true;
            } else {
                TournamentType tt = tp.type;
                matchesFormat = (tt != null && format.equals(tt.toString()));
            }

            return matchesFormat;
        });
    }

    private static String safe(String s) {
        return (s == null) ? "" : s;
    }

    private static String formatTeams(List<String> teams) {
        if (teams == null || teams.isEmpty()) return "—";
        String full = teams.stream()
                .filter(Objects::nonNull)
                .collect(Collectors.joining(", "));
        return full.length() <= 60 ? full : (full.substring(0, 57) + "...");
    }

    private static String fullTeams(List<String> teams) {
        if (teams == null || teams.isEmpty()) return "—";
        return teams.stream()
                .filter(Objects::nonNull)
                .collect(Collectors.joining(", "));
    }

    public BorderPane getViewLeagueView() {
        return this;
    }
}
