# Gatling AMQP Plugin Documentation

Documentation for `gatling-amqp-plugin`, the AMQP 0-9-1 / RabbitMQ protocol plugin for Gatling, organized into four sections by what you need right now.

## Start learning with tutorials

If you are setting up your first AMQP load test with Gatling, begin with the step-by-step lessons in [Tutorials](tutorials/README.md). They walk through running a local RabbitMQ broker, writing a simulation in Scala, Java, or Kotlin, and verifying message delivery.

## Solve specific tasks with how-to guides

When you already know Gatling and need to configure a real scenario—such as enabling TLS, declaring topology at startup, turning on publisher confirms, or testing request-reply flows—turn to [How-to guides](how-to/README.md).

## Look up exact APIs in reference

When you need exact method signatures, default values, supported message properties, check materializers, or Maven coordinates and dependency versions, consult [Reference](reference/README.md).

## Understand design and behavior in explanation

To understand why the plugin separates request and reply connection pools, how reply matchers and timeout scans trade off overhead against accuracy, and why `consume` uses non-blocking `basicGet` polling, read [Explanation](explanation/README.md).
