package gui;

import Service.UtilizatorService;
import domain.Utilizator;
import exceptions.RepoException;
import exceptions.ServiceException;
import exceptions.ValidationException;
import javafx.fxml.FXML;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

public class EditUserController {
    @FXML
    private TextField numeField;
    @FXML
    private TextField prenumeField;

    private UtilizatorService utilizatorService;
    private Utilizator utilizator;
    private Stage dialogStage;

    /**
     * Injects the user service, the stage, and the user to edit (or null when adding).
     *
     * @param utilizatorService the user service
     * @param dialogStage       the stage of this view
     * @param utilizator        the selected user to edit, or null for creating a new user
     */
    public void setService(UtilizatorService utilizatorService, Stage dialogStage,Utilizator utilizator) {
        this.utilizatorService = utilizatorService;
        this.utilizator = utilizator;
        this.dialogStage = dialogStage;

        if(utilizator != null){
            numeField.setText(utilizator.getNume());
            prenumeField.setText(utilizator.getPrenume());
        }
    }

    @FXML
    public void handleSave(){
        String nume = numeField.getText().trim();
        String prenume = prenumeField.getText().trim();

        try{
            if(utilizator == null){
                utilizatorService.addUtilizator(nume, prenume);
            }
            else{
                utilizatorService.updateUtilizator(utilizator.getId(), nume, prenume);
            }
            dialogStage.close();
        } catch(ValidationException | RepoException | ServiceException | IllegalArgumentException e){
            MessageAlert.showErrorMessage(dialogStage, e.getMessage());
        }
    }

    @FXML
    public void handleCancel(){
        dialogStage.close();
    }
}
