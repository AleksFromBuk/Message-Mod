# Message Mod (Fabric, Mojang mappings, Protobuf, Hibernate, Testcontainers)

Fabric мод для Minecraft 1.21.8 с полной интеграцией Protobuf, Hibernate и автоматическим тестированием.

## 🚀 Особенности

- **Minecraft 1.21.8** с официальными Mojang mappings
- **Protobuf v3** для сетевой коммуникации
- **Hibernate 6.6 + HikariCP** для работы с PostgreSQL
- **Автоматическое создание схемы** через Hibernate (без Liquibase)
- **Полный набор тестов**: unit + интеграционные + E2E
- **Testcontainers** для изолированного тестирования БД
- **Rate limiting** защита от спама (1 сообщение/секунду)
- **GUI интерфейс** с экраном отправки сообщений

## 📋 Требования

- **JDK 21**
- **Gradle 8.14** (включен в проект)
- **Minecraft 1.21.8**
- **Fabric Loader 0.16.14 + Fabric API 0.130.0+1.21.8**
- **Docker** (только для запуска интеграционных тестов)

## 🛠 Быстрый старт

### Сборка и установка

```bash
# Клонирование и сборка
git clone <repository-url>
cd message-mod

# Сборка мода
./gradlew build

# Готовый мод будет в build/libs/message-mod-1.0.0.jar
# Скопируйте его в папку mods вашего клиента/сервера Minecraft
```

### Запуск в разработке

```bash
# Запуск клиента для тестирования
./gradlew runClient

# Запуск сервера для тестирования  
./gradlew runServer
```

## 🎮 Использование

1. **В игре нажмите M** чтобы открыть экран сообщений
2. **Введите текст** (до 256 символов)
3. **Нажмите Send** - сообщение отправится на сервер
4. **Сообщение сохранится** в PostgreSQL с UUID игрока

## 🗄 База данных

### Конфигурация БД

Для работы мода требуется PostgreSQL. Настройки подключения через переменные окружения:

```bash
DB_URL=jdbc:postgresql://localhost:5432/minecraft_db
DB_USERNAME=your_username  
DB_PASSWORD=your_password
```

Или системные свойства:
```bash
-DDB_URL=... -DDB_USERNAME=... -DDB_PASSWORD=...
```

**Значения по умолчанию:**
- URL: `jdbc:postgresql://localhost:5432/minecraft_db`
- Username: `minecraft_user`
- Password: `minecraft_password`

### Схема БД

Схема создается автоматически при первом запуске через Hibernate:
```sql
CREATE TABLE messages (
  id   SERIAL PRIMARY KEY,
  uuid UUID NOT NULL,
  text VARCHAR(256) NOT NULL
);
CREATE INDEX idx_messages_uuid ON messages(uuid);
```

## 🧪 Тестирование

Проект включает комплексную систему тестирования:

### Типы тестов

- **Unit тесты** (`*Test.java`) - быстрые тесты бизнес-логики
- **Интеграционные тесты** (`*IT.java`) - тесты с реальной БД через Testcontainers
- **E2E тесты** - полная проверка потока данных

### Запуск тестов

```bash
# Все тесты (требует Docker для интеграционных тестов)
./gradlew test

# Только unit-тесты (быстро, без Docker)
./gradlew test --tests "*Test"

# Только интеграционные тесты (требует Docker)
./gradlew test --tests "*IT"

# Конкретный тестовый класс
./gradlew test --tests "com.example.messagemod.MessageNetworkIntegrationTest"

# Без интеграционных тестов (если Docker не установлен)
./gradlew test -x test --tests "*IT"
```

### Структура тестов

```
src/test/java/com/example/messagemod/
├── ProtobufRoundTripTest.java      # Проверка сериализации Protobuf
├── RateLimiterTest.java            # Тесты rate limiting
├── MessageServiceTest.java         # Юнит-тесты сервиса сообщений
├── HibernateRepositoryIT.java      # Интеграция с Hibernate + PostgreSQL
├── MessageNetworkIntegrationTest.java # E2E тест сетевого взаимодействия
└── FullMessageFlowIntegrationTest.java # Полный поток данных
```

**Важно:** Интеграционные тесты (`*IT.java`) требуют запущенного Docker для работы Testcontainers.

## 🏗 Архитектура

### Структура проекта

```
message-mod/
├── src/main/
│   ├── proto/message.proto                    # Protobuf схема
│   ├── java/com/example/messagemod/
│   │   ├── MessageMod.java                   # Главный класс (сервер)
│   │   ├── MessageModClient.java             # Клиентский класс
│   │   ├── screen/MessageScreen.java         # GUI экран
│   │   ├── network/                          # Сетевой слой
│   │   ├── domain/                           # Бизнес-логика
│   │   ├── db/
│   │   └── infra/                            # Инфраструктура
│   └── resources/
│       ├── fabric.mod.json
│       ├── assets/messagemod/lang/           # Локализация
│       └──db/
└── src/test/...                              # Полный набор тестов

```

### Ключевые компоненты

- **MessageScreen** - GUI для ввода сообщений
- **MessagePayload** - сетевой пакет Protobuf
- **DefaultMessageService** - обработка бизнес-логики
- **InMemoryRateLimiter** - защита от спама
- **HibernateMessageRepository** - работа с БД
- **DatabaseManager** - управление подключением к БД

## 🔧 Конфигурация

### Rate Limiting

Настроено на 1 сообщение в секунду с TTL 5 минут:

```java
new InMemoryRateLimiter(1000, 5 * 60_000)
```

### Hikari Connection Pool

```java
hc.setMaximumPoolSize(10);
hc.setMinimumIdle(2);
```

## 🐛 Отладка

### Логирование

Используется SLF4J через Fabric Logger:

```java
MessageMod.LOGGER.info("Database initialized");
MessageMod.LOGGER.error("DB init error", e);
```

### Тестовые сценарии

1. **Короткие сообщения** - проходят валидацию
2. **Длинные сообщения** - обрезаются до 256 символов
3. **Пустые сообщения** - отклоняются
4. **Быстрые сообщения** - блокируются rate limiter'ом
5. **Невалидный Protobuf** - корректно обрабатывается

## 📝 Примечания для разработки

### Расширение Protobuf схемы

```proto
message Message {
  string text = 1;
  int64 timestamp = 2;  // новое поле
}
```

### Добавление новых тестов

Используйте существующие шаблоны:
- `*Test.java` для unit-тестов
- `*IT.java` для интеграционных тестов (требуют Docker)
- Наследуйте от базовых классов для повторного использования

## 🚨 Важные замечания

- **Интеграционные тесты требуют Docker** - без Docker они будут падать
- **Для продакшена** настройте свои параметры БД через переменные окружения
- **Схема БД создается автоматически** при первом запуске через Hibernate
