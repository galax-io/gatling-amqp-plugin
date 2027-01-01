import Dependencies.*

lazy val strictScalacOptions = Seq(
  "-encoding",
  "UTF-8",
  "-deprecation",
  "-feature",
  "-unchecked",
  "-Wunused:imports,privates,locals,patvars",
  "-Xlint:_,-infer-any",
  "-Wdead-code",
  "-Xfatal-warnings",
  "-language:implicitConversions",
  "-language:higherKinds",
  "-language:existentials",
  "-language:postfixOps",
)

lazy val root = (project in file("."))
  .enablePlugins(GatlingPlugin)
  .settings(
    name                        := "gatling-amqp-plugin",
    scalaVersion                := "2.13.18",
    semanticdbEnabled           := true,
    semanticdbVersion           := scalafixSemanticdb.revision,
    // Do not publish Gatling/GatlingIt configuration artifacts (prevents enterprisePackage on CI)
    Gatling / publishArtifact   := false,
    GatlingIt / publishArtifact := false,
    // Binary-compatibility check against the latest published release.
    mimaPreviousArtifacts       := Set(organization.value %% name.value % "1.5.0"),
    Test / scalacOptions += "-Wconf:cat=deprecation&origin=org\\.galaxio\\.gatling\\.amqp\\..*:s",
    libraryDependencies ++= gatling ++ gatlingCore,
    libraryDependencies ++= Seq(
      rabbitmq,
      commonsPool,
      fastUUID,
      scalaTest,
      testcontainersScalatest,
      testcontainersRabbitmq,
    ),
    scalacOptions ++= strictScalacOptions,
    Compile / doc / scalacOptions -= "-Xfatal-warnings",
  )

lazy val benchmarks = (project in file("benchmarks"))
  .enablePlugins(JmhPlugin)
  .dependsOn(root)
  .settings(
    name                  := "gatling-amqp-plugin-benchmarks",
    scalaVersion          := "2.13.18",
    semanticdbEnabled     := true,
    semanticdbVersion     := scalafixSemanticdb.revision,
    publish / skip        := true,
    mimaFailOnNoPrevious  := false,
    mimaPreviousArtifacts := Set.empty,
    coverageEnabled       := false,
    scalacOptions ++= strictScalacOptions,
    Compile / scalacOptions += "-Wconf:cat=deprecation&origin=org\\.galaxio\\.gatling\\.amqp\\..*:s",
    libraryDependencies ++= gatlingCore.map(_.withConfigurations(Some("compile"))),
  )
