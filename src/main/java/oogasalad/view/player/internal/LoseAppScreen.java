package oogasalad.view.player.internal;

import java.util.ResourceBundle;
import java.util.function.Consumer;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import oogasalad.controller.core.api.Outcome;
import oogasalad.view.core.internal.AbstractAppScreen;

/**
 * Screen displayed when the user loses the level.
 */
public class LoseAppScreen extends AbstractAppScreen {

  private static final ResourceBundle PROPS = ResourceBundle.getBundle("oogasalad.view.player.LoseAppScreen");

  public LoseAppScreen(Consumer<Outcome> onOutcome) {
    super(onOutcome);
  }

  @Override
  protected Parent createRoot() {
    BorderPane root = new BorderPane();
    root.getStylesheets().add(getClass().getResource("/oogasalad/view/player/result-screen.css").toExternalForm());
    root.getStyleClass().add("screen-root");

    VBox container = new VBox(28);
    container.getStyleClass().add("result-card");
    container.setAlignment(Pos.CENTER);

    Label title = new Label(s("title.text"));
    title.getStyleClass().add("result-title");

    HBox actions = new HBox(16);
    actions.setAlignment(Pos.CENTER);

    Button tryAgainButton = new Button(s("try.again.button.text"));
    tryAgainButton.getStyleClass().add("result-button");
    tryAgainButton.setOnAction(event -> onOutcome.accept(Outcome.OPEN_GAMEPLAY));

    Button playSomethingButton = new Button(s("play.something.button.text"));
    playSomethingButton.getStyleClass().add("result-button");
    playSomethingButton.setOnAction(event -> onOutcome.accept(Outcome.OPEN_PLAYER_ENTRY));

    Button homeButton = new Button(s("home.button.text"));
    homeButton.getStyleClass().add("result-button");
    homeButton.setOnAction(event -> onOutcome.accept(Outcome.BACK_TO_MENU));

    actions.getChildren().addAll(tryAgainButton, playSomethingButton, homeButton);
    container.getChildren().addAll(title, actions);
    root.setCenter(container);
    return root;
  }

  private String s(String key) {
    return PROPS.getString(key);
  }
}
