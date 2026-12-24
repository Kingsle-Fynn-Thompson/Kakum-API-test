FROM maven:3.9.9-eclipse-temurin-21
WORKDIR /tests
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
# Run the tests, always build the report, then exit with the test result.
CMD ["sh", "-c", "mvn -B test; code=$?; mvn -B allure:report; mkdir -p /out; cp -r target/allure-results target/site/allure-maven-plugin /out/; exit $code"]
