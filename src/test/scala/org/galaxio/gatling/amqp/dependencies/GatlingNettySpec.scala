package org.galaxio.gatling.amqp.dependencies

import io.netty.buffer.ByteBufAllocator
import io.netty.handler.ssl.util.InsecureTrustManagerFactory
import io.netty.handler.ssl.{OpenSsl, SslContextBuilder, SslProvider}
import io.netty.util.Version
import org.scalatest.flatspec.AnyFlatSpec
import org.scalatest.matchers.should.Matchers

import java.nio.ByteBuffer
import java.nio.file.{Files, Path, Paths}
import java.security.KeyStore
import javax.net.ssl.SSLEngineResult.HandshakeStatus
import javax.net.ssl.{KeyManagerFactory, SSLEngine}
import scala.annotation.tailrec
import scala.jdk.CollectionConverters._
import scala.sys.process._
import scala.util.Using

/** The plugin runs inside Gatling and shares its Netty. A dependency that raises a part of it breaks every HTTPS request of the
  * simulation, not only the AMQP ones.
  */
class GatlingNettySpec extends AnyFlatSpec with Matchers {

  "The Netty on the classpath of a simulation" should "be of one version" in {
    val versions = Version.identify().asScala.view.mapValues(_.artifactVersion).toMap
    val netty    = versions.filterNot { case (artifact, _) => artifact.startsWith("netty-tcnative") }

    withClue(s"$netty: ")(netty.values.toSet should have size 1)
  }

  it should "finish a TLS handshake with the OpenSSL engine Gatling uses for HTTPS" in {
    assume(OpenSsl.isAvailable, s"no native OpenSSL here: ${OpenSsl.unavailabilityCause()}")

    val server = SslContextBuilder
      .forServer(selfSigned())
      .sslProvider(SslProvider.JDK)
      .build()
      .newEngine(ByteBufAllocator.DEFAULT)
    val client = SslContextBuilder
      .forClient()
      .sslProvider(SslProvider.OPENSSL)
      .trustManager(InsecureTrustManagerFactory.INSTANCE)
      .build()
      .newEngine(ByteBufAllocator.DEFAULT, "localhost", 443)

    handshake(client, server)

    client.getSession.getProtocol should startWith("TLS")
  }

  /** A certificate made by the keytool of the JDK that runs the test, so no key is kept in the repository. */
  private def selfSigned(): KeyManagerFactory = {
    val password = "changeit"
    val dir      = Files.createTempDirectory("gatling-netty")
    val store    = dir.resolve("localhost.p12")
    try {
      keytool(
        "-genkeypair",
        "-alias",
        "localhost",
        "-dname",
        "CN=localhost",
        "-keyalg",
        "RSA",
        "-storetype",
        "PKCS12",
        "-storepass",
        password,
        "-keystore",
        store.toString,
      )
      val keys    = KeyStore.getInstance("PKCS12")
      Using.resource(Files.newInputStream(store))(keys.load(_, password.toCharArray))
      val factory = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm)
      factory.init(keys, password.toCharArray)
      factory
    } finally {
      Files.deleteIfExists(store)
      Files.deleteIfExists(dir)
    }
  }

  private def keytool(args: String*): Unit = {
    val tool: Path = Paths.get(sys.props("java.home"), "bin", "keytool")
    val output     = new StringBuilder
    val code       = Process(tool.toString +: args).!(ProcessLogger(line => output.append(line).append('\n')))
    withClue(s"keytool: $output")(code shouldBe 0)
  }

  private def handshake(client: SSLEngine, server: SSLEngine): Unit = {
    client.beginHandshake()
    server.beginHandshake()

    @tailrec
    def step(left: Int): Unit =
      if (!(finished(client) && finished(server))) {
        withClue("the handshake makes no progress: ")(left should be > 0)
        send(client, server)
        send(server, client)
        step(left - 1)
      }

    step(20)
  }

  private def finished(engine: SSLEngine): Boolean =
    engine.getHandshakeStatus == HandshakeStatus.NOT_HANDSHAKING && engine.getSession.getProtocol.startsWith("TLS")

  private def send(from: SSLEngine, to: SSLEngine): Unit = {
    val wire = ByteBuffer.allocate(1 << 16)
    runTasks(from)
    wrapAll(from, wire)
    wire.flip()
    unwrapAll(to, wire)
  }

  @tailrec
  private def wrapAll(from: SSLEngine, wire: ByteBuffer): Unit =
    if (from.getHandshakeStatus == HandshakeStatus.NEED_WRAP && from.wrap(ByteBuffer.allocate(0), wire).bytesProduced > 0) {
      runTasks(from)
      wrapAll(from, wire)
    }

  @tailrec
  private def unwrapAll(to: SSLEngine, wire: ByteBuffer): Unit =
    if (wire.hasRemaining && to.unwrap(wire, ByteBuffer.allocate(1 << 16)).bytesConsumed > 0) {
      runTasks(to)
      unwrapAll(to, wire)
    }

  private def runTasks(engine: SSLEngine): Unit =
    Iterator.continually(Option(engine.getDelegatedTask)).takeWhile(_.isDefined).flatten.foreach(_.run())
}
