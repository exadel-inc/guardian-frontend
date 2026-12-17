package common

import java.nio.file.{Files, Path, Paths}
import org.quartz.CronExpression
import org.scalatest.flatspec.AnyFlatSpec
import org.scalatest.matchers.should.Matchers

import scala.jdk.CollectionConverters._
import scala.util.Try

// JobScheduler skips scheduling in Test mode, so cron strings in lifecycles are otherwise only parsed at startup.
// Scan the app sources for cron-shaped literals so an invalid expression (e.g. after a quartz upgrade) fails here.
class JobsCronTest extends AnyFlatSpec with Matchers {

  private val cronField = """[0-9A-Z*?/,#\-]+"""
  private val cronLiteral = s""""($cronField(?: $cronField){5,6})"""".r

  private val cronExpressions: Seq[(Path, String)] = {
    val sources = Files.walk(Paths.get("."))
    try {
      sources.iterator.asScala
        .filter(path => path.toString.endsWith(".scala") && path.toString.contains("/app/"))
        .filterNot(_.toString.contains("/target/"))
        .toList
        .flatMap { path =>
          cronLiteral
            .findAllMatchIn(Files.readString(path))
            .map(_.group(1))
            .filter(_.contains("?"))
            .map(path -> _)
        }
    } finally sources.close()
  }

  "cron expressions used by scheduled jobs" should "be found in the app sources" in {
    cronExpressions.map(_._2) should contain allOf ("36 * * * * ?", "0/30 * * * * ?", "0 0/5 * * * ?")
  }

  they should "all be valid quartz cron expressions" in {
    val invalid = cronExpressions.collect {
      case (path, cron) if Try(new CronExpression(cron)).isFailure => s"$path: \"$cron\""
    }
    invalid shouldBe empty
  }
}
