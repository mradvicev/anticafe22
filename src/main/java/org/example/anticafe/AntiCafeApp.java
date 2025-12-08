package org.example.anticafe;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;

/**
 * Главное приложение. Точка входа для JavaFX.
 */
public class AntiCafeApp extends Application {
    private static final Logger logger = LogManager.getLogger(AntiCafeApp.class);

    /**
     * Запуск приложения с загрузкой FXML и отображением окна.
     * @param stage главное окно приложения
     */
    @Override
    public void start(Stage stage) {
        try {
            logger.info("Запуск приложения AntiCafe");

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/fxml/MainView.fxml")
            );

            Scene scene = new Scene(loader.load(), 900, 610);

            // Подключение CSS стилей
            String css = getClass().getResource("/css/style.css").toExternalForm();
            scene.getStylesheets().add(css);


            stage.setTitle("Система управления антикафе");
            stage.setScene(scene);
            stage.show();

            logger.info("Приложение успешно запущено");
        } catch (IOException e) {
            logger.error("Ошибка при загрузке интерфейса", e);
            System.err.println("Ошибка загрузки FXML: " + e.getMessage());
        }
    }

    public static void main(String[] args) {
        launch(AntiCafeApp.class, args);
    }

}
