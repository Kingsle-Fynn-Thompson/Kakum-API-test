# Kakum Lodge API Tests

Automated API tests for the
[Spring-Web-Kakum](https://github.com/Kingsle-Fynn-Thompson/Spring-Web-Kakum)
application.

## Current status

The test suite currently runs 51 tests:

- 48 passed
- 3 skipped
- 0 failures
- 0 errors

The skipped tests document API behavior that is not yet implemented:

- 2 `/api/bookings` overlap checks
- 1 empty-body validation check

## Run locally

The API must be running before the test suite starts. The default API address is
`http://localhost:8080`.

From the API repository, build and start the application:

```powershell
mvn package -DskipTests
java -jar target\cabins-api-1.0.0.jar
```

On Linux or macOS:

```bash
java -jar target/cabins-api-1.0.0.jar
```

The workflow checks out the API repository's `main` branch and builds the
`cabins-api-1.0.0.jar` artifact.

In a separate terminal, from this test repository:

```powershell
mvn clean test
```

To test another API address:

```powershell
mvn clean test -DbaseUrl=http://localhost:8081
```

## Allure report

After running the tests, generate the report:

```powershell
mvn allure:report
```

Open:

```text
target\site\allure-maven-plugin\index.html
```

## GitHub Actions

[API tests workflow](.github/workflows/api-tests.yml) runs on pushes, pull
requests, and manual dispatch.

The workflow:

1. Checks out the API repository.
2. Builds and starts the API.
3. Builds the test Docker image.
4. Runs the tests in Docker.
5. Uploads the Allure report as the `allure-report` artifact.

## Additional documentation

- [Test strategy](docs/TEST-STRATEGY.md)
- [Test note](docs/TEST-NOTE.md)
