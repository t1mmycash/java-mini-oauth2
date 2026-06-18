# Mini-OAuth2



Учебная реализация OAuth2 сервера авторизации с поддержкой RBAC.



## Описание



Проект реализует локальную систему авторизации с поддержкой основных потоков OAuth2:



* Выдача Access и Refresh токенов

* Обновление токенов с ротацией Refresh токена

* Отзыв токенов

* Проверка (интроспекция) токенов

* RBAC (Role-Based Access Control) через роли и скоупы



## Архитектура



Проект состоит из трех модулей:



* **common** — общие компоненты (JWT кодирование, конфигурация, хранение отозванных токенов)

* **authorization-server** — сервер авторизации (порт 9000)

* **resource-server** — ресурсный сервер (порт 8081)



## Технологии



| Компонент                   | Технология                     |

| --------------------------- | ------------------------------ |

| Язык                        | Java 17                        |

| Фреймворк                   | Spring Boot 3.4.4              |

| База данных                 | H2 (файловая)                  |

| ORM                         | Spring Data JPA / Hibernate    |

| Хеширование паролей         | jBCrypt                        |

| JWT                         | Собственная реализация HS256   |

| Хранение отозванных токенов | Redis / In-memory (для тестов) |

| Тестирование                | JUnit 5 + AssertJ              |

| Сборка                      | Maven                          |



## Установка и запуск



### Требования



* Java 17+

* Maven 3.9+

* Docker (опционально, для Redis)



### Локальный запуск



```bash

# Сборка проекта

mvn clean package



# Запуск сервера авторизации

java -jar authorization-server/target/authorization-server-\*.jar



# Запуск ресурсного сервера (в отдельном терминале)

java -jar resource-server/target/resource-server-\*.jar

```



### Запуск через Docker



```bash

# Копирование конфигурации

cp .env.example .env



# Запуск всех сервисов

docker-compose up --build

```



## Конфигурация



### config/auth.json



```json

{

"accessttl": 900,

"refreshttl": 30,

"skew": 30,

"issuer": "mini-oauth2",

"auth_secret": "your-base64-encoded-secret-key"

}

```



| Параметр    | Описание                            | Значение по умолчанию |

| ----------- | ----------------------------------- | --------------------- |

| accessttl   | Время жизни Access Token (сек)      | 900                   |

| refreshttl  | Время жизни Refresh Token (дни)     | 30                    |

| skew        | Допустимое отклонение времени (сек) | 30                    |

| issuer      | Издатель токенов                    | mini-oauth2           |

| auth\_secret | Секретный ключ для подписи (Base64) | -                     |



### Переменные окружения



```bash

# Секретный ключ для подписи токенов

AUTH\_SECRET=your-base64-encoded-secret-key



# Порт сервера авторизации

SERVER\_PORT=9000

```



## Модель данных



### Схема БД



```sql

-- Пользователи

users (id, username, password\_hash, info)



-- Клиенты

clients (id, client\_secret\_hash, info)



-- Роли

roles (id, name)



-- Разрешения (скоупы)

permissions (id, name)



-- Связи: роли → разрешения

role\_permissions (role\_id, permission\_id)



-- Связи: пользователи → роли

user\_roles (user\_id, role\_id)



-- Refresh токены

refresh\_tokens (id, user\_id, client\_id, family\_id, exp, rotated)

```



### Тестовые данные



#### Пользователи



| Пользователь | Пароль   | Роль            | Скоупы                        |

| ------------ | -------- | --------------- | ----------------------------- |

| alice        | password | PAYMENTS\_ADMIN  | payments:read, payments:write |

| bob          | password | PAYMENTS\_READER | payments:read                 |



#### Клиенты



| Клиент           | Секрет | Скоупы                        |

| ---------------- | ------ | ----------------------------- |

| payments-service | secret | payments:read, payments:write |



## API Эндпоинты



### Сервер авторизации (порт 9000)



#### POST /token



Получение токена.


##### Password Grant



```bash

curl -X POST "http://localhost:9000/token?grantType=PASSWORD" \\

\-H "Content-Type: application/json" \\

\-d '{

"username": "alice",

"password": "password"

}'

```



##### Client Credentials Grant



```bash

curl -X POST "http://localhost:9000/token?grantType=CLIENT\_CREDENTIALS" \\

\-H "Authorization: Basic cGF5bWVudHMtc2VydmljZTpzZWNyZXQ="

```



Ответ:



```json

{

"accessToken": "eyJ...",

"tokenType": "Bearer",

"expiresIn": 900,

"refreshToken": "eyJ..."

}

```



#### POST /token/refresh



```bash

curl -X POST http://localhost:9000/token/refresh \\

\-H "Content-Type: application/json" \\

\-d '{

"refreshToken": "eyJ..."

}'

```



#### POST /token/revoke



```bash

curl -X POST http://localhost:9000/token/revoke \\

\-H "Authorization: Basic cGF5bWVudHMtc2VydmljZTpzZWNyZXQ=" \\

\-H "Content-Type: application/json" \\

\-d '{

"token": "eyJ..."

}'

```



Ответ: `200 OK`



#### POST /token/introspect



```bash

curl -X POST http://localhost:9000/token/introspect \\

\-H "Authorization: Basic cGF5bWVudHMtc2VydmljZTpzZWNyZXQ=" \\

\-H "Content-Type: application/json" \\

\-d '{

"token": "eyJ..."

}'

```



Ответ:



```json

{

"active": true,

"scope": "payments:read payments:write",

"clientId": "payments-service",

"sub": "u-1",

"tokenType": "Bearer",

"exp": 1736187300,

"iat": 1736186400,

"iss": "mini-oauth2",

"aud": "payments-api",

"jti": "550e8400-e29b-41d4-a716-446655440000"

}

```



### Ресурсный сервер (порт 8081)



#### GET /api/payments



Требует скоуп `payments:read`.



```bash

curl -X GET http://localhost:8081/api/payments \\

-H "Authorization: Bearer eyJ..."

```



Ответ:



```json

{

"requestedBy": "u-1",

"payments": [

  {

    "paymentId": 1,

    "amount": 4200.0,

    "currency": "USD"

  },

  {

    "paymentId": 2,

    "amount": 1500.0,

    "currency": "EUR"

  }

]

}

```



#### POST /api/payments



Требует скоуп `payments:write`.



```bash

curl -X POST http://localhost:8081/api/payments \\

\-H "Authorization: Bearer eyJ..." \\

\-H "Content-Type: application/json" \\

\-d '{

"amount": 100,

"currency": "USD"

}'

```



Ответ:



```json

{

"operationStatus": "success",

"createdBy": "u-1",

"paymentDetails": {

  "amount": 100,

  "currency": "USD"

}

}

```



## Формат токенов



### Access Token



```json

{

"typ": "at+jwt",

"alg": "HS256",

"iss": "mini-oauth2",

"aud": "payments-api",

"sub": "u-1",

"client_id": "payments-service",

"scope": "payments:read payments:write",

"iat": 1736186400,

"exp": 1736187300,

"jti": "550e8400-e29b-41d4-a716-446655440000"

}

```



### Refresh Token



```json

{

"typ": "rt+jwt",

"alg": "HS256",

"iss": "mini-oauth2",

"aud": "auth-server",

"sub": "u-1",

"client_id": "payments-service",

"family_id": "550e8400-e29b-41d4-a716-446655440000",

"iat": 1736186400,

"exp": 1738778400,

"jti": "550e8400-e29b-41d4-a716-446655440001"

}

```



## Тестирование



```bash

# Запуск всех тестов

mvn clean test



# Тесты сервера авторизации

mvn test -Dtest="ru.yandex.practicum.oauth0.auth.\*Test"



# Тесты ресурсного сервера

mvn test -Dtest="ru.yandex.practicum.oauth0.rs.\*Test"

```



### Покрываемые сценарии



| Тест                 | Описание                          |

| -------------------- | --------------------------------- |

| Password Grant       | Успешная авторизация пользователя |

| Неверный пароль      | Возврат 401                       |

| Client Credentials   | Авторизация приложения            |

| Refresh Token        | Обновление с ротацией             |

| Revocation           | Отзыв токена                      |

| Introspection        | Проверка статуса токена           |

| Доступ к ресурсам    | Проверка скоупов (200/403)        |

| Истекший токен       | Возврат 401                       |

| Поврежденная подпись | Возврат 401                       |



## Коды ошибок



| Код | Описание                                                     |

| --- | ------------------------------------------------------------ |

| 400 | Невалидный запрос / неизвестный grant\_type                   |

| 401 | Неверные учетные данные / невалидный токен / токен просрочен |

| 403 | Недостаточно прав (скоуп)                                    |

| 409 | Повторное использование refresh токена                       |

| 500 | Внутренняя ошибка сервера                                    |



## Безопасность



* Пароли хранятся в виде BCrypt-хешей (фактор сложности 12)

* Токены подписываются HMAC-SHA256

* Refresh-токены имеют ротацию

* Отзыв токенов через Redis или In-memory

* Clock skew (30 сек) для защиты от рассинхронизации времени



## Структура проекта



```text

mini-oauth2/

├── authorization-server/

│   ├── src/main/java/.../auth/

│   │   ├── config/

│   │   ├── controller/

│   │   ├── dto/

│   │   ├── exception/

│   │   ├── http/

│   │   ├── model/

│   │   ├── repository/

│   │   └── service/

│   └── src/main/resources/

│       ├── application.properties

│       ├── schema.sql

│       └── init.sql

├── resource-server/

│   ├── src/main/java/.../rs/

│   │   ├── controller/

│   │   ├── exception/

│   │   ├── filter/

│   │   ├── http/

│   │   └── security/

│   └── src/main/resources/

│       └── application.properties

├── common/

│   └── src/main/java/.../common/

│       ├── config/

│       ├── constants/

│       ├── encoding/

│       └── revocation/

├── config/

│   └── auth.json

├── docker-compose.yml

├── Dockerfile

├── .env.example

└── README.md

```

## Генерация секретного ключа



```bash

# Генерация 32-байтового Base64 ключа

openssl rand -base64 32



# Пример вывода

9Sg24fTI7Obt8+IoDlNQqiT9dkOzgzDrO2YasMKdMBQ=

```



