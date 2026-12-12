package gui;

import Service.CererePrietenieService;
import Service.PrietenieService;
import Service.RaportService;
import Service.UtilizatorService;
import domain.CererePrietenie;
import domain.RequestStatus;
import domain.Utilizator;
import exceptions.RepoException;
import exceptions.ServiceException;
import exceptions.ValidationException;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Modality;
import javafx.stage.Stage;
import util.events.EntityChangeEvent;
import util.observer.Observer;
import util.paging.Page;
import util.paging.Pageable;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.StreamSupport;

public class MainController implements Observer<EntityChangeEvent<Utilizator>> {
    private static final int USERS_PAGE_SIZE = 5;
    private static final int FRIENDS_PAGE_SIZE = 5;

    private UtilizatorService utilizatorService;
    private PrietenieService prietenieService;
    private CererePrietenieService cererePrietenieService;
    private RaportService raportService;
    private Stage primaryStage;

    private final ObservableList<Utilizator> usersModel = FXCollections.observableArrayList();
    private final ObservableList<Utilizator> friendsModel = FXCollections.observableArrayList();
    private final ObservableList<CererePrietenie> requestsModel = FXCollections.observableArrayList();

    private int currentUsersPage = 0;
    private int totalUsersPages = 1;

    private int currentFriendsPage = 0;
    private int totalFriendsPages = 1;

    private Utilizator selectedUser;

    @FXML private TableView<Utilizator> usersTable;
    @FXML private TableColumn<Utilizator, Integer> userIdCol;
    @FXML private TableColumn<Utilizator, String> userNumeCol;
    @FXML private TableColumn<Utilizator, String> userPrenumeCol;
    @FXML private Label usersPageLabel;
    @FXML private Button prevUsersBtn;
    @FXML private Button nextUsersBtn;

    @FXML private Label selectedUserLabel;
    @FXML private TableView<Utilizator> friendsTable;
    @FXML private TableColumn<Utilizator, Integer> friendIdCol;
    @FXML private TableColumn<Utilizator, String> friendNumeCol;
    @FXML private TableColumn<Utilizator, String> friendPrenumeCol;
    @FXML private Label friendsPageLabel;
    @FXML private Button prevFriendsBtn;
    @FXML private Button nextFriendsBtn;

    @FXML private TextField targetUserIdField;
    @FXML private TableView<CererePrietenie> requestsTable;
    @FXML private TableColumn<CererePrietenie, Long> reqIdCol;
    @FXML private TableColumn<CererePrietenie, Integer> reqFromCol;
    @FXML private TableColumn<CererePrietenie, RequestStatus> reqStatusCol;
    @FXML private TableColumn<CererePrietenie, LocalDateTime> reqDateCol;

    @FXML
    public void initialize() {
        userIdCol.setCellValueFactory(new PropertyValueFactory<>("id"));
        userNumeCol.setCellValueFactory(new PropertyValueFactory<>("nume"));
        userPrenumeCol.setCellValueFactory(new PropertyValueFactory<>("prenume"));
        usersTable.setItems(usersModel);

        friendIdCol.setCellValueFactory(new PropertyValueFactory<>("id"));
        friendNumeCol.setCellValueFactory(new PropertyValueFactory<>("nume"));
        friendPrenumeCol.setCellValueFactory(new PropertyValueFactory<>("prenume"));
        friendsTable.setItems(friendsModel);

        reqIdCol.setCellValueFactory(new PropertyValueFactory<>("id"));
        reqFromCol.setCellValueFactory(new PropertyValueFactory<>("from"));
        reqStatusCol.setCellValueFactory(new PropertyValueFactory<>("status"));
        reqDateCol.setCellValueFactory(new PropertyValueFactory<>("date"));
        requestsTable.setItems(requestsModel);

        usersTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            selectedUser = newVal;
            currentFriendsPage = 0;
            updateSelectedUserDetails();
        });
    }

    public void setServices(UtilizatorService utilizatorService, PrietenieService prietenieService,
                            CererePrietenieService cererePrietenieService, RaportService raportService,
                            Stage primaryStage) {
        this.utilizatorService = utilizatorService;
        this.prietenieService = prietenieService;
        this.cererePrietenieService = cererePrietenieService;
        this.raportService = raportService;
        this.primaryStage = primaryStage;

        this.utilizatorService.addObserver(this);
        this.prietenieService.addObserver(event -> loadFriendsPage());
        this.cererePrietenieService.addObserver(event -> loadRequests());

        loadUsersPage();
    }

    @Override
    public void update(EntityChangeEvent<Utilizator> event) {
        loadUsersPage();
        updateSelectedUserDetails();
    }

    private void loadUsersPage() {
        try{
            Page<Utilizator> page = utilizatorService.getUtilizatoriOnPage(new Pageable(currentUsersPage, USERS_PAGE_SIZE));
            int totalElements = page.getTotalNumberOfElements();
            totalUsersPages = Math.max(1, (totalElements + USERS_PAGE_SIZE - 1) / USERS_PAGE_SIZE);

            if (currentUsersPage >= totalUsersPages) {
                currentUsersPage = totalUsersPages - 1;
                page = utilizatorService.getUtilizatoriOnPage(new Pageable(currentUsersPage, USERS_PAGE_SIZE));
            }

            List<Utilizator> users = StreamSupport.stream(page.getElementsOnPage().spliterator(), false).toList();
            usersModel.setAll(users);
            usersPageLabel.setText("Pagina " + (currentUsersPage + 1) + " din " + totalUsersPages);
            prevUsersBtn.setDisable(currentUsersPage == 0);
            nextUsersBtn.setDisable(currentUsersPage + 1 >= totalUsersPages);
        }catch (RepoException | ServiceException | IllegalArgumentException e) {
            MessageAlert.showErrorMessage(primaryStage, e.getMessage());
        }
    }

    private void updateSelectedUserDetails() {
        if (selectedUser == null) {
            selectedUserLabel.setText("Selecteaza un utilizator din tabel");
            friendsModel.clear();
            requestsModel.clear();
            friendsPageLabel.setText("Pagina 1 din 1");
            prevFriendsBtn.setDisable(true);
            nextFriendsBtn.setDisable(true);
            return;
        }
        selectedUserLabel.setText("Utilizator selectat: " + selectedUser.getNume() + " "
                + selectedUser.getPrenume() + " (ID: " + selectedUser.getId() + ")");
        loadFriendsPage();
        loadRequests();
    }

    private void loadFriendsPage() {
        if (selectedUser == null) {
            return;
        }
        try {
            Page<Utilizator> page = prietenieService.getFriendsOnPage(
                    selectedUser.getId(), new Pageable(currentFriendsPage, FRIENDS_PAGE_SIZE));
            int totalElements = page.getTotalNumberOfElements();
            totalFriendsPages = Math.max(1, (int) Math.ceil((double) totalElements / FRIENDS_PAGE_SIZE));

            if (currentFriendsPage >= totalFriendsPages) {
                currentFriendsPage = totalFriendsPages - 1;
                page = prietenieService.getFriendsOnPage(
                        selectedUser.getId(), new Pageable(currentFriendsPage, FRIENDS_PAGE_SIZE));
            }

            List<Utilizator> friends = StreamSupport.stream(page.getElementsOnPage().spliterator(), false).toList();
            friendsModel.setAll(friends);

            friendsPageLabel.setText("Pagina " + (currentFriendsPage + 1) + " din " + totalFriendsPages);
            prevFriendsBtn.setDisable(currentFriendsPage == 0);
            nextFriendsBtn.setDisable(currentFriendsPage + 1 >= totalFriendsPages);
        } catch (RepoException | ServiceException | IllegalArgumentException e) {
            MessageAlert.showErrorMessage(primaryStage, e.getMessage());
        }
    }

    private void loadRequests() {
        if(selectedUser == null) {
            return;
        }
        try{
            requestsModel.setAll(cererePrietenieService.getReceivedRequests(selectedUser.getId()));
        } catch (RepoException | ServiceException | IllegalArgumentException e) {
            MessageAlert.showErrorMessage(primaryStage, e.getMessage());
        }
    }

    @FXML
    private void handlePrevUsersPage(){
        if(currentUsersPage > 0){
            currentUsersPage--;
            loadUsersPage();
        }
    }

    @FXML
    private void handleNextUsersPage() {
        if (currentUsersPage + 1 < totalUsersPages) {
            currentUsersPage++;
            loadUsersPage();
        }
    }

    @FXML
    private void handlePrevFriendsPage() {
        if (currentFriendsPage > 0) {
            currentFriendsPage--;
            loadFriendsPage();
        }
    }

    @FXML
    private void handleNextFriendsPage() {
        if (currentFriendsPage + 1 < totalFriendsPages) {
            currentFriendsPage++;
            loadFriendsPage();
        }
    }

    @FXML
    private void handleAddUser() {
        showEditUserDialog(null);
    }

    @FXML
    private void handleEditUser() {
        Utilizator selected = usersTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            MessageAlert.showErrorMessage(primaryStage, "Selecteaza un utilizator pentru a-l modifica!");
            return;
        }
        showEditUserDialog(selected);
    }

    @FXML
    private void handleDeleteUser() {
        Utilizator selected = usersTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            MessageAlert.showErrorMessage(primaryStage, "Selecteaza un utilizator pentru a-l sterge!");
            return;
        }
        boolean confirmed = MessageAlert.showConfirmationMessage(
                primaryStage,
                "Stergere utilizator",
                "Sigur vrei sa stergi utilizatorul " + selected.getNume() + " " + selected.getPrenume() + "?"
        );
        if (confirmed) {
            try {
                utilizatorService.removeUtilizator(selected.getId());
                selectedUser = null;
                updateSelectedUserDetails();
            } catch (ValidationException | RepoException | ServiceException | IllegalArgumentException e) {
                MessageAlert.showErrorMessage(primaryStage, e.getMessage());
            }
        }
    }

    private void showEditUserDialog(Utilizator utilizator) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/gui/edit-user-view.fxml"));
            Scene scene = new Scene(loader.load());

            Stage dialogStage = new Stage();
            dialogStage.setTitle(utilizator == null ? "Adauga utilizator" : "Modifica utilizator");
            dialogStage.initModality(Modality.WINDOW_MODAL);
            dialogStage.initOwner(primaryStage);
            dialogStage.setScene(scene);

            EditUserController controller = loader.getController();
            controller.setService(utilizatorService, dialogStage, utilizator);

            dialogStage.showAndWait();
        } catch (IOException e) {
            MessageAlert.showErrorMessage(primaryStage, "Nu s-a putut deschide fereastra de editare: " + e.getMessage());
        }
    }

    @FXML
    private void handleSendRequest() {
        if (selectedUser == null) {
            MessageAlert.showErrorMessage(primaryStage, "Selecteaza mai intai utilizatorul curent din tabel!");
            return;
        }
        String text = targetUserIdField.getText().trim();
        if (text.isEmpty()) {
            MessageAlert.showErrorMessage(primaryStage, "Introdu ID-ul utilizatorului destinatar!");
            return;
        }
        try {
            Integer targetId = Integer.parseInt(text);
            cererePrietenieService.sendRequest(selectedUser.getId(), targetId);
            targetUserIdField.clear();
            MessageAlert.showMessage(primaryStage, Alert.AlertType.INFORMATION,
                    "Cerere trimisa", "Cererea de prietenie catre ID " + targetId + " a fost trimisa!");
        } catch (NumberFormatException e) {
            MessageAlert.showErrorMessage(primaryStage, "ID-ul destinatarului trebuie sa fie un numar intreg!");
        } catch (ValidationException | RepoException | ServiceException | IllegalArgumentException e) {
            MessageAlert.showErrorMessage(primaryStage, e.getMessage());
        }
    }

    private void respondToSelectedRequest(RequestStatus status) {
        if (selectedUser == null) {
            MessageAlert.showErrorMessage(primaryStage, "Selecteaza un utilizator!");
            return;
        }
        CererePrietenie selectedReq = requestsTable.getSelectionModel().getSelectedItem();
        if (selectedReq == null) {
            MessageAlert.showErrorMessage(primaryStage, "Selecteaza o cerere din tabel!");
            return;
        }
        try {
            cererePrietenieService.respondToRequest(selectedReq.getId(), selectedUser.getId(), status);
        } catch (ValidationException | RepoException | ServiceException | IllegalArgumentException e) {
            MessageAlert.showErrorMessage(primaryStage, e.getMessage());
        }
    }

    @FXML
    private void handleApproveRequest() {
        respondToSelectedRequest(RequestStatus.APPROVED);
    }

    @FXML
    private void handleRejectRequest() {
        respondToSelectedRequest(RequestStatus.REJECTED);
    }

    @FXML
    private void handleOpenRapoarte() {
        if (selectedUser == null) {
            MessageAlert.showErrorMessage(primaryStage, "Selecteaza mai intai un utilizator din tabel!");
            return;
        }
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/gui/rapoarte-view.fxml"));
            Scene scene = new Scene(loader.load());

            Stage dialogStage = new Stage();
            dialogStage.setTitle("Rapoarte - " + selectedUser.getNume() + " " + selectedUser.getPrenume());
            dialogStage.initModality(Modality.WINDOW_MODAL);
            dialogStage.initOwner(primaryStage);
            dialogStage.setScene(scene);

            RapoarteController controller = loader.getController();
            controller.setService(raportService, selectedUser, dialogStage);

            dialogStage.show();
        } catch (IOException e) {
            MessageAlert.showErrorMessage(primaryStage, "Nu s-a putut deschide fereastra de rapoarte: " + e.getMessage());
        }
    }
}
