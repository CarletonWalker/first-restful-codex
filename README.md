# Contacts REST API (Quarkus + Maven + SQLite)

Quarkus microservice exposing CRUD endpoints for a `contacts` table in SQLite.

## JDK 25 setup (Windows PowerShell)

```powershell
$env:JAVA_HOME = "C:\Java\jdk-25.0.2+10"
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
```

## Run in dev mode

```powershell
.\mvnw.cmd quarkus:dev
```

## Compile

```powershell
.\mvnw.cmd clean compile
```

## Unit tests

```powershell
.\mvnw.cmd test
```

## API endpoints

- `GET /contacts`
- `GET /contacts/{id}`
- `POST /contacts`
- `PUT /contacts/{id}`
- `DELETE /contacts/{id}`

## Contact JSON shape

```json
{
  "id": 1,
  "firstName": "Ada",
  "lastName": "Lovelace",
  "email": "ada.lovelace@example.com",
  "address1": "100 Main St",
  "address2": "Suite 200",
  "city": "Arlington",
  "state": "VA",
  "zip": "22201",
  "country": "US",
  "phone": "555-0100"
}
```
