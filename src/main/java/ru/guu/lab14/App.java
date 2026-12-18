package ru.guu.lab14;

import java.net.URL;

import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.ParallelTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.Timeline;
import javafx.animation.TranslateTransition;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.stage.Stage;
import javafx.util.Duration;

/**
 * ЛЗ14: CSS-стилизация, переходы и движение круга по спирали.
 * Самостоятельная часть — пауза и продолжение той же анимации.
 *
 * Запуск: mvn clean javafx:run
 */
public class App extends Application {

    private static final double PANE_WIDTH = 640;
    private static final double PANE_HEIGHT = 640;
    private static final double CENTER_X = PANE_WIDTH / 2;
    private static final double CENTER_Y = PANE_HEIGHT / 2;

    /** r(t) = START_RADIUS + GROWTH * t, theta(t) = 2 * PI * TURNS * t. */
    private static final double START_RADIUS = 20;
    private static final double GROWTH = 180;
    private static final double TURNS = 3;
    private static final int FRAMES = 120;

    private final Circle circle = new Circle(CENTER_X + START_RADIUS, CENTER_Y, 22, Color.web("#38bdf8"));
    private final Label statusLabel = new Label("Готово");
    private final Button pauseButton = new Button("Пауза");

    private Timeline spiral;
    private ParallelTransition transitions;
    private boolean started;

    @Override
    public void start(Stage stage) {
        Pane pane = new Pane();
        pane.setPrefSize(PANE_WIDTH, PANE_HEIGHT);
        pane.setMinSize(PANE_WIDTH, PANE_HEIGHT);
        pane.getStyleClass().add("game-pane");
        circle.getStyleClass().add("circle");
        pane.getChildren().add(circle);

        spiral = createSpiral();

        Button startButton = new Button("Спираль");
        startButton.setOnAction(event -> startSpiral());

        pauseButton.setDisable(true);
        pauseButton.setOnAction(event -> togglePause());

        Button transitionsButton = new Button("Переходы");
        transitionsButton.setOnAction(event -> playTransitions());

        statusLabel.getStyleClass().add("status");
        HBox buttons = new HBox(12, startButton, pauseButton, transitionsButton);
        buttons.setAlignment(Pos.CENTER);
        VBox controls = new VBox(10,
                buttons,
                new Label("Спираль: r = 20 + 180·t, θ = 6π·t. Пауза сохраняет текущую позицию."),
                statusLabel);
        controls.setAlignment(Pos.CENTER);
        controls.setPadding(new Insets(14));

        BorderPane root = new BorderPane();
        root.setCenter(pane);
        root.setBottom(controls);

        Scene scene = new Scene(root, 700, 760);

        // styles.css лежит в ресурсах рядом с пакетом; проверяем, что ссылка не null.
        URL css = getClass().getResource("/ru/guu/lab14/styles.css");
        if (css == null) {
            throw new IllegalStateException("styles.css не найден в ресурсах: /ru/guu/lab14/styles.css");
        }
        scene.getStylesheets().add(css.toExternalForm());

        stage.setTitle("ЛЗ14 — анимация и стилизация");
        stage.setScene(scene);
        stage.show();

        spiral.statusProperty().addListener((observable, oldStatus, newStatus) -> {
            switch (newStatus) {
                case RUNNING -> {
                    statusLabel.setText("Выполняется");
                    pauseButton.setText("Пауза");
                    pauseButton.setDisable(false);
                }
                case PAUSED -> {
                    statusLabel.setText("Пауза");
                    pauseButton.setText("Продолжить");
                }
                case STOPPED -> {
                    if (started) {
                        statusLabel.setText("Завершено");
                    }
                    pauseButton.setDisable(true);
                    pauseButton.setText("Пауза");
                }
                default -> {
                }
            }
        });
    }

    /** Timeline по кадрам: координаты считаются от фиксированного центра, а не прибавляются. */
    private Timeline createSpiral() {
        Timeline timeline = new Timeline();
        Duration total = Duration.seconds(4);
        for (int frame = 0; frame <= FRAMES; frame++) {
            final double t = (double) frame / FRAMES;
            KeyFrame keyFrame = new KeyFrame(total.multiply(t), event -> placeAt(t));
            timeline.getKeyFrames().add(keyFrame);
        }
        timeline.setOnFinished(event -> {
            // Анимация завершена: фигура остаётся в конечной точке, кнопка паузы недоступна.
            started = false;
            statusLabel.setText("Завершено");
            pauseButton.setDisable(true);
        });
        return timeline;
    }

    private void placeAt(double t) {
        double radius = START_RADIUS + GROWTH * t;
        double theta = 2 * Math.PI * TURNS * t;
        circle.setCenterX(CENTER_X + radius * Math.cos(theta));
        circle.setCenterY(CENTER_Y + radius * Math.sin(theta));
    }

    private void startSpiral() {
        stopTransitions();
        started = true;
        statusLabel.setText("Выполняется");
        resetCircle();
        spiral.stop();
        spiral.playFromStart();
    }

    /** pause() сохраняет позицию, play() продолжает с неё; playFromStart() здесь не используется. */
    private void togglePause() {
        if (spiral.getStatus() == Timeline.Status.RUNNING) {
            spiral.pause();
        } else if (spiral.getStatus() == Timeline.Status.PAUSED) {
            spiral.play();
        }
    }

    /** Демонстрация TranslateTransition + ScaleTransition + FadeTransition с autoReverse. */
    private void playTransitions() {
        spiral.stop();
        stopTransitions();
        started = false;
        resetCircle();
        statusLabel.setText("Переходы: вперёд и обратно");

        TranslateTransition translate = new TranslateTransition(Duration.seconds(1), circle);
        translate.setByX(150);
        translate.setByY(100);

        ScaleTransition scale = new ScaleTransition(Duration.seconds(1), circle);
        scale.setToX(1.5);
        scale.setToY(1.5);

        FadeTransition fade = new FadeTransition(Duration.seconds(1), circle);
        fade.setFromValue(1.0);
        fade.setToValue(0.0);

        transitions = new ParallelTransition(translate, scale, fade);
        transitions.setInterpolator(Interpolator.EASE_BOTH);
        transitions.setAutoReverse(true);
        // Один цикл — только прямой проход; два цикла дают проход туда и обратно.
        transitions.setCycleCount(2);
        transitions.setOnFinished(event -> {
            resetCircle();
            statusLabel.setText("Готово");
        });
        transitions.playFromStart();
    }

    private void stopTransitions() {
        if (transitions != null) {
            transitions.stop();
        }
    }

    private void resetCircle() {
        circle.setTranslateX(0);
        circle.setTranslateY(0);
        circle.setScaleX(1);
        circle.setScaleY(1);
        circle.setOpacity(1);
        circle.setRadius(22);
        placeAt(0);
    }

    public static void main(String[] args) {
        launch(args);
    }
}
