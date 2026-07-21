package edu.augustana.csc305.project.views;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.image.*;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

public class Login extends BorderPane {
    private final Button loginButton = new Button("Log In");
    private LoginFormView formView = new LoginFormView();
    private final Screens.NavBar navBar = new Screens.NavBar();

    public Login() {
        getStyleClass().add("login-container");
        setStyle("-fx-background-color: " + Screens.BLUE_BG + ";");
        setTop(navBar);
        setCenter(formView);
        formView.setAlignment(Pos.CENTER);
    }

    public TextField getUserNameTextField() {
        return formView.getUserName();
    }

    public TextField getPassWordTextField() {
        return formView.getPassWord();
    }

    public Button getLoginButton() {
        return this.loginButton;
    }

    private HBox buildButtonBox() {
        loginButton.getStyleClass().addAll("accent", "large");
        loginButton.setMinWidth(200);
        Screens.applyYellowButton(loginButton);
        HBox buttonBox = new HBox(this.loginButton);
        buttonBox.setAlignment(Pos.CENTER);
        buttonBox.setPadding(new Insets(20, 0, 0, 0));
        return buttonBox;
    }

    private class LoginFormView extends VBox {
        private final Label titleLabel = new Label("Log In");
        private final TextField userName = new TextField();
        private final PasswordField passWord = new PasswordField();
         public static final ImageView logo = new ImageView(
                new Image("file:src/main/java/edu/augustana/csc305/project/images/logo.png"));
                
        private LoginFormView() {
            logo.setFitHeight(150);
            logo.setFitWidth(150);
            titleLabel.getStyleClass().add("title-2");
            userName.setPromptText("Username");
            userName.setMinWidth(300);
            passWord.setPromptText("Password");
            passWord.setMinWidth(300);

            VBox formCard = new VBox(15);
            formCard.getStyleClass().add("card");
            formCard.setStyle("-fx-padding: 30; -fx-background-radius: 8;");
            formCard.setMaxWidth(400);
            formCard.setAlignment(Pos.CENTER);

            formCard.getChildren().addAll(logo, titleLabel, userName, passWord, buildButtonBox());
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
    }
}
