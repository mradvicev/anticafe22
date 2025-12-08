package org.example.anticafe.controller;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.example.anticafe.model.TableSession;
import org.example.anticafe.service.AntiCafeService;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.OptionalDouble;

/**
 * Контроллер главного окна приложения.
 * Управляет всеми взаимодействиями пользователя с интерфейсом.
 */
public class MainController {

    private static final Logger logger = LogManager.getLogger(MainController.class);

    // Элементы интерфейса
    @FXML
    private ComboBox<Integer> tableSelector;

    @FXML
    private TextField pricePerMinuteField;

    @FXML
    private Label currentSumLabel;

    @FXML
    private ListView<String> tableStatusListView;

    @FXML
    private TextArea archiveStatsTextArea;

    @FXML
    private TextArea infoTextArea;

    @FXML
    private TabPane mainTabPane;

    @FXML
    private Tab currentStatsTab;

    @FXML
    private Tab archiveStatsTab;

    private final AntiCafeService service = new AntiCafeService(10);

    private Thread updateThread;
    private volatile boolean isRunning = true;

    /**
     * Инициализация контроллера и интерфейса.
     * Вызывается после загрузки FXML.
     */
    @FXML
    private void initialize() {
        logger.info("Инициализация MainController");
        setupTableSelector();
        setupPriceField();
        setupInfoText();
        updateCurrentStats();
        // Запуск потока обновления статистики каждую секунду
        startUpdateThread();
    }

    /**
     * Настройка выпадающего списка для выбора столика.
     */
    private void setupTableSelector() {
        for (int i = 1; i <= 10; i++) {
            tableSelector.getItems().add(i);
        }
        tableSelector.getSelectionModel().selectFirst();
    }

    /**
     * Начальная настройка поля цены.
     * Цена меняется только по кнопке onSetPrice().
     */
    private void setupPriceField() {
        pricePerMinuteField.setText(String.valueOf(service.getPricePerMinute()));
    }

    /**
     * Заполнение вкладки "Информация" многострочным текстом.
     */
    private void setupInfoText() {
        if (infoTextArea == null) {
            return;
        }

        infoTextArea.setText("""
                AntiCafe 11.0 litrov coffee
                
                1. Выберите столик слева.
                2. Введите цену за минуту в поле и нажмите кнопку «Установить цену».
                3. Нажмите «Посадить гостей», чтобы начать сессию.
                4. Нажмите «Освободить столик», чтобы завершить сессию и отправить её в архив.
                
                Разработал и выстрадал: Советов Александр, ИКБ-42
                Сделано с литрами кофе и в бессонные ночи
                """);
    }

    /**
     * Обработчик кнопки "Установить цену".
     */
    @FXML
    private void onSetPrice() {
        try {
            long price = Long.parseLong(pricePerMinuteField.getText());

            if (price <= 0) {
                showError("Цена должна быть больше 0");
                return;
            }

            service.setPricePerMinute(price);
            updateCurrentStats();
            showInfo("Цена успешно установлена: " + price + " руб/мин");
            logger.info("Цена успешно установлена: {}", price);
        } catch (NumberFormatException e) {
            showError("Введите целое число для цены");
            logger.warn("Некорректный ввод цены", e);
        }
    }

    /**
     * Обработчик кнопки "Посадить гостей".
     * Начинает сессию за выбранным столиком.
     */
    @FXML
    private void onStartSession() {
        try {
            Integer tableNumber = tableSelector.getValue();
            service.startSession(tableNumber);
            updateCurrentStats();
            logger.info("Сессия начата за столиком {}", tableNumber);
            showInfo("Гости посажены за столик " + tableNumber);
        } catch (IllegalStateException e) {
            showError("Столик уже занят!");
            logger.warn("Попытка посадить гостей за занятый столик", e);
        } catch (Exception e) {
            showError("Ошибка при посадке гостей");
            logger.error("Неожиданная ошибка при посадке гостей", e);
        }
    }

    /**
     * Обработчик кнопки "Освободить столик".
     * Завершает сессию за выбранным столиком.
     */
    @FXML
    private void onFinishSession() {
        try {
            Integer tableNumber = tableSelector.getValue();
            service.finishSession(tableNumber);
            updateCurrentStats();
            updateArchiveStats();
            logger.info("Сессия завершена за столиком {}", tableNumber);
            showInfo("Столик " + tableNumber + " освобожден");
        } catch (IllegalStateException e) {
            showError("Столик уже свободен!");
            logger.warn("Попытка освободить свободный столик", e);
        } catch (Exception e) {
            showError("Ошибка при освобождении столика");
            logger.error("Неожиданная ошибка при освобождении столика", e);
        }
    }

    /**
     * Обновление текущей статистики (какие столики заняты, сумма и т.д.).
     */
    private void updateCurrentStats() {
        try {
            tableStatusListView.getItems().clear();

            LocalDateTime now = LocalDateTime.now();

            // Отображение информации по каждому столику
            service.getAllTables().forEach(table -> {
                String status;
                if (table.isActive()) {
                    long minutes = table.getCurrentMinutes(now);
                    long payment = table.getCurrentPayment(now);
                    status = String.format(
                            "Столик %d: ЗАНЯТ / %d мин / %d руб",
                            table.getTableNumber(), minutes, payment
                    );
                } else {
                    status = String.format("Столик %d: СВОБОДЕН", table.getTableNumber());
                }
                tableStatusListView.getItems().add(status);
            });

            // Обновление общей суммы
            long totalSum = service.calculateCurrentSumForAll();
            currentSumLabel.setText(String.valueOf(totalSum));
        } catch (Exception e) {
            logger.error("Ошибка при обновлении текущей статистики", e);
        }
    }

    /**
     * Обновление архивной статистики (заработок, средний час и т.д.).
     */
    private void updateArchiveStats() {
        try {
            StringBuilder sb = new StringBuilder();
            sb.append("=== АРХИВНАЯ СТАТИСТИКА ===\n\n");

            // Общий заработок
            long totalEarned = service.getTotalEarned();
            sb.append("Общий заработок: ").append(totalEarned).append(" руб\n\n");

            // Среднее время за столиком
            OptionalDouble avgTime = service.getAverageTableTime();
            if (avgTime.isPresent()) {
                sb.append("Среднее время за столиком: ")
                        .append(String.format("%.1f", avgTime.getAsDouble()))
                        .append(" мин\n\n");
            }

            // Самый популярный столик
            Optional<TableSession> popular = service.getMostPopularTable();
            if (popular.isPresent()) {
                TableSession t = popular.get();
                sb.append("Самый популярный столик: ")
                        .append(t.getTableNumber())
                        .append(" (выбран ")
                        .append(t.getTimesSelected())
                        .append(" раз)\n\n");
            }

            // Самый прибыльный столик
            Optional<TableSession> profitable = service.getMostProfitableTable();
            if (profitable.isPresent()) {
                TableSession t = profitable.get();
                sb.append("Самый прибыльный столик: ")
                        .append(t.getTableNumber())
                        .append(" (заработок: ")
                        .append(t.getTotalPayment())
                        .append(" руб)\n\n");
            }

            sb.append("Завершено сессий: ").append(service.getTotalFinishedSessions());

            archiveStatsTextArea.setText(sb.toString());
            logger.info("Архивная статистика обновлена");
        } catch (Exception e) {
            logger.error("Ошибка при обновлении архивной статистики", e);
        }
    }


    /**
     * Запуск фонового потока для обновления текущей статистики каждую секунду.
     */
    private void startUpdateThread() {
        updateThread = new Thread(() -> {
            while (isRunning) {
                try {
                    Thread.sleep(1000);
                    Platform.runLater(this::updateCurrentStats);
                } catch (InterruptedException e) {
                    logger.info("Поток обновления прерван");
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        });

        updateThread.setDaemon(true);
        updateThread.start();
        logger.info("Поток обновления статистики запущен");
    }

    /**
     * Вспомогательный метод для показа информационного окна.
     *
     * @param message сообщение для показа
     */
    private void showInfo(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Информация");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    /**
     * Вспомогательный метод для показа окна ошибки.
     *
     * @param message сообщение об ошибке
     */
    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Ошибка");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}

