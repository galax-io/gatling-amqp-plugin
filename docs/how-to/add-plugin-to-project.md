# How to add gatling-amqp-plugin to a Gatling build

Add `org.galaxio:gatling-amqp-plugin_2.13` as a test dependency in your Gatling project. If you need compatible Gatling, Scala, Java, or sbt versions, see the [compatibility and dependencies reference](../reference/compatibility-and-dependencies.md).

## sbt (Scala)

Add the plugin to `build.sbt`:

```scala
libraryDependencies += "org.galaxio" %% "gatling-amqp-plugin" % "1.4.0" % Test
```

Replace `"1.4.0"` with the target release if pinning a different version.

## Gradle Kotlin DSL (Java / Kotlin)

Add the plugin to the `gatling` configuration in `build.gradle.kts`:

```kotlin
dependencies {
    gatling("org.galaxio:gatling-amqp-plugin_2.13:1.4.0")
}
```

## Maven (Java / Kotlin)

Add the dependency to `pom.xml`:

```xml
<dependency>
  <groupId>org.galaxio</groupId>
  <artifactId>gatling-amqp-plugin_2.13</artifactId>
  <version>1.4.0</version>
  <scope>test</scope>
</dependency>
```

## Import the DSL in your simulation

- **Scala:**

```scala
import io.gatling.core.Predef._
import org.galaxio.gatling.amqp.Predef._
```

- **Java:**

```java
import static io.gatling.javaapi.core.CoreDsl.*;
import static org.galaxio.gatling.amqp.javaapi.AmqpDsl.*;
import org.galaxio.gatling.amqp.javaapi.protocol.*;
```

- **Kotlin:**

```kotlin
import io.gatling.javaapi.core.CoreDsl.*
import org.galaxio.gatling.amqp.javaapi.AmqpDsl.*
import org.galaxio.gatling.amqp.javaapi.protocol.*
```

For full DSL signatures, see the [Scala DSL reference](../reference/scala-dsl.md) and [Java & Kotlin API reference](../reference/java-kotlin-api.md).
