package model.dotcomrendering.pageElements

import model.{CrosswordCreator, CrosswordData, CrosswordDimensions, CrosswordPosition, Entry}
import org.joda.time.{DateTime, DateTimeZone}
import org.scalatest.flatspec.AnyFlatSpec
import org.scalatest.matchers.should.Matchers
import play.api.libs.json.{JsArray, JsNull, JsObject, JsValue}

class EditionsCrosswordRenderingDataModelTest extends AnyFlatSpec with Matchers {

  private val date = new DateTime(2024, 12, 13, 0, 0, DateTimeZone.UTC)

  private val entry = Entry(
    id = "1-across",
    number = 1,
    humanNumber = "1",
    clue = "Clue (5)",
    direction = "across",
    length = 5,
    group = Seq("1-across"),
    position = CrosswordPosition(0, 0),
    separatorLocations = Some(Map("," -> Seq(2))),
    solution = Some("HELLO"),
  )

  private val crossword = CrosswordData(
    id = "crosswords/cryptic/1",
    number = 1,
    name = "Cryptic crossword No 1",
    creator = Some(CrosswordCreator("Setter", "https://www.theguardian.com/profile/setter")),
    date = date,
    webPublicationDate = date,
    entries = Seq(entry),
    solutionAvailable = true,
    dateSolutionAvailable = Some(date),
    dimensions = CrosswordDimensions(cols = 15, rows = 15),
    crosswordType = "cryptic",
    pdf = Some("https://crosswords-static.guim.co.uk/1.pdf"),
    instructions = Some("Instructions"),
  )

  // DCAR rejects payloads containing nulls, so optional values must be omitted rather than serialised as null.
  private val crosswordWithoutOptionalFields = crossword.copy(
    creator = None,
    entries = Seq(entry.copy(separatorLocations = None, solution = None)),
    solutionAvailable = false,
    dateSolutionAvailable = None,
    pdf = None,
    instructions = None,
  )

  private def containsNull(json: JsValue): Boolean =
    json match {
      case JsNull          => true
      case JsObject(field) => field.values.exists(containsNull)
      case JsArray(values) => values.exists(containsNull)
      case _               => false
    }

  private def toJson(crosswords: CrosswordData*): JsValue =
    EditionsCrosswordRenderingDataModel.toJson(EditionsCrosswordRenderingDataModel(crosswords))

  "EditionsCrosswordRenderingDataModel.toJson" should "serialise every crossword under newCrosswords" in {
    val crosswords = (toJson(crossword, crosswordWithoutOptionalFields) \ "newCrosswords").as[Seq[JsObject]]

    crosswords.map(c => (c \ "id").as[String]) shouldBe Seq("crosswords/cryptic/1", "crosswords/cryptic/1")
  }

  it should "serialise the fields of a crossword" in {
    val json = (toJson(crossword) \ "newCrosswords" \ 0).get

    (json \ "number").as[Int] shouldBe 1
    (json \ "name").as[String] shouldBe "Cryptic crossword No 1"
    (json \ "creator" \ "name").as[String] shouldBe "Setter"
    (json \ "creator" \ "webUrl").as[String] shouldBe "https://www.theguardian.com/profile/setter"
    (json \ "date").as[Long] shouldBe date.getMillis
    (json \ "webPublicationDate").as[Long] shouldBe date.getMillis
    (json \ "solutionAvailable").as[Boolean] shouldBe true
    (json \ "dateSolutionAvailable").as[Long] shouldBe date.getMillis
    (json \ "dimensions" \ "cols").as[Int] shouldBe 15
    (json \ "dimensions" \ "rows").as[Int] shouldBe 15
    (json \ "crosswordType").as[String] shouldBe "cryptic"
    (json \ "pdf").as[String] shouldBe "https://crosswords-static.guim.co.uk/1.pdf"
    (json \ "instructions").as[String] shouldBe "Instructions"

    val entryJson = (json \ "entries" \ 0).get
    (entryJson \ "id").as[String] shouldBe "1-across"
    (entryJson \ "humanNumber").as[String] shouldBe "1"
    (entryJson \ "clue").as[String] shouldBe "Clue (5)"
    (entryJson \ "direction").as[String] shouldBe "across"
    (entryJson \ "length").as[Int] shouldBe 5
    (entryJson \ "group").as[Seq[String]] shouldBe Seq("1-across")
    (entryJson \ "position" \ "x").as[Int] shouldBe 0
    (entryJson \ "position" \ "y").as[Int] shouldBe 0
    (entryJson \ "separatorLocations").as[Map[String, Seq[Int]]] shouldBe Map("," -> Seq(2))
    (entryJson \ "solution").as[String] shouldBe "HELLO"
  }

  it should "omit absent optional fields instead of serialising them as null" in {
    val json = toJson(crosswordWithoutOptionalFields)

    containsNull(json) shouldBe false

    val crosswordJson = (json \ "newCrosswords" \ 0).as[JsObject]
    crosswordJson.keys should contain noneOf ("creator", "dateSolutionAvailable", "pdf", "instructions")
    (crosswordJson \ "entries" \ 0).as[JsObject].keys should contain noneOf ("separatorLocations", "solution")
  }

  it should "serialise an empty list of crosswords" in {
    (toJson() \ "newCrosswords").as[JsArray].value shouldBe empty
  }
}
