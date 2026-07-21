package edu.augustana.csc305.project.views;

import java.util.Map;

import edu.augustana.csc305.project.models.Role;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

public class Signup extends BorderPane {
    private final Button signupButton = new Button("Sign Up");
    private final SignupFormView formView = new SignupFormView();
    private final Screens.NavBar navBar = new Screens.NavBar();
    public static final ImageView logo = new ImageView(
            new Image("file:src/main/java/edu/augustana/csc305/project/images/logo.png"));
    public static final Map<String, Long> schools= edu.augustana.csc305.project.controller.TeamDB.getAllTeamNames(); //key: school name, value: team id we get them and store them for later use

    public Signup() {
        setTop(navBar);
        getStyleClass().add("signup-container");
        setStyle(" -fx-background-color: #1E3A8A;");
        logo.setFitWidth(150);
        logo.setFitHeight(150);
        formView.getChildren().add(0, logo);
        setCenter(formView);
        formView.setAlignment(Pos.CENTER);
    }

    public TextField getEmailTextField() {
        return formView.getEmail();
    }
    
    public TextField getUserNameTextField() {
        return formView.getUserName();
    }

    public TextField getPassWordTextField() {
        return formView.getPassWord();
    }
 

    public ComboBox<Role> getRoleTextField() {
        return formView.getRole();
    }

    public ComboBox<String> getSchoolTextField() {
        return formView.getSchool();
    }
    public Button getSignupButton() {
        return this.signupButton;
    }

    private HBox buildButtonBox() {
        signupButton.getStyleClass().addAll("accent", "large");
        signupButton.setMinWidth(200);
        Screens.applyYellowButton(signupButton);

        HBox buttonBox = new HBox(this.signupButton);
        buttonBox.setAlignment(Pos.CENTER);
        buttonBox.setPadding(new Insets(20, 0, 0, 0));
        return buttonBox;
    }

    private class SignupFormView extends VBox {
        private final Label titleLabel = new Label("Create Account");
        private final TextField email = new TextField();
        private final TextField userName = new TextField();
        private final PasswordField passWord = new PasswordField();
        private final ComboBox<Role> role = new ComboBox<>();
        private final ComboBox<String> school = new ComboBox<>();
        {
            role.getItems().addAll(
                    Role.PLAYER,
                    Role.STUDENT,
                    Role.REFEREE,
                    Role.COACH,
                    Role.ORGANIZER);
        }

        
        {
            // Populate school ComboBox with team names from the database
            try {
        
                school.getItems().clear();
                school.getItems().add("None");
                school.getItems().addAll(schools.keySet());//keys are school names, values are team ids
            } catch (Exception e) {
                System.out.println("Error fetching teams for signup form: " + e.getMessage());
            }
        }

        public SignupFormView() {
            titleLabel.getStyleClass().add("title-2");
           
            email.setPromptText("Email");           
            email.setMinWidth(300);

            userName.setPromptText("Username");
            userName.setMinWidth(300);
            
            passWord.setPromptText("Password");
            passWord.setMinWidth(300);

            role.setPromptText("Select Role");
            role.setVisibleRowCount(5);
            role.setMinWidth(300);

            school.setPromptText("Select School");
            school.setVisibleRowCount(5);
            school.setMinWidth(300);

            VBox formCard = new VBox(15);
            formCard.getStyleClass().add("card");
            formCard.setStyle("-fx-padding: 30; -fx-background-radius: 8;");
            formCard.setMaxWidth(400);
            formCard.setAlignment(Pos.CENTER);

            formCard.getChildren().addAll(titleLabel, email, userName, passWord, role,school, buildButtonBox());
            getChildren().add(formCard);
            setSpacing(10);
            setAlignment(Pos.CENTER);
        }

        public TextField getUserName() {
            return userName;
        }

        public TextField getPassWord() {
            return passWord;
        }

        public ComboBox<Role> getRole() {
            return role;
        }
        
        public TextField getEmail() {
            return email;
        }

        public ComboBox<String> getSchool() {
            return school;
        }
    }
}