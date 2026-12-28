package org.galaxio.gatling.amqp.javaapi.check

import com.fasterxml.jackson.databind.JsonNode
import io.gatling.core.check._
import io.gatling.core.check.bytes.BodyBytesCheckType
import io.gatling.core.check.jmespath.JmesPathCheckType
import io.gatling.core.check.jsonpath.JsonPathCheckType
import io.gatling.core.check.string.BodyStringCheckType
import io.gatling.core.check.substring.SubstringCheckType
import io.gatling.core.check.xpath.XPathCheckType
import io.gatling.javaapi.core.internal.CoreCheckType
import net.sf.saxon.s9api.XdmNode
import org.galaxio.gatling.amqp.AmqpCheck
import org.galaxio.gatling.amqp.checks.{AmqpCheckMaterializer, AmqpCheckSupport, AmqpResponseCodeCheckBuilder}
import org.galaxio.gatling.amqp.request.AmqpProtocolMessage

import java.{util => ju}
import scala.jdk.CollectionConverters._

object AmqpChecks {
  case class AmqpCheckTypeWrapper(value: Check[AmqpProtocolMessage])
  class SimpleChecksScala extends AmqpCheckSupport {}

  /** Gatling's Java check erases its type parameters; `CheckBuilder.type` is what names them. */
  private def typed[T, P](check: Any): CheckBuilder[T, P] =
    check.asInstanceOf[CheckBuilder[T, P]] // scalafix:ok DisableSyntax.asInstanceOf

  private def toScalaCheck(javaCheck: Object): AmqpCheck = {
    javaCheck match {
      case checkBuilder: io.gatling.javaapi.core.CheckBuilder =>
        val scalaCheck = checkBuilder.asScala
        checkBuilder.`type` match {
          case CoreCheckType.BodyBytes    =>
            typed[BodyBytesCheckType, Array[Byte]](scalaCheck).build(AmqpCheckMaterializer.bodyBytes)
          case CoreCheckType.BodyString   =>
            typed[BodyStringCheckType, String](scalaCheck)
              .build(AmqpCheckMaterializer.bodyString(io.gatling.core.Predef.configuration))
          case CoreCheckType.Substring    =>
            typed[SubstringCheckType, String](scalaCheck)
              .build(AmqpCheckMaterializer.substring(io.gatling.core.Predef.configuration))
          case CoreCheckType.XPath        =>
            typed[XPathCheckType, XdmNode](scalaCheck)
              .build(AmqpCheckMaterializer.xpath(io.gatling.core.Predef.configuration))
          case CoreCheckType.JsonPath     =>
            typed[JsonPathCheckType, JsonNode](scalaCheck)
              .build(
                AmqpCheckMaterializer.jsonPath(io.gatling.core.Predef.defaultJsonParsers, io.gatling.core.Predef.configuration),
              )
          case CoreCheckType.JmesPath     =>
            typed[JmesPathCheckType, JsonNode](scalaCheck)
              .build(
                AmqpCheckMaterializer.jmesPath(io.gatling.core.Predef.defaultJsonParsers, io.gatling.core.Predef.configuration),
              )
          case AmqpCheckType.ResponseCode =>
            typed[AmqpResponseCodeCheckBuilder.AmqpMessageCheckType, AmqpProtocolMessage](scalaCheck)
              .build(
                AmqpCheckMaterializer.amqpStatusCheck,
              )
          case unknown                    => throw new IllegalArgumentException(s"AMQP DSL doesn't support $unknown")
        }
      case amqpCheck: AmqpCheckTypeWrapper                    => amqpCheck.value
      case unknown                                            => throw new IllegalArgumentException(s"AMQP DSL doesn't support $unknown")
    }
  }

  def toScalaChecks(javaChecks: ju.List[Object]): Seq[AmqpCheck] =
    javaChecks.asScala.map(toScalaCheck).toSeq

  val responseCode: ExtendedCheckBuilder =
    new ExtendedCheckBuilder(AmqpResponseCodeCheckBuilder.ResponseCode)
}
