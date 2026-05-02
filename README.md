# Микросервисная система бронирования отелей с REST API

Микросервисная архитектура для системы управления отелем и его комнатами с использованием:
1. Spring Boot
2. Spring Cloud
3. JWT.

## Архитектура

Система состоит из 4 микросервисов:

1. **Eureka Server**   (порт 9999) # Service Discovery
2. **API Gateway**     (порт 8888) # Маршрутизация и JWT аутентификация
3. **Hotel Service**   (порт 7777) # Управление отелями и номерами
4. **Booking Service** (порт 7776) # Бронирование и управление пользователями

### Структура проекта

```
hotel-microservices/
├── eureka-server/    # Service Discovery
├── api-gateway/      # API Gateway с JWT
├── hotel-service/    # Управление отелями
├── booking-service/  # Бронирование и пользователи
└── pom.xml
```

## Стек технологий

### Инструменты

- Java 17+
- Spring Boot 3.2.0
- Spring Cloud 2023.0.0
- Spring Security + JWT
- Spring Data JPA
- H2 Database (in-memory)
- Spring Cloud Gateway
- Spring Cloud Eureka
- Lombok
- Manual Mappers
- Swagger/OpenAPI

### Предварительные требования

- Java 17 или выше
- Maven 3.6 или выше

## Запуск и проверка

### Запуск

1. **Запуск Eureka Server:**
```bash
cd eureka-server
mvn spring-boot:run

cd ../hotel-service
mvn spring-boot:run

cd ../booking-service
mvn spring-boot:run

cd ../api-gateway
mvn spring-boot:run
```

### Проверка работы

- **Eureka Dashboard**: http://localhost:9999
- **API Gateway**: http://localhost:8888
- **API Gateway Health**: http://localhost:8888/health
- **Hotel Service H2 Console**: http://localhost:7777/h2-console
- **Booking Service H2 Console**: http://localhost:7776/h2-console
- **Hotel Service Swagger**: http://localhost:7777/swagger-ui.html
- **Booking Service Swagger**: http://localhost:7776/swagger-ui.html

### Регистрация и аутентификация

```bash
# Регистрация пользователя
POST http://localhost:8888/api/bookings/user/register
{
  "username": "ilya",
  "password": "pass"
}

# Аутентификация
POST http://localhost:8888/api/bookings/user/auth
{
  "username": "ilya",
  "password": "pass"
}
```

### Управление отелями (нужен ADMIN)

```bash
# Создать отель
POST http://localhost:8888/api/hotels
Authorization: Bearer <YOUR_JWT_TOKEN>
{
  "name": "Grand Hotel",
  "address": "123 Main St"
}

# Создать номер
POST http://localhost:8888/api/hotels/rooms
Authorization: Bearer <YOUR_JWT_TOKEN>
{
  "hotelId": 1,
  "number": "101",
  "available": true,
  "timesBooked": 0
}
```

### Бронирование

```bash
# Получить доступные номера
GET http://localhost:8888/api/hotels/rooms?startDate=2026-05-01&endDate=2026-05-06

# Получить рекомендованные номера
GET http://localhost:8888/api/hotels/rooms/recommend?startDate=2026-05-01&endDate=2026-05-06

# Создать бронирование
POST http://localhost:8888/api/bookings/booking
Authorization: Bearer <JWT_TOKEN>
{
  "roomId": 1,
  "startDate": "2026-05-01",
  "endDate": "2026-05-06",
  "autoSelect": false
}

# Получить историю бронирований
GET http://localhost:8888/api/bookings/bookings
Authorization: Bearer <JWT_TOKEN>
```

## Особенности реализации

### Распределенные транзакции

Система использует паттерн Saga для обеспечения согласованности данных между сервисами:

1. Booking Service создает бронирование в статусе PENDING
2. Вызывается Hotel Service для подтверждения доступности номера
3. При успехе - бронирование переводится в CONFIRMED
4. При ошибке или исключении (при вызове hotel-service) - выполняется компенсация (CANCELLED)

### JWT Аутентификация

- Токены действительны 1 час
- Роли: USER, ADMIN
- Gateway проверяет JWT и передает информацию о пользователе в заголовках

### Алгоритм равномерной загрузки

Hotel Service ведет счетчик `times_booked` для каждого номера. При автоподборе номера система выбирает номера с наименьшим количеством бронирований.

### Уникальность

Каждое бронирование имеет уникальный `requestId` для предотвращения дублирования при повторных запросах.

### Отображение объектов

В проекте используются:
- `HotelMapper` - маппинг между Hotel/Room сущностями и DTO
- `BookingMapper` - маппинг между Booking/User сущностями и DTO

Это обеспечивает полный контроль над процессом преобразования объектов и исключает проблемы с компиляцией.