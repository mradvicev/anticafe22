package org.example.anticafe.service;

import org.example.anticafe.model.TableSession;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Основной сервис управления антикафе.
 * Управляет столиками, расчётами и архивной статистикой.
 */
public class AntiCafeService {
    private static final Logger logger = LogManager.getLogger(AntiCafeService.class);

    private final List<TableSession> tables = new ArrayList<>();
    private long pricePerMinute = 5;

    private long totalEarned = 0;
    private long totalOccupiedMinutes = 0;
    private long totalFinishedSessions = 0;

    /**
     * Конструктор сервиса с указанием количества столиков.
     * @param tableCount количество столиков (обычно 10)
     */
    public AntiCafeService(int tableCount) {
        for (int i = 1; i <= tableCount; i++) {
            tables.add(new TableSession(i));
        }
        logger.info("Антикафе инициализировано с {} столиками", tableCount);
    }

    /**
     * Установить цену за одну минуту.
     * @param pricePerMinute цена в денежных единицах
     */
    public void setPricePerMinute(long pricePerMinute) {
        if (pricePerMinute <= 0) {
            throw new IllegalArgumentException("Цена должна быть положительной");
        }
        this.pricePerMinute = pricePerMinute;
        logger.info("Цена установлена: {} за минуту", pricePerMinute);
    }

    /**
     * Получить текущую цену за минуту.
     * @return цена за минуту
     */
    public long getPricePerMinute() {
        return pricePerMinute;
    }

    /**
     * Начать сессию за указанным столиком.
     * @param tableNumber номер столика (1-10)
     */
    public void startSession(int tableNumber) {
        TableSession table = getTable(tableNumber);
        if (table.isActive()) {
            throw new IllegalStateException("Столик " + tableNumber + " уже занят");
        }
        table.start(LocalDateTime.now(), pricePerMinute); // фиксируем текущую цену
        logger.info("Гости посажены за столик {}", tableNumber);
    }


    /**
     * Завершить сессию за указанным столиком.
     * @param tableNumber номер столика (1-10)
     */
    public void finishSession(int tableNumber) {
        TableSession table = getTable(tableNumber);
        if (!table.isActive()) {
            throw new IllegalStateException("Столик " + tableNumber + " уже свободен");
        }
        LocalDateTime now = LocalDateTime.now();
        table.finish(now);
        totalEarned += table.getTotalPayment();

        totalOccupiedMinutes += table.getTotalMinutes();
        totalFinishedSessions++;

        logger.info("Столик {} освобожден. Заработано: {}", tableNumber, table.getTotalPayment());
    }

    /**
     * Получить список активных столиков.
     * @return список активных столиков
     */
    public List<TableSession> getActiveTables() {
        return tables.stream()
                .filter(TableSession::isActive)
                .collect(Collectors.toUnmodifiableList());
    }

    /**
     * Получить список всех столиков.
     * @return снимок всех столиков
     */
    public List<TableSession> getAllTables() {
        return new ArrayList<>(tables);
    }

    /**
     * Рассчитать общую сумму на текущий момент (для всех активных столиков).
     * @return сумма, которую нужно заплатить за все активные столики
     */
    public long calculateCurrentSumForAll() {
        LocalDateTime now = LocalDateTime.now();
        return tables.stream()
                .filter(TableSession::isActive)     // фильтруем активные
                .mapToLong(t -> t.getCurrentPayment(now))  // преобразуем в суммы
                .sum();  // суммируем
    }



    /**
     * Рассчитать стоимость для одного активного столика.
     * @param tableNumber номер столика
     * @return стоимость за этот столик
     */
    public long calculatePaymentForTable(int tableNumber) {
        TableSession table = getTable(tableNumber);
        if (!table.isActive()) {
            return 0;
        }
        return table.getCurrentPayment(LocalDateTime.now());
    }

    /**
     * Получить среднее время нахождения за столиком (архивная статистика).
     * @return среднее время в минутах
     */
    public OptionalDouble getAverageTableTime() {
        if (totalFinishedSessions == 0) {
            return OptionalDouble.empty();
        }
        return OptionalDouble.of((double) totalOccupiedMinutes / totalFinishedSessions);
    }

    /**
     * Получить самый популярный столик (выбирался чаще всего).
     * @return самый популярный столик или пусто
     */
    public Optional<TableSession> getMostPopularTable() {
        return tables.stream()
                .max(Comparator.comparingLong(TableSession::getTimesSelected));
    }

    /**
     * Получить столик, который заработал больше всего денег.
     * @return самый прибыльный столик или пусто
     */
    public Optional<TableSession> getMostProfitableTable() {
        return tables.stream()
                .max(Comparator.comparingLong(TableSession::getTotalPayment));
    }

    /**
     * Получить общий заработок со всех столиков (архивная статистика).
     * @return общий заработок
     */
    public long getTotalEarned() {
        return totalEarned;
    }

    /**
     * Получить количество завершённых сессий.
     * @return количество сессий
     */
    public long getTotalFinishedSessions() {
        return totalFinishedSessions;
    }

    /**
     * Получить столик по номеру.
     * @param number номер столика
     * @return столик или исключение, если номер неверный
     */
    private TableSession getTable(int number) {
        return tables.stream()
                .filter(t -> t.getTableNumber() == number)
                .findFirst()
                .orElseThrow(() -> {
                    logger.error("Столик {} не существует", number);
                    return new IllegalArgumentException("Столик " + number + " не существует");
                });
    }
}
