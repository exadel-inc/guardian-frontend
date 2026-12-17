package football.model

import football.model.DotcomRenderingFootballDataModelImplicits._
import org.scalatest.flatspec.AnyFlatSpec
import org.scalatest.matchers.should.Matchers
import pa.{Fixture, FootballMatch, MatchDayTeam, Round, Stage}
import play.api.libs.json.Json

import java.time.{ZoneId, ZonedDateTime}

class DotcomRenderingFootballDataModelTest extends AnyFlatSpec with Matchers {
  private val london = ZoneId.of("Europe/London")
  private val team = MatchDayTeam("1006", "Arsenal", None, None, None, None)

  private def fixtureDate(date: ZonedDateTime): String = {
    val fixture: FootballMatch = Fixture("1", date, Stage("1"), Round("1", None), "1", team, team, None, None)
    (Json.toJson(fixture) \ "date").as[String]
  }

  "footballMatchWrites" should "write a British Summer Time match date as ISO 8601 UTC" in {
    fixtureDate(ZonedDateTime.of(2026, 6, 13, 20, 0, 0, 0, london)) shouldBe "2026-06-13T19:00:00Z"
  }

  it should "write a Greenwich Mean Time match date as ISO 8601 UTC" in {
    fixtureDate(ZonedDateTime.of(2025, 10, 26, 14, 0, 0, 0, london)) shouldBe "2025-10-26T14:00:00Z"
  }
}
