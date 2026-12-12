package gui;

import Service.RaportService;
import Service.RaportService.FriendSuggestion;
import Service.RaportService.IstoricItem;
import Service.RaportService.UserStat;
import Service.RaportService.UserStatistics;
import domain.Utilizator;
import javafx.beans.property.SimpleLongProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.*;
import javafx.stage.Stage;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class RapoarteController {
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private RaportService raportService;
    private Utilizator currentUser;
    private Stage dialogStage;

    @FXML
    private Label currentUserLabel;

    // R1
    @FXML private DatePicker fromDatePicker;
    @FXML private DatePicker toDatePicker;
    @FXML private TableView<IstoricItem> istoricTable;
    @FXML private TableColumn<IstoricItem, String> colIstoricData;
    @FXML private TableColumn<IstoricItem, String> colIstoricTip;
    @FXML private TableColumn<IstoricItem, String> colIstoricPartener;
    @FXML private TableColumn<IstoricItem, String> colIstoricStatus;

    // R2
    @FXML private Spinner<Integer> topNSpinner;
    @FXML private TableView<UserStat> topNTable;
    @FXML private TableColumn<UserStat, String> colTopNume;
    @FXML private TableColumn<UserStat, String> colTopPrenume;
    @FXML private TableColumn<UserStat, Number> colTopPrieteni;

    // R3
    @FXML private TableView<FriendSuggestion> sugestiiTable;
    @FXML private TableColumn<FriendSuggestion, String> colSugNume;
    @FXML private TableColumn<FriendSuggestion, String> colSugPrenume;
    @FXML private TableColumn<FriendSuggestion, Number> colSugComuni;

    // R4
    @FXML private PieChart cereriPieChart;
    @FXML private BarChart<String, Number> prieteniiBarChart;

    /**
     * Initializes table cell value factories and default spinner values.
     */
    @FXML
    public void initialize() {
        colIstoricData.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().data().format(DATE_FORMATTER)));
        colIstoricTip.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().tip()));
        colIstoricPartener.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().partener()));
        colIstoricStatus.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().status()));

        topNSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 100, 5));
        colTopNume.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().user().getNume()));
        colTopPrenume.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().user().getPrenume()));
        colTopPrieteni.setCellValueFactory(d -> new SimpleLongProperty(d.getValue().nrPrieteni()));

        colSugNume.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().user().getNume()));
        colSugPrenume.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().user().getPrenume()));
        colSugComuni.setCellValueFactory(d -> new SimpleLongProperty(d.getValue().prieteniComuni()));
    }

    /**
     * Injects the report service, active user, and window stage into the controller.
     *
     * @param raportService the service calculating the reports
     * @param currentUser   the user for whom reports are generated
     * @param dialogStage   the stage of the reports window
     */
    public void setService(RaportService raportService, Utilizator currentUser, Stage dialogStage) {
        this.raportService = raportService;
        this.currentUser = currentUser;
        this.dialogStage = dialogStage;
        currentUserLabel.setText("Rapoarte pentru: " + currentUser.getNume() + " "
                + currentUser.getPrenume() + " (ID: " + currentUser.getId() + ")");
    }

    /**
     * Creates a report for chronological activity history
     */
    @FXML
    private void handleGenereazaIstoric() {
        LocalDate from = fromDatePicker.getValue();
        LocalDate to = toDatePicker.getValue();

        if (from == null || to == null) {
            MessageAlert.showErrorMessage(dialogStage, "Selecteaza ambele date (De la si Pana la)!");
            return;
        }
        if (from.isAfter(to)) {
            MessageAlert.showErrorMessage(dialogStage, "Data de inceput nu poate fi dupa data de sfarsit!");
            return;
        }

        List<IstoricItem> items = raportService.getIstoricPerioada(currentUser.getId(), from, to);
        istoricTable.setItems(FXCollections.observableArrayList(items));

        if (items.isEmpty()) {
            MessageAlert.showMessage(dialogStage, Alert.AlertType.INFORMATION,
                    "Raport gol", "Nu exista activitate in perioada selectata.");
        }
    }

    /**
     * Report for Top N users by friend count
     */
    @FXML
    private void handleGenereazaTopN() {
        Integer n = topNSpinner.getValue();
        if (n == null || n <= 0) {
            MessageAlert.showErrorMessage(dialogStage, "Introdu un numar valid N >= 1!");
            return;
        }

        List<UserStat> topUsers = raportService.getTopNUsers(n);
        topNTable.setItems(FXCollections.observableArrayList(topUsers));

        if (topUsers.isEmpty()) {
            MessageAlert.showMessage(dialogStage, Alert.AlertType.INFORMATION,
                    "Raport gol", "Nu exista utilizatori inregistrati.");
        }
    }

    /**
     * Report for friend suggestions ordered by mutual friends
     */
    @FXML
    private void handleGenereazaSugestii() {
        List<FriendSuggestion> suggestions = raportService.getFriendSuggestions(currentUser.getId());
        sugestiiTable.setItems(FXCollections.observableArrayList(suggestions));

        if (suggestions.isEmpty()) {
            MessageAlert.showMessage(dialogStage, Alert.AlertType.INFORMATION,
                    "Raport gol", "Nu exista sugestii de prietenie disponibile.");
        }
    }

    /**
     * Generates report R4 (request counts by status and monthly new friendships) and updates the charts.
     */
    @FXML
    private void handleGenereazaStatistici() {
        UserStatistics stats = raportService.getUserStatistics(currentUser.getId());

        List<PieChart.Data> pieData = stats.cereriPeStatus().stream()
                .filter(s -> s.count() > 0)
                .map(s -> new PieChart.Data(s.status().name() + " (" + s.count() + ")", s.count()))
                .toList();
        cereriPieChart.setData(FXCollections.observableArrayList(pieData));

        prieteniiBarChart.getData().clear();
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Prietenii noi");
        stats.prieteniiPeLuni().stream()
                .map(m -> new XYChart.Data<String, Number>(m.luna().toString(), m.count()))
                .forEach(series.getData()::add);
        prieteniiBarChart.getData().add(series);

        if (pieData.isEmpty() && stats.prieteniiPeLuni().isEmpty()) {
            MessageAlert.showMessage(dialogStage, Alert.AlertType.INFORMATION,
                    "Raport gol", "Nu exista statistici disponibile pentru acest utilizator.");
        }
    }
}
