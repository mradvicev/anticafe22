package org.example.anticafe.model;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Модель сессии за столиком.
 * Отслеживает время начала и окончания, а также итоговую стоимость.
 */
public class TableSession {
    /** Номер столика (1–10). */
    private final int tableNumber;
    /** Время начала текущей или последней сессии. */
    private LocalDateTime startTime;
    /** Время окончания сессии; null, если сессия ещё активна. */
    private LocalDateTime endTime;
    /** Признак того, что столик сейчас занят. */
    private boolean active;
    /** Длительность завершённой сессии в минутах. */
    private long totalMinutes;
    /** Итоговая стоимость завершённой сессии. */
    private long totalPayment;
    /** Количество раз, когда этот столик выбирали. */
    private long timesSelected;
    /** Тариф (руб./мин) на момент старта текущей или последней сессии. */
    private long pricePerMinuteAtStart;


    /**
     * Конструктор сессии столика.
     * @param tableNumber номер столика (1-10)
     */
    public TableSession(int tableNumber) {
        this.tableNumber = tableNumber;
        this.active = false;
        this.totalMinutes = 0;
        this.totalPayment = 0;
        this.timesSelected = 0;
    }

    /**
     * Начинает сессию за столиком.
     * @param start время начала
     * @param pricePerMinute текущая цена за минуту
     */
    public void start(LocalDateTime start, long pricePerMinute) {
        this.startTime = start;
        this.endTime = null;
        this.active = true;
        this.pricePerMinuteAtStart = pricePerMinute; // фиксируем цену
        this.timesSelected++;
    }

    // каждая начатая минута считается полностью
    private long calculateMinutes(LocalDateTime from, LocalDateTime to) {
        long seconds = Duration.between(from, to).getSeconds();
        if (seconds < 0) {
            return 0;
        }
        return (seconds / 60) + 1;
    }


    /**
     * Завершение сессии за столиком.
     * @param end время окончания сессии
     */
    public void finish(LocalDateTime end) {
        if (!active) {
            throw new IllegalStateException("Столик " + tableNumber + " уже свободен");
        }
        this.endTime = end;
        this.totalMinutes = calculateMinutes(startTime, endTime);
        this.totalPayment = totalMinutes * pricePerMinuteAtStart; // цена, с которой стартовали
        this.active = false;
    }


    /**
     * Получить текущее время нахождения в минутах (для активной сессии).
     * @param now текущее время
     * @return количество минут с начала сессии
     */
    public long getCurrentMinutes(LocalDateTime now) {
        if (!active || startTime == null) {
            return 0;
        }
        return calculateMinutes(startTime, now);
    }

    /**
     * Получить текущую стоимость (для активной сессии).
     * @param now текущее время
     * @return стоимость в текущий момент
     */
    public long getCurrentPayment(LocalDateTime now) {
        if (!active || startTime == null) {
            return 0;
        }
        return getCurrentMinutes(now) * pricePerMinuteAtStart;
    }


    // Геттеры
    /**
     * Возвращает номер столика.
     *
     * @return номер столика
     */
    public int getTableNumber() {
        return tableNumber;
    }

    /**
     * Возвращает время начала сессии.
     *
     * @return время старта или null, если сессия ещё не начиналась
     */
    public LocalDateTime getStartTime() {
        return startTime;
    }

    /**
     * Возвращает время окончания сессии.
     *
     * @return время окончания или null, если сессия ещё активна
     */
    public LocalDateTime getEndTime() {
        return endTime;
    }

    /**
     * Показывает, активна ли сессия.
     *
     * @return true, если столик сейчас занят
     */
    public boolean isActive() {
        return active;
    }

    /**
     * Возвращает общее количество минут завершённой сессии.
     *
     * @return суммарное число минут за все посещения
     */
    public long getTotalMinutes() {
        return totalMinutes;
    }

    /**
     * Возвращает общую стоимость завершённой сессии.
     *
     * @return сумма оплаты в денежных единицах
     */
    public long getTotalPayment() {
        return totalPayment;
    }

    /**
     * Возвращает количество раз, когда этот столик выбирали.
     *
     * @return число выборов столика
     */
    public long getTimesSelected() {
        return timesSelected;
    }
}
