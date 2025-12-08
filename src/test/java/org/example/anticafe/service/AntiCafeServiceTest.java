package org.example.anticafe.service;

import org.example.anticafe.model.TableSession;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.util.Optional;
import java.util.OptionalDouble;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit-тесты для сервиса AntiCafeService.
 * Проверяют корректность расчётов и управления столиками.
 */
@DisplayName("AntiCafeService тесты")
class AntiCafeServiceTest {

    private AntiCafeService service;

    @BeforeEach
    void setUp() {
        service = new AntiCafeService(10);
        service.setPricePerMinute(5);
    }

    @Test
    @DisplayName("Тест инициализации сервиса")
    void testInitialization() {
        assertEquals(10, service.getAllTables().size(), "Должно быть 10 столиков");
        assertEquals(5, service.getPricePerMinute(), "Цена должна быть 5");
    }

    @Test
    @DisplayName("Тест установки цены")
    void testSetPrice() {
        service.setPricePerMinute(10);
        assertEquals(10, service.getPricePerMinute(), "Цена должна быть обновлена на 10");
    }

    @Test
    @DisplayName("Тест отрицательной цены")
    void testNegativePrice() {
        assertThrows(IllegalArgumentException.class,
                () -> service.setPricePerMinute(-5),
                "Цена не должна быть отрицательной");
    }

    @Test
    @DisplayName("Тест начала сессии")
    void testStartSession() {
        service.startSession(1);
        assertEquals(1, service.getActiveTables().size(), "Должна быть 1 активная сессия");
        assertTrue(service.getActiveTables().get(0).isActive(), "Столик должен быть активным");
    }

    @Test
    @DisplayName("Тест двойного начала сессии (ошибка)")
    void testDoubleStartSession() {
        service.startSession(1);
        assertThrows(IllegalStateException.class,
                () -> service.startSession(1),
                "Нельзя начать сессию для уже занятого столика");
    }

    @Test
    @DisplayName("Тест окончания сессии")
    void testFinishSession() throws InterruptedException {
        service.startSession(1);
        Thread.sleep(100);
        service.finishSession(1);

        assertEquals(0, service.getActiveTables().size(), "Активных сессий не должно быть");
        assertTrue(service.getTotalEarned() > 0, "Должен быть заработок");
    }

    @Test
    @DisplayName("Тест расчёта суммы для всех")
    void testCalculateCurrentSum() {
        service.startSession(1);
        service.startSession(2);

        long sum = service.calculateCurrentSumForAll();
        assertTrue(sum > 0, "Сумма должна быть положительной");
        assertEquals(2, service.getActiveTables().size(), "Должно быть 2 активных столика");
    }

    @Test
    @DisplayName("Тест получения среднего времени")
    void testAverageTime() throws InterruptedException {
        service.startSession(1);
        Thread.sleep(100);
        service.finishSession(1);

        OptionalDouble avgTime = service.getAverageTableTime();
        assertTrue(avgTime.isPresent(), "Среднее время должно быть доступно");
        assertTrue(avgTime.getAsDouble() > 0, "Среднее время должно быть положительным");
    }

    @Test
    @DisplayName("Тест самого популярного столика")
    void testMostPopularTable() {
        service.startSession(3);
        service.finishSession(3);
        service.startSession(3);
        service.finishSession(3);

        Optional<TableSession> popular = service.getMostPopularTable();
        assertTrue(popular.isPresent(), "Самый популярный столик должен быть найден");
        assertEquals(3, popular.get().getTableNumber(), "Популярный столик должен быть №3");
    }

    @Test
    @DisplayName("Тест самого прибыльного столика")
    void testMostProfitableTable() throws InterruptedException {
        service.startSession(5);
        Thread.sleep(100);
        service.finishSession(5);

        Optional<TableSession> profitable = service.getMostProfitableTable();
        assertTrue(profitable.isPresent(), "Самый прибыльный столик должен быть найден");
        assertEquals(5, profitable.get().getTableNumber(), "Прибыльный столик должен быть №5");
    }
}
