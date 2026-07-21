package edu.augustana.csc305.project.views;

import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

public class LandingScreen  {
    private VBox landingView;
    
    public LandingScreen() {
        landingView = new VBox(30);
        landingView.setAlignment(Pos.CENTER);
        landingView.setStyle("-fx-background-color: " + Screens.BLUE_BG + ";");
        

        Label title = new Label("Welcome to ARCEE Tournaments");
        title.setFont(Font.font("Arial", FontWeight.BOLD, 48));
        title.setStyle("-fx-text-fill: white;");
        
        Label subtitle = new Label("Get started by logging in or creating an account");
        subtitle.setFont(Font.font("Arial", 18));
        subtitle.setStyle("-fx-text-fill: " + Screens.TEXT_MUTED + ";");
        

        Button loginBtn = new Button("Login");
        loginBtn.setPrefSize(200, 50);
        Screens.applyYellowButton(loginBtn);
        loginBtn.setOnAction(e -> Screens.switchScene(Screens.getLoginScene()));
        
        Button signupBtn = new Button("Sign Up");
        signupBtn.setPrefSize(200, 50);
        Screens.applyYellowButton(signupBtn);
        signupBtn.setOnAction(e -> Screens.switchScene(Screens.getSignupScene()));

//        Button GuestBtn = new Button("Continue as Guest");
//        GuestBtn.setPrefSize(200, 50);
//        Screens.applyYellowButton(GuestBtn);
//        GuestBtn.setOnAction(e -> Screens.switchScene(Screens.getDashboardScene()));

        landingView.getChildren().addAll(title, subtitle, loginBtn, signupBtn);
    }
   
    public VBox getView() {
        return landingView;
    }
}