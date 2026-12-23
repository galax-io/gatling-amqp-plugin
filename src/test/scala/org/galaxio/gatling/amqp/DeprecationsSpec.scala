package org.galaxio.gatling.amqp

import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec

import scala.reflect.runtime.{universe => ru}

/** The deprecations of the 1.x line name the first release that carries them, and their messages claim nothing wrong about TLS.
  *
  * Symbols are resolved reflectively by name, so this suite calls no deprecated API.
  */
class DeprecationsSpec extends AnyWordSpec with Matchers {

  import DeprecationsSpec._

  "The deprecated Scala API" should {
    scalaApi.foreach { case (name, symbols) =>
      s"mark $name as deprecated since $FirstRelease" in {
        symbols should not be empty
        symbols.foreach(scalaDeprecation(_).map(_.since) shouldBe Some(FirstRelease))
      }
    }

    "not say that useSslProtocol trusts any certificate" in {
      val messages = methods(RabbitBuilder, "useSslProtocol").flatMap(scalaDeprecation(_)).map(_.message)
      messages should have size 2
      messages.foreach(_ should not include "trusts any certificate")
    }
  }

  "The deprecated Java API" should {
    javaApi.foreach { case (name, elements) =>
      s"mark $name as deprecated since $FirstRelease" in {
        elements should not be empty
        elements.foreach { element =>
          Option(element.getAnnotation(classOf[java.lang.Deprecated])).map(_.since) shouldBe Some(FirstRelease)
        }
      }
    }
  }
}

object DeprecationsSpec {

  final case class Deprecation(message: String, since: String)

  val FirstRelease: String = "1.5.0"

  private val Root          = "org.galaxio.gatling.amqp"
  private val RabbitBuilder = s"$Root.protocol.RabbitMQConnectionFactoryBuilder"
  private val mirror        = ru.runtimeMirror(getClass.getClassLoader)

  private def methods(owner: String, name: String): List[ru.Symbol] =
    mirror.staticClass(owner).toType.decl(ru.TermName(name)).alternatives

  private val scalaApi: List[(String, List[ru.Symbol])] = List(
    "AmqpDsl.rabbitmq"                                     -> methods(s"$Root.AmqpDsl", "rabbitmq"),
    "AmqpDsl.rabbitReceiver"                               -> methods(s"$Root.AmqpDsl", "rabbitReceiver"),
    "AmqpDsl.rabbitMQ2ConnectionFactory"                   -> methods(s"$Root.AmqpDsl", "rabbitMQ2ConnectionFactory"),
    "AmqpProtocolBuilder.replyTimeout"                     -> methods(s"$Root.protocol.AmqpProtocolBuilder", "replyTimeout")
      .filter(_.asMethod.paramLists.nonEmpty),
    "AmqpProtocolBuilder.usePublisherConfirms"             -> methods(s"$Root.protocol.AmqpProtocolBuilder", "usePublisherConfirms"),
    "RabbitMQConnectionFactoryBuilder"                     -> List(mirror.staticClass(RabbitBuilder)),
    "RabbitMQConnectionFactoryBuilderBase"                 -> List(mirror.staticModule(s"$Root.protocol.RabbitMQConnectionFactoryBuilderBase")),
    "both RabbitMQConnectionFactoryBuilder.useSslProtocol" -> methods(RabbitBuilder, "useSslProtocol"),
  )

  private val javaApi: List[(String, List[java.lang.reflect.AnnotatedElement])] = {
    def javaMethods(owner: String, name: String) =
      Class.forName(s"$Root.javaapi.$owner").getDeclaredMethods.toList.filter(_.getName == name)

    List(
      "AmqpDsl.rabbitmq"                                     -> javaMethods("AmqpDsl", "rabbitmq"),
      "AmqpProtocolBuilder.replyTimeout"                     -> javaMethods("protocol.AmqpProtocolBuilder", "replyTimeout"),
      "AmqpProtocolBuilder.usePublisherConfirms"             -> javaMethods("protocol.AmqpProtocolBuilder", "usePublisherConfirms"),
      "RabbitMQConnectionFactoryBuilder"                     ->
        List(Class.forName(s"$Root.javaapi.protocol.RabbitMQConnectionFactoryBuilder")),
      "RabbitMQConnectionFactoryBuilderBase"                 ->
        List(Class.forName(s"$Root.javaapi.protocol.RabbitMQConnectionFactoryBuilderBase")),
      "both RabbitMQConnectionFactoryBuilder.useSslProtocol" ->
        javaMethods("protocol.RabbitMQConnectionFactoryBuilder", "useSslProtocol"),
    )
  }

  private def scalaDeprecation(symbol: ru.Symbol): Option[Deprecation] = {
    import ru._
    symbol.typeSignature
    symbol.annotations.find(_.tree.tpe =:= typeOf[deprecated]).map { annotation =>
      val args = annotation.tree.children
        .drop(1)
        .zip(List("message", "since"))
        .collect {
          case (NamedArg(Ident(TermName(key)), Literal(Constant(value: String))), _) => key -> value
          case (Literal(Constant(value: String)), key)                               => key -> value
        }
        .toMap
      Deprecation(args.getOrElse("message", ""), args.getOrElse("since", ""))
    }
  }
}
